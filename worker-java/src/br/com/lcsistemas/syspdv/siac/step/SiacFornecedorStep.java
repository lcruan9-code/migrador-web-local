package br.com.lcsistemas.syspdv.siac.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;

/**
 * SIAC ({@code SACFORN}) &rarr; {@code lc_sistemas.fornecedor}.
 *
 * <p>Endereço por nome de cidade + UF: a {@code SACFORN} não tem código IBGE, ao contrário da
 * {@code SACCLI} — ver {@link SiacCidades}.
 *
 * <p><b>Telefone vai em campo próprio</b> ({@code TEL1} &rarr; fone, {@code FAX} &rarr; fax);
 * o segundo telefone e os contatos, que não têm coluna no LC, vão para a observação.
 *
 * <p><b>Sem gabarito de dados.</b> A {@code SACFORN} do banco de referência chegou <b>vazia</b>
 * (0 registros), então este step nunca rodou sobre dado real — o mapeamento vem da estrutura
 * da tabela. Ao migrar o primeiro cliente que tenha fornecedor, confira a contagem.
 *
 * <p>Deixa {@code ctx["mapaFornecedorSiac"]} (COD_FORN &rarr; fornecedor.id).
 */
public class SiacFornecedorStep extends StepBase {

    /** Fornecedores que o LC já traz na instalação. */
    private static final int FORNECEDOR_FIXOS = 2;

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > " + FORNECEDOR_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.fornecedor AUTO_INCREMENT = " + (FORNECEDOR_FIXOS + 1),
                   "reset AI fornecedor");

        SiacCidades cidades = SiacCidades.carregar(SiacUtil.banco(ctx),
            carregarMapaCidade(my, getNome()),
            ctx.getConfig().getCidadeDefaultId(), ctx.getConfig().getEstadoDefaultId());

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        int ins = 0, ign = 0, err = 0;
        PreparedStatement pst = null;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fornecedor(tipo, cnpj_cpf, ie, nome, razao_social, "
                + "endereco, bairro, cep, fone, fax, email_site, obs, "
                + "id_cidade, id_estado, id_empresa) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?, " + ID_EMPRESA + ")",
                Statement.RETURN_GENERATED_KEYS);

            for (Map<String, Object> r : SiacUtil.banco(ctx).ler("SACFORN")) {
                String cod = SiacUtil.txt(r, "COD_FORN");
                String razao = SiacUtil.upper(r, "RAZAO");
                if (razao.isEmpty()) { ign++; continue; }

                String cnpj = extrairNumeros(SiacUtil.txt(r, "CGC"));
                String cpf = extrairNumeros(SiacUtil.txt(r, "CPF"));
                boolean pj = !cnpj.isEmpty();
                int[] ce = cidades.resolve("", SiacUtil.txt(r, "CIDADE"), SiacUtil.txt(r, "UF"));

                try {
                    pst.setString(1,  pj ? "J" : "F");
                    pst.setString(2,  fit(pj ? cnpj : cpf, 19));
                    pst.setString(3,  fit(SiacUtil.txt(r, "INSC"), 20));
                    pst.setString(4,  fit(razao, 80));
                    pst.setString(5,  pj ? fit(razao, 80) : "");
                    pst.setString(6,  fit(SiacUtil.upper(r, "ENDERECO"), 80));
                    pst.setString(7,  fit(SiacUtil.upper(r, "BAIRRO"), 45));
                    pst.setString(8,  fit(extrairNumeros(SiacUtil.txt(r, "CEP")), 15));
                    pst.setString(9,  limparTelefone(SiacUtil.txt(r, "TEL1"), 14));
                    pst.setString(10, limparTelefone(SiacUtil.txt(r, "FAX"), 14));
                    pst.setString(11, fit(SiacUtil.txt(r, "EMAIL"), 80));
                    pst.setString(12, observacao(r));
                    pst.setInt(13, ce[0]);
                    pst.setInt(14, ce[1]);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next() && !cod.isEmpty()) mapa.put(cod, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[SiacFornecedorStep] COD_FORN=" + cod + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "fornecedor COD_FORN=" + cod + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro gravando fornecedor: " + e.getMessage(), e);
        } finally { close(pst); }

        ctx.put(SiacUtil.MAPA_FORNECEDOR, mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** Só o que não tem coluna própria no LC: 2º telefone, contatos e as observações. */
    private String observacao(Map<String, Object> r) {
        StringBuilder sb = new StringBuilder();
        String tel2 = limparTelefone(SiacUtil.txt(r, "TEL2"), 25);
        if (!tel2.isEmpty()) sb.append("FONE-2: ").append(tel2).append("\n");
        for (String campo : new String[]{ "CT_GERENTE", "CT_VENDEDO", "CT_FATURA", "CT_COBRAN" }) {
            String v = SiacUtil.txt(r, campo);
            if (!v.isEmpty()) sb.append(campo).append(": ").append(v).append("\n");
        }
        for (String campo : new String[]{ "OBS", "OBS1", "OBS2", "OBS3", "OBS4", "OBS5" }) {
            String v = SiacUtil.txt(r, campo);
            if (!v.isEmpty()) sb.append(v).append("\n");
        }
        return sb.append("MIGRACAO SIAC").toString();
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.fornecedor WHERE id > " + FORNECEDOR_FIXOS,
            "rollback fornecedor");
    }
}

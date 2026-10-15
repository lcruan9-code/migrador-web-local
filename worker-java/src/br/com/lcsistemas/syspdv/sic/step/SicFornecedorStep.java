package br.com.lcsistemas.syspdv.sic.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * SIC ({@code TabFor}) &rarr; {@code lc_sistemas.fornecedor}.
 *
 * <p>Na base de referência são 62 fornecedores (ORIENT, CHINA, SUNGLANES...), quase todos só
 * com o nome preenchido.
 *
 * <p><b>Telefone e fax vão para as colunas próprias</b>, não só para a observação — regra fixa
 * da casa. O script manual jogava os dois dentro de um {@code concat} na {@code obs} e deixava
 * {@code telefone} vazio, e aí o LC não disca para o fornecedor.
 *
 * <p>O mapa {@code Controle → id} fica no contexto para o produto ({@code LkFornec}) e para as
 * contas a pagar ({@code LkFornec}) ligarem.
 */
public class SicFornecedorStep extends StepBase {

    /** Fornecedores que o LC já traz na instalação (o padrão e o de balcão). */
    private static final int FORNECEDOR_FIXOS = 2;

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > " + FORNECEDOR_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.fornecedor AUTO_INCREMENT = " + (FORNECEDOR_FIXOS + 1),
                   "reset AI fornecedor");

        SicCidades cidades = SicCidades.carregar(my,
                ctx.getConfig().getCidadeDefaultId(), ctx.getConfig().getEstadoDefaultId());

        Map<String, Integer> mapa = new LinkedHashMap<String, Integer>();
        int ins = 0, ign = 0, err = 0;
        PreparedStatement pst = null;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fornecedor(nome, razao_social, endereco, bairro, cep, "
                + "fone, fax, email_site, obs, cnpj_cpf, ie, tipo, ativo, "
                + "id_cidade, id_estado, id_empresa) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,'S',?,?," + ID_EMPRESA + ")",
                Statement.RETURN_GENERATED_KEYS);

            for (Map<String, Object> r : SicUtil.banco(ctx).ler(SicUtil.T_FORNECEDOR)) {
                String controle = SicUtil.chave(r, "Controle");
                String nome = SicUtil.upper(r, "Empresa");
                if (controle.isEmpty() || nome.isEmpty()) { ign++; continue; }

                String doc = SicUtil.txt(r, "CGC");
                String ie = SicUtil.txt(r, "INSC");
                int[] cid = cidades.resolver(SicUtil.txt(r, "Cidade"), SicUtil.txt(r, "Estado"));
                try {
                    pst.setString(1, fit(nome, 80));
                    pst.setString(2, fit(nome, 80));
                    pst.setString(3, fit(SicUtil.upper(r, "Endereco"), 80));
                    pst.setString(4, fit(SicUtil.upper(r, "Bairro"), 45));
                    pst.setString(5, fit(SicUtil.txt(r, "CEP"), 20));
                    pst.setString(6, limparTelefone(SicUtil.txt(r, "Telefone"), 14));
                    pst.setString(7, limparTelefone(SicUtil.txt(r, "Fax"), 14));
                    pst.setString(8, fit(SicUtil.txt(r, "eMail"), 80));
                    pst.setString(9, obs(r));
                    pst.setString(10, fit(doc, 19));
                    // A tabela do LC nao tem ie_indicador no fornecedor; o tipo diz se e'
                    // pessoa juridica (CNPJ tem 14 digitos) ou fisica.
                    pst.setString(11, fit(ie, 20));
                    pst.setString(12, SicClienteStep.ehCnpj(doc) ? "J" : "F");
                    pst.setInt(13, cid[0]);
                    pst.setInt(14, cid[1]);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(controle, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[SicFornecedorStep] " + nome + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "fornecedor " + nome + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro gravando fornecedor: " + e.getMessage(), e);
        } finally { close(pst); }

        ctx.put(SicUtil.MAPA_FORNECEDOR, mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** O que o SIC guarda de solto sobre o fornecedor, sem repetir o que já foi para coluna. */
    private static String obs(Map<String, Object> r) {
        StringBuilder sb = new StringBuilder();
        String ref = SicUtil.txt(r, "RefBan");
        String livre = SicUtil.txt(r, "OBS");
        if (!ref.isEmpty()) sb.append("REF. BANCARIA: ").append(ref).append("\n");
        if (!livre.isEmpty()) sb.append(livre).append("\n");
        sb.append("MIGRACAO SIC");
        return sb.toString();
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.fornecedor WHERE id > " + FORNECEDOR_FIXOS,
            "rollback fornecedor");
    }
}

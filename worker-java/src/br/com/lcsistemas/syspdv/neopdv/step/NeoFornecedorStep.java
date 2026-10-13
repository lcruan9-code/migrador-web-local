package br.com.lcsistemas.syspdv.neopdv.step;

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
 * NEOPDV ({@code FORNECEDOR}) &rarr; {@code lc_sistemas.fornecedor}.
 *
 * <p>Endereço por IBGE ({@code CODMUNI} &rarr; {@code MUNICIPIO.CODMUNIBGE}), como no script.
 *
 * <p><b>Telefone vai em campo próprio.</b> O script joga FONE1/FONE2/FAX/CONTATO todos dentro
 * da {@code obs}; aqui o fone principal vai para {@code fone}, o fax para {@code fax}, e a obs
 * fica com o que não tem coluna (2º telefone e contato) — padrão do migrador.
 *
 * <p>Deixa {@code ctx["mapaFornecedorNeo"]} (CODIGO &rarr; fornecedor.id).
 */
public class NeoFornecedorStep extends StepBase {

    /** Fornecedores que o LC já traz na instalação. */
    private static final int FORNECEDOR_FIXOS = 2;
    static final String CHAVE_MAPA = "mapaFornecedorNeo";

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > " + FORNECEDOR_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.fornecedor AUTO_INCREMENT = " + (FORNECEDOR_FIXOS + 1),
                   "reset AI fornecedor");

        NeoCidadeResolver cidades = NeoCidadeResolver.carregar(fb,
            carregarMapaCidade(my, getNome()),
            ctx.getConfig().getCidadeDefaultId(), ctx.getConfig().getEstadoDefaultId());

        Map<Integer, Integer> mapa = new HashMap<Integer, Integer>();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT CODIGO, CODMUNI, "
                + "CAST(PESSOA AS VARCHAR(2) CHARACTER SET OCTETS) AS PESSOA, "
                + "CAST(CNPJCPF AS VARCHAR(20) CHARACTER SET OCTETS) AS CNPJCPF, "
                + "CAST(IERG AS VARCHAR(25) CHARACTER SET OCTETS) AS IERG, "
                + "CAST(RAZAO AS VARCHAR(100) CHARACTER SET OCTETS) AS RAZAO, "
                + "CAST(FANTASIA AS VARCHAR(100) CHARACTER SET OCTETS) AS FANTASIA, "
                + "CAST(ENDERECO AS VARCHAR(100) CHARACTER SET OCTETS) AS ENDERECO, "
                + "CAST(NUMERO AS VARCHAR(20) CHARACTER SET OCTETS) AS NUMERO, "
                + "CAST(BAIRRO AS VARCHAR(60) CHARACTER SET OCTETS) AS BAIRRO, "
                + "CAST(CEP AS VARCHAR(15) CHARACTER SET OCTETS) AS CEP, "
                + "CAST(FONE1 AS VARCHAR(30) CHARACTER SET OCTETS) AS FONE1, "
                + "CAST(FONE2 AS VARCHAR(30) CHARACTER SET OCTETS) AS FONE2, "
                + "CAST(FAX AS VARCHAR(30) CHARACTER SET OCTETS) AS FAX, "
                + "CAST(CONTATO AS VARCHAR(60) CHARACTER SET OCTETS) AS CONTATO, "
                + "CAST(EMAIL AS VARCHAR(120) CHARACTER SET OCTETS) AS EMAIL, "
                + "CAST(OBSERVACAO AS VARCHAR(250) CHARACTER SET OCTETS) AS OBSERVACAO "
                + "FROM FORNECEDOR ORDER BY CODIGO");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fornecedor(tipo, cnpj_cpf, ie, nome, razao_social, "
                + "endereco, numero, bairro, cep, fone, fax, email_site, obs, "
                + "id_cidade, id_estado, id_empresa) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?, " + ID_EMPRESA + ")",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                int cod = rs.getInt("CODIGO");
                String razao = octets(rs, "RAZAO").toUpperCase();
                if (razao.isEmpty()) { ign++; continue; }

                boolean pj = "J".equalsIgnoreCase(octets(rs, "PESSOA"));
                String fantasia = octets(rs, "FANTASIA").toUpperCase();
                int[] ce = cidades.resolve(NeoUtil.inteiro(rs, "CODMUNI"));

                try {
                    pst.setString(1, pj ? "J" : "F");
                    pst.setString(2, fit(extrairNumeros(octets(rs, "CNPJCPF")), 19));
                    pst.setString(3, fit(octets(rs, "IERG"), 20));
                    pst.setString(4, fit(fantasia.isEmpty() ? razao : fantasia, 80));
                    pst.setString(5, pj ? fit(razao, 80) : "");
                    pst.setString(6, fit(octets(rs, "ENDERECO").toUpperCase(), 80));
                    pst.setString(7, fit(octets(rs, "NUMERO"), 10));
                    pst.setString(8, fit(octets(rs, "BAIRRO").toUpperCase(), 45));
                    pst.setString(9, fit(extrairNumeros(octets(rs, "CEP")), 15));
                    pst.setString(10, limparTelefone(octets(rs, "FONE1"), 14));
                    pst.setString(11, limparTelefone(octets(rs, "FAX"), 14));
                    pst.setString(12, fit(octets(rs, "EMAIL"), 80));
                    pst.setString(13, observacao(rs));
                    pst.setInt(14, ce[0]);
                    pst.setInt(15, ce[1]);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(Integer.valueOf(cod), Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[NeoFornecedorStep] CODIGO=" + cod + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "fornecedor CODIGO=" + cod + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo FORNECEDOR: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(CHAVE_MAPA, mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** Só o que não tem coluna própria no LC: 2º telefone, contato e a observação da origem. */
    private String observacao(ResultSet rs) {
        StringBuilder sb = new StringBuilder();
        String fone2 = limparTelefone(octets(rs, "FONE2"), 25);
        String contato = octets(rs, "CONTATO");
        String obs = octets(rs, "OBSERVACAO");
        if (!fone2.isEmpty())   sb.append("FONE-2: ").append(fone2).append("\n");
        if (!contato.isEmpty()) sb.append("CONTATO: ").append(contato).append("\n");
        if (!obs.isEmpty())     sb.append(obs).append("\n");
        return sb.append("MIGRACAO NEOPDV").toString();
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.fornecedor WHERE id > " + FORNECEDOR_FIXOS,
            "rollback fornecedor");
    }
}

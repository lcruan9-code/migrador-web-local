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
 * NEOPDV ({@code PRODUTO.CODNCM}) &rarr; {@code lc_sistemas.ncm}.
 *
 * <p>SCRIPT: entram só os NCM que os produtos usam, não a tabela {@code NCM} inteira — ela é a
 * tabela oficial da Receita que o NEOPDV distribui com 10.226 linhas, e o banco de referência
 * usa algumas dezenas. A descrição vem da {@code NCM} quando o código existe lá.
 *
 * <p>Deixa {@code ctx["mapaNcmNeo"]} (código de 8 dígitos &rarr; ncm.id).
 */
public class NeoNcmStep extends StepBase {

    /** NCM que o LC já traz na instalação. */
    private static final int NCM_FIXOS = 1;
    static final String CHAVE_MAPA = "mapaNcmNeo";

    @Override public String getNome() { return "NcmStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.ncm WHERE id > " + NCM_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.ncm AUTO_INCREMENT = " + (NCM_FIXOS + 1),
                   "reset AI ncm");

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT DISTINCT CAST(p.CODNCM AS VARCHAR(20) CHARACTER SET OCTETS) AS CODNCM, "
                + "CAST(n.DESCRICAO AS VARCHAR(250) CHARACTER SET OCTETS) AS DESCRICAO "
                + "FROM PRODUTO p LEFT JOIN NCM n ON n.CODIGO = p.CODNCM "
                + "WHERE p.CODNCM IS NOT NULL AND TRIM(p.CODNCM) <> ''");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.ncm(codigo, ex, descricao, aliquota_nacional, "
                + "aliquota_internacional, aliquota_estadual, aliquota_municipal, "
                + "vigenciainicio, vigenciafim, chave, versao, ativo) "
                + "VALUES (?, '', ?, 0.000, 0.000, 0.000, 0.000, NULL, NULL, '', '', 1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String codigo = NeoUtil.normNcm(octets(rs, "CODNCM"));
                if (codigo.isEmpty()) { ign++; continue; }
                if (mapa.containsKey(codigo)) continue;
                try {
                    pst.setString(1, fit(codigo, 10));
                    pst.setString(2, octets(rs, "DESCRICAO"));
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(codigo, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "ncm " + codigo + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo NCM: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(CHAVE_MAPA, mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.ncm WHERE id > " + NCM_FIXOS, "rollback ncm");
    }
}

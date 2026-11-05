package br.com.lcsistemas.syspdv.ourofarma.step;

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
 * VSM ({@code produtos.CEST}) &rarr; {@code lc_sistemas.cest}.
 *
 * <p>Como o NCM, o CEST mora no produto. Medido: 28.543 produtos com 7 caracteres, em
 * <b>235 códigos distintos</b> — coerente com os 22.328 produtos em CST 60 (substituição
 * tributária), que é quem precisa de CEST.
 *
 * <p>A coluna de destino é {@code cest} (não {@code cod_cest}, que não existe e já derrubou a
 * migração do PRODO), e o {@code ncm} do registro vai com o {@code '00000000'} do script —
 * a origem não diz a qual NCM cada CEST pertence.
 *
 * <p>Deixa {@code ctx["mapaCestOurofarma"]} ligando o <b>código</b> ao id do LC.
 */
public class OurofarmaCestStep extends StepBase {

    private static final int CEST_FIXOS = 1;
    /** O script do setor grava este NCM: a origem não liga CEST a NCM. */
    private static final String NCM_INDEFINIDO = "00000000";
    static final String CHAVE_MAPA = "mapaCestOurofarma";

    @Override public String getNome() { return "CestStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection or = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cest WHERE id > " + CEST_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.cest AUTO_INCREMENT = " + (CEST_FIXOS + 1),
                   "reset AI cest");

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        int ins = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = or.createStatement();
            rs = st.executeQuery(
                "SELECT DISTINCT TRIM(CEST) AS CEST FROM " + OfUtil.SCHEMA + ".produtos "
                + "WHERE CHAR_LENGTH(TRIM(CEST)) = 7 AND TRIM(CEST) REGEXP '^[0-9]{7}$' "
                + "ORDER BY CEST");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cest(cest, ncm, descricao) VALUES (?, ?, '')",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String codigo = OfUtil.txt(rs.getString("CEST"));
                if (codigo.isEmpty() || mapa.containsKey(codigo)) continue;
                try {
                    pst.setString(1, fit(codigo, 9));
                    pst.setString(2, NCM_INDEFINIDO);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(codigo, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "cest " + codigo + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo CEST de produtos: "
                + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(CHAVE_MAPA, mapa);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.cest WHERE id > " + CEST_FIXOS, "rollback cest");
    }
}

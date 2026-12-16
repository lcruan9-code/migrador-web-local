package br.com.lcsistemas.syspdv.torontoweb.step;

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
 * TORONTO WEB (MySQL {@code produto.cest}) → {@code lc_sistemas.cest}.
 *
 * <p>Mesma regra do NCM: sai do PRODUTO, não da {@code tabelacest} (798 linhas, a tabela
 * oficial). MEDIDO em 16/12/2026: os 1.079 produtos usam <b>UM</b> CEST de 7 dígitos
 * ({@code 2600100}, num produto só).
 *
 * <p>MEDIDO também: {@code tabelacest.CCDNCM} é NULL nas 798 linhas, então nem daria para
 * casar CEST com NCM por ali — o {@code ncm} do destino vai com o preenchimento neutro,
 * igual ao script do setor.
 */
public class TorontoCestStep extends StepBase {

    /** Quantos CEST o LC traz de fábrica. */
    private static final int FIXOS = 1;

    @Override public String getNome() { return "CestStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection or = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cest WHERE id > " + FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.cest AUTO_INCREMENT = "
            + (FIXOS + 1), "reset AI cest");

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        int ins = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = or.createStatement();
            rs = st.executeQuery(
                "SELECT DISTINCT TRIM(p.cest) AS cest FROM produto p"
              + " WHERE CHAR_LENGTH(TRIM(p.cest)) = 7 AND TRIM(p.cest) <> '0000000'"
              + " ORDER BY 1");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cest(cest, ncm, descricao)"
              + " VALUES (?,'00000000','')",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String cest = TorontoUtil.s(rs.getString(1));
                if (cest.length() != 7) continue;
                try {
                    pst.setString(1, fit(cest, 7));
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(cest, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[" + getNome() + "] cest=" + cest + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cest " + cest + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo CEST do produto: "
                + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put("mapaCestToronto", mapa);
        LOG.info("[" + getNome() + "] CESTs distintos em uso pelos produtos=" + ins);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.cest WHERE id > " + FIXOS, "rollback TorontoCestStep");
    }
}

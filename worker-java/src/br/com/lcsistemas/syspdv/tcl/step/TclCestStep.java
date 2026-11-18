package br.com.lcsistemas.syspdv.tcl.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * TCL ERP ({@code tclerp.produto.CODIGO_CEST}) → {@code lc_sistemas.cest}.
 *
 * <p>O CEST não tem tabela própria na origem: mora como texto no produto. Só entra o que tem
 * exatamente 7 dígitos — qualquer outra coisa ali é lixo de digitação, e um CEST inválido no
 * LC quebra a NFC-e no balcão, não aqui.
 *
 * <p>O mapa sai por <b>código</b>, que é o que o produto tem na mão.
 */
public class TclCestStep extends StepBase {

    @Override public String getNome() { return "CestStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my     = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cest WHERE id > 1");
        execIgnore(my, "ALTER TABLE lc_sistemas.cest AUTO_INCREMENT = 2", "reset AI cest");

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        int ins = 0;

        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT DISTINCT CODIGO_CEST FROM tclerp.produto "
                + "WHERE CODIGO_CEST IS NOT NULL AND CHAR_LENGTH(TRIM(CODIGO_CEST)) = 7");
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cest(cest, ncm, descricao) VALUES (?,'00000000','')",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String cest = fit(rs.getString(1), 9).trim();
                if (cest.length() != 7 || !cest.matches("\\d{7}")) continue;
                if (mapa.containsKey(cest)) continue;

                pst.setString(1, cest);
                pst.executeUpdate();
                ResultSet gk = pst.getGeneratedKeys();
                if (gk.next()) mapa.put(cest, gk.getInt(1));
                close(gk);
                ins++;
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo produto.CODIGO_CEST: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.setMapaCest(mapa);
        contarInseridos(ctx, ins);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cest WHERE id > 1",
            "rollback TclCestStep");
    }
}

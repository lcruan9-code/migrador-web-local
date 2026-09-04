package br.com.lcsistemas.syspdv.galago.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * GALAGO PRODUTOS.CEST (distinct, 7 dígitos, &gt;0) → lc_sistemas.cest.
 * Espelha o bloco CEST do .txt (cest, ncm '00000000', descricao vazia).
 */
public class GalagoCestStep extends GalagoStepBase {

    @Override public String getNome() { return "CestStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cest WHERE id > 1");

        Set<String> cests = new LinkedHashSet<>();
        try (Statement st = fb.createStatement();
             ResultSet rs = st.executeQuery("SELECT CEST FROM PRODUTOS GROUP BY CEST")) {
            while (rs.next()) {
                String c = digits(sCol(rs, "CEST"));
                if (c.length() == 7 && !"0000000".equals(c)) cests.add(c);
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo PRODUTOS.CEST: " + e.getMessage(), e);
        }

        int ins = 0, err = 0;
        try (PreparedStatement pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.cest(cest, ncm, descricao) VALUES (?, '00000000', '')")) {
            for (String c : cests) {
                try { pst.setString(1, c); pst.executeUpdate(); ins++; }
                catch (SQLException e) { err++; guardarAmostraErro(ctx, "cest " + c + " → " + e.getMessage()); }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro inserindo cest: " + e.getMessage(), e);
        }

        contarInseridos(ctx, ins); contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cest WHERE id > 1", "rollback CestStep");
    }
}

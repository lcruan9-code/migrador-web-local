package br.com.lcsistemas.syspdv.smallsoft.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * SMALLSOFT ({@code ESTOQUE.CEST}) &rarr; {@code lc_sistemas.cest}.
 *
 * <p>SCRIPT: entra o CEST de 7 dígitos, sem NCM amarrado (787 produtos têm o campo preenchido
 * no banco de referência).
 */
public class SmCestStep extends StepBase {

    @Override public String getNome() { return "CestStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cest WHERE id > 1");
        execIgnore(my, "ALTER TABLE lc_sistemas.cest AUTO_INCREMENT = 2", "reset AI cest");

        int ins = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT DISTINCT CEST FROM ESTOQUE");

            pst = prepararInsert(my, "INSERT INTO lc_sistemas.cest(cest, ncm, descricao) VALUES (?, '00000000', '')");

            Set<String> vistos = new HashSet<String>();
            while (rs.next()) {
                String v = SmUtil.cest(rs.getString(1));
                if (v.isEmpty() || !vistos.add(v)) continue;
                try {
                    pst.setString(1, v);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "cest " + v + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo ESTOQUE.CEST: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.setMapaCest(carregarMapa(my));
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    private Map<String, Integer> carregarMapa(Connection my) throws MigracaoException {
        Map<String, Integer> mapa = new HashMap<String, Integer>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, cest FROM lc_sistemas.cest");
            while (rs.next()) {
                String c = SmUtil.txt(rs.getString(2));
                if (!c.isEmpty() && !mapa.containsKey(c)) mapa.put(c, Integer.valueOf(rs.getInt(1)));
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo lc_sistemas.cest: " + e.getMessage(), e);
        } finally { close(rs); close(st); }
        return mapa;
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cest WHERE id > 1", "rollback cest");
    }
}

package br.com.lcsistemas.syspdv.jc.step;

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
 * JC Sistemas (CEST do {@code PRODUTOS}) &rarr; {@code lc_sistemas.cest}.
 *
 * <p>Como o NCM, o CEST muda de coluna conforme a versão do JC — {@code FREQCOMP} na
 * antiga, {@code CEST} na nova ({@link JcUtil#COL_CEST}).
 *
 * <p>SCRIPT: outra coluna de nome enganoso; limpeza em {@link JcUtil#cest(String)}, e o CEST
 * entra sem NCM amarrado.
 */
public class JcCestStep extends StepBase {

    private static final String NCM_VAZIO = "00000000";

    @Override public String getNome() { return "CestStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cest WHERE id > 1");
        execIgnore(my, "ALTER TABLE lc_sistemas.cest AUTO_INCREMENT = 2", "reset AI cest");

        int ins = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery("SELECT DISTINCT "
                + JcUtil.proj(probeColumns(ms, "dbo.Produtos"), "CEST_ORIG", JcUtil.COL_CEST)
                + " FROM dbo.Produtos");

            pst = prepararInsert(my, "INSERT INTO lc_sistemas.cest(cest, ncm, descricao) "
                + "VALUES (?, '" + NCM_VAZIO + "', '')");

            Set<String> vistos = new HashSet<String>();
            while (rs.next()) {
                String cest = JcUtil.cest(rs.getString("CEST_ORIG"));
                if (cest.isEmpty() || !vistos.add(cest)) continue;
                try {
                    pst.setString(1, cest);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "cest " + cest + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo o CEST de Produtos: " + e.getMessage(), e);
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
                String c = JcUtil.txt(rs.getString(2));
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

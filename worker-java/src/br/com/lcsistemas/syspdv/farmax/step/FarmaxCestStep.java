package br.com.lcsistemas.syspdv.farmax.step;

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
 * FARMAX ({@code PRODUTOS.CEST}) → {@code lc_sistemas.cest}.
 *
 * <p>SCRIPT — a CORREÇÃO antes do insert: {@code cest = trim(cest)},
 * {@code replace(cest,'.','')} e {@code if(length(cest)=6, concat('0',cest), cest)}; entra o
 * que fica com 7 dígitos e diferente de zero, sempre com o NCM coringa {@code '00000000'}
 * (o CEST da origem não vem amarrado a um NCM).
 */
public class FarmaxCestStep extends StepBase {

    private static final String NCM_CORINGA = "00000000";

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
            rs = st.executeQuery("SELECT DISTINCT CEST FROM PRODUTOS");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cest(cest, ncm, descricao) VALUES (?, ?, '')");

            Set<String> vistos = new HashSet<String>();
            while (rs.next()) {
                String cest = norm(rs.getString(1));
                if (cest.isEmpty() || !vistos.add(cest)) continue;
                try {
                    pst.setString(1, cest);
                    pst.setString(2, NCM_CORINGA);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "cest " + cest + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo PRODUTOS.CEST: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.setMapaCest(carregarMapa(my));
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    /** SCRIPT: tira pontuação, completa 6 dígitos com zero à esquerda, exige 7 e diferente de zero. */
    static String norm(String raw) {
        if (raw == null) return "";
        String so = raw.replaceAll("[^0-9]", "");
        if (so.length() == 6) so = "0" + so;
        if (so.length() != 7 || "0000000".equals(so)) return "";
        return so;
    }

    private Map<String, Integer> carregarMapa(Connection my) throws MigracaoException {
        Map<String, Integer> mapa = new HashMap<String, Integer>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, cest FROM lc_sistemas.cest");
            while (rs.next()) {
                String c = rs.getString(2);
                if (c != null && !c.trim().isEmpty()) mapa.put(c.trim(), rs.getInt(1));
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

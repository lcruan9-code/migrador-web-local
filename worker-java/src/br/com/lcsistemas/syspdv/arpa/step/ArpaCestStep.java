package br.com.lcsistemas.syspdv.arpa.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * ARPA (Postgres public.produtos.cest) → lc_sistemas.cest
 *
 * Espelha o bloco CEST do script: distinct cest (7 dígitos, sem ponto),
 * insere (cest, ncm='00000000', descricao='') e monta mapa cest → id ("mapaCestArpa").
 */
public class ArpaCestStep extends StepBase {

    @Override public String getNome() { return "CestStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cest WHERE id > 1");

        int ins = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery("SELECT DISTINCT cest FROM produtos WHERE cest IS NOT NULL");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.cest(cest, ncm, descricao) VALUES (?, '00000000', '')");
            Set<String> vistos = new HashSet<>();
            while (rs.next()) {
                String raw = rs.getString(1);
                if (raw == null) continue;
                String cest = raw.trim().replaceAll("[^0-9]", "");   // remove ponto
                if (cest.length() != 7) continue;                    // script: length=7
                if (!vistos.add(cest)) continue;
                pst.setString(1, cest);
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo produtos.cest: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        // mapa cest → id
        Map<String, Integer> mapa = new HashMap<>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, cest FROM lc_sistemas.cest");
            while (rm.next()) mapa.put(rm.getString(2), rm.getInt(1));
        } catch (SQLException e) {
            LOG.warning("[ArpaCestStep] mapa: " + e.getMessage());
        } finally { close(rm); close(sm); }

        ctx.put("mapaCestArpa", mapa);
        contarInseridos(ctx, ins);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cest WHERE id > 1", "rollback ArpaCestStep");
    }
}

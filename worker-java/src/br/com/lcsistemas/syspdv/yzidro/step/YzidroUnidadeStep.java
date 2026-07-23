package br.com.lcsistemas.syspdv.yzidro.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * YZIDRO (Postgres public.produto.pro_unidade) → lc_sistemas.unidade
 * Mapa keyed por UPPER(pro_unidade) → unidade.id (ctx.setMapaUnidade).
 */
public class YzidroUnidadeStep extends StepBase {

    @Override public String getNome() { return "UnidadeStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.unidade WHERE id > 36");

        Set<String> existentes = new HashSet<>();
        Statement stMy0 = null; ResultSet rsMy0 = null;
        try {
            stMy0 = my.createStatement();
            rsMy0 = stMy0.executeQuery("SELECT descricao FROM lc_sistemas.unidade");
            while (rsMy0.next()) { String d = rsMy0.getString(1); if (d != null) existentes.add(d.trim().toUpperCase()); }
        } catch (SQLException e) { LOG.warning("[YzidroUnidadeStep] " + e.getMessage()); }
        finally { close(rsMy0); close(stMy0); }

        int ins = 0;
        PreparedStatement pst = null; Statement st = null; ResultSet rs = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery("SELECT DISTINCT pro_unidade FROM public.produto WHERE char_length(trim(pro_unidade)) >= 1");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.unidade(descricao, nome, fator_conversao, datahora_alteracao, ativo) VALUES (?,'','1.000',NOW(),1)");
            while (rs.next()) {
                String und = rs.getString(1);
                if (und == null || und.trim().isEmpty()) continue;
                und = und.trim();
                if (existentes.contains(und.toUpperCase())) continue;
                pst.setString(1, fit(und, 20));
                try { pst.executeUpdate(); ins++; existentes.add(und.toUpperCase()); } catch (SQLException e) { /* dup */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo pro_unidade: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        Map<String, Integer> mapa = new HashMap<>();
        Statement stMy = null; ResultSet rsMy = null;
        try {
            stMy = my.createStatement();
            rsMy = stMy.executeQuery("SELECT id, descricao FROM lc_sistemas.unidade");
            while (rsMy.next()) { String d = rsMy.getString(2); if (d != null) mapa.put(d.trim().toUpperCase(), rsMy.getInt(1)); }
        } catch (SQLException e) { LOG.warning("[YzidroUnidadeStep] mapa: " + e.getMessage()); }
        finally { close(rsMy); close(stMy); }

        ctx.setMapaUnidade(mapa);
        contarInseridos(ctx, ins);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.unidade WHERE id > 36", "rollback YzidroUnidadeStep");
    }
}

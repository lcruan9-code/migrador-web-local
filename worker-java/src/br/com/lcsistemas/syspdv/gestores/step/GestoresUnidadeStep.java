package br.com.lcsistemas.syspdv.gestores.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * GESTORES (Postgres public.cad_unidade) → lc_sistemas.unidade
 * Mapa est_produto.id_unidade → unidade.id ("mapaUnidadeGestores").
 */
public class GestoresUnidadeStep extends StepBase {

    @Override public String getNome() { return "UnidadeStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        Set<String> existentes = new HashSet<>();
        Statement se = null; ResultSet re = null;
        try {
            se = my.createStatement();
            re = se.executeQuery("SELECT descricao FROM lc_sistemas.unidade");
            while (re.next()) { String d = re.getString(1); if (d != null) existentes.add(d.trim().toUpperCase()); }
        } catch (SQLException e) { LOG.warning("[GestoresUnidadeStep] existentes: " + e.getMessage()); }
        finally { close(re); close(se); }

        int ins = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery("SELECT DISTINCT desc_un FROM cad_unidade WHERE length(trim(desc_un)) >= 1");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.unidade(descricao, nome, fator_conversao, datahora_alteracao, ativo) " +
                "VALUES (?, '', 1, CURRENT_TIMESTAMP, '1')");
            Set<String> vistos = new HashSet<>();
            while (rs.next()) {
                String raw = rs.getString(1);
                if (raw == null) continue;
                // descricao limitada a 6 — >6 quebra a tela de produtos (não alterar o schema)
                String desc = fit(raw, 6);
                String key  = desc.toUpperCase();
                if (desc.isEmpty() || existentes.contains(key) || !vistos.add(key)) continue;
                pst.setString(1, desc);
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* dup */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo cad_unidade: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        // descricao(UPPER) → unidade.id (inclui fixas)
        Map<String, Integer> unByDesc = new HashMap<>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, descricao FROM lc_sistemas.unidade");
            while (rm.next()) { String d = rm.getString(2); if (d != null) unByDesc.put(d.trim().toUpperCase(), rm.getInt(1)); }
        } catch (SQLException e) { LOG.warning("[GestoresUnidadeStep] unByDesc: " + e.getMessage()); }
        finally { close(rm); close(sm); }

        // id_unidade → unidade.id (via desc_un)
        Map<Integer, Integer> mapa = new HashMap<>();
        Statement sg = null; ResultSet rg = null;
        try {
            sg = pg.createStatement();
            rg = sg.executeQuery("SELECT id_unidade, desc_un FROM cad_unidade WHERE desc_un IS NOT NULL");
            while (rg.next()) {
                int idUn = rg.getInt(1);
                String d = fit(rg.getString(2), 6).toUpperCase();   // casa com a descricao gravada (fit 6)
                Integer id = unByDesc.get(d);
                if (id != null) mapa.put(idUn, id);
            }
        } catch (SQLException e) { LOG.warning("[GestoresUnidadeStep] mapa: " + e.getMessage()); }
        finally { close(rg); close(sg); }

        ctx.put("mapaUnidadeGestores", mapa);
        contarInseridos(ctx, ins);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.unidade WHERE id > 36", "rollback GestoresUnidadeStep");
    }
}

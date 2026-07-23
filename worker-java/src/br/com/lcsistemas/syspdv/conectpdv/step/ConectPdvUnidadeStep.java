package br.com.lcsistemas.syspdv.conectpdv.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * CONECT PDV (Firebird CADASTRODESCRICAO.UN) → lc_sistemas.unidade
 * Corrige un='5' → 'UN' e ignora un que começa com '7' (espelha o script).
 * Preserva as 36 unidades padrão. Monta ctx.mapaUnidade (descricao → id). Máx 6 chars.
 */
public class ConectPdvUnidadeStep extends StepBase {

    @Override public String getNome() { return "UnidadeStep"; }

    /** Aplica a correção do script: '5' vira 'UN'. */
    static String corrigeUn(String un) {
        String u = un == null ? "" : un.trim();
        return "5".equals(u) ? "UN" : u;
    }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.unidade WHERE id > 36");

        Set<String> existentes = new HashSet<>();
        Statement se = null; ResultSet re = null;
        try {
            se = my.createStatement();
            re = se.executeQuery("SELECT descricao FROM lc_sistemas.unidade");
            while (re.next()) { String d = re.getString(1); if (d != null) existentes.add(d.trim().toUpperCase()); }
        } catch (SQLException e) { LOG.warning("[ConectPdvUnidadeStep] existentes: " + e.getMessage()); }
        finally { close(re); close(se); }

        int ins = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT DISTINCT UN FROM CADASTRODESCRICAO");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.unidade(descricao, nome, fator_conversao, datahora_alteracao, ativo) " +
                "VALUES (?, '', 1.000, CURRENT_TIMESTAMP, 1)");
            Set<String> vistos = new HashSet<>();
            while (rs.next()) {
                String raw = rs.getString(1);
                if (raw == null) continue;
                String und = fit(corrigeUn(raw), 6).toUpperCase();   // glitch unidade: máx 6
                if (und.isEmpty() || und.startsWith("7")) continue;   // ignora '7%'
                if (existentes.contains(und) || !vistos.add(und)) continue;
                pst.setString(1, und);
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo CADASTRODESCRICAO.UN: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        Map<String, Integer> mapa = new HashMap<>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, descricao FROM lc_sistemas.unidade");
            while (rm.next()) { String d = rm.getString(2); if (d != null) mapa.put(d.trim().toUpperCase(), rm.getInt(1)); }
        } catch (SQLException e) { LOG.warning("[ConectPdvUnidadeStep] mapa: " + e.getMessage()); }
        finally { close(rm); close(sm); }

        ctx.setMapaUnidade(mapa);
        contarInseridos(ctx, ins);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.unidade WHERE id > 36", "rollback ConectPdvUnidadeStep");
    }
}

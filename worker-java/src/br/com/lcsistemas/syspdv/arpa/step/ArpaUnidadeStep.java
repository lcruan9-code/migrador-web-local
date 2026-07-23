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
 * ARPA (Postgres public.produtos.unidade) → lc_sistemas.unidade
 *
 * Espelha o bloco UNIDADE do script: insere as unidades distintas que ainda não
 * existem (preserva as 36 fixas) e monta mapa unidade(UPPER) → id ("mapaUnidadeArpa").
 */
public class ArpaUnidadeStep extends StepBase {

    @Override public String getNome() { return "UnidadeStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        // Unidades já existentes no destino (descricao UPPER) — não duplicar
        Set<String> existentes = new HashSet<>();
        Statement se = null; ResultSet re = null;
        try {
            se = my.createStatement();
            re = se.executeQuery("SELECT descricao FROM lc_sistemas.unidade");
            while (re.next()) {
                String d = re.getString(1);
                if (d != null) existentes.add(d.trim().toUpperCase());
            }
        } catch (SQLException e) {
            LOG.warning("[ArpaUnidadeStep] existentes: " + e.getMessage());
        } finally { close(re); close(se); }

        int ins = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(
                "SELECT DISTINCT unidade FROM produtos WHERE length(trim(unidade)) >= 1");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.unidade(descricao, nome, fator_conversao, " +
                "datahora_alteracao, ativo) VALUES (?, ?, 0, CURRENT_TIMESTAMP, '1')");
            Set<String> vistos = new HashSet<>();
            while (rs.next()) {
                String raw = rs.getString(1);
                if (raw == null) continue;
                String un = raw.trim();
                if (un.isEmpty()) continue;
                String key = un.toUpperCase();
                if (existentes.contains(key) || !vistos.add(key)) continue;
                // descricao limitada a 6 — >6 quebra a tela de produtos (não alterar o schema)
                pst.setString(1, fit(un, 6));
                pst.setString(2, fit(un, 30));
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo produtos.unidade: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        // mapa unidade(UPPER) → id (inclui as fixas, p/ produtos resolverem qualquer uma)
        Map<String, Integer> mapa = new HashMap<>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, descricao FROM lc_sistemas.unidade");
            while (rm.next()) {
                String d = rm.getString(2);
                if (d != null) mapa.put(d.trim().toUpperCase(), rm.getInt(1));
            }
        } catch (SQLException e) {
            LOG.warning("[ArpaUnidadeStep] mapa: " + e.getMessage());
        } finally { close(rm); close(sm); }

        ctx.put("mapaUnidadeArpa", mapa);
        contarInseridos(ctx, ins);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.unidade WHERE id > 36", "rollback ArpaUnidadeStep");
    }
}

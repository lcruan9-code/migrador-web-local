package br.com.lcsistemas.syspdv.linkpro.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * LINK PRO (Postgres public.prod_unidade) → lc_sistemas.unidade
 *
 * <p>Espelha o bloco UNIDADE do script (linhas 91-106): insere as unidades
 * distintas que ainda não existem (preserva as 36 fixas) e monta o mapa
 * id_prod_unidade → unidade.id ("mapaUnidadeLinkPro").
 *
 * <p>Campos: descricao, descricao_completa→nome, numero_casas_decimais→
 * fator_conversao (default 1 quando 0/nulo).
 */
public class LinkProUnidadeStep extends StepBase {

    @Override public String getNome() { return "UnidadeStep"; }

    /** descricao limitada a 6 — >6 quebra a tela de produtos (lição herdada do ARPA). */
    private static final int MAX_DESC = 6;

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
            LOG.warning("[LinkProUnidadeStep] existentes: " + e.getMessage());
        } finally { close(re); close(se); }

        int ins = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(
                "SELECT descricao, descricao_completa, numero_casas_decimais " +
                "FROM prod_unidade WHERE length(trim(descricao)) >= 1");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.unidade(descricao, nome, fator_conversao, " +
                "datahora_alteracao, ativo) VALUES (?, ?, ?, CURRENT_TIMESTAMP, '1')");
            Set<String> vistos = new HashSet<>();
            while (rs.next()) {
                String rawDesc = rs.getString(1);
                if (rawDesc == null) continue;
                String desc = fit(rawDesc, MAX_DESC);
                if (desc.isEmpty()) continue;
                String key = desc.toUpperCase();
                if (existentes.contains(key) || !vistos.add(key)) continue;
                String nome  = fit(rs.getString(2), 30);
                double fator = fatorConversao(rs.getString(3));
                pst.setString(1, desc);
                pst.setString(2, nome.isEmpty() ? desc : nome);
                pst.setDouble(3, fator);
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo prod_unidade: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        // unidade.descricao(UPPER) → id (inclui as fixas)
        Map<String, Integer> unidByDesc = new HashMap<>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, descricao FROM lc_sistemas.unidade");
            while (rm.next()) {
                String d = rm.getString(2);
                if (d != null) unidByDesc.put(d.trim().toUpperCase(), rm.getInt(1));
            }
        } catch (SQLException e) {
            LOG.warning("[LinkProUnidadeStep] unidByDesc: " + e.getMessage());
        } finally { close(rm); close(sm); }

        // id_prod_unidade → unidade.id (via descricao)
        Map<Integer, Integer> mapa = new HashMap<>();
        Statement sg = null; ResultSet rg = null;
        try {
            sg = pg.createStatement();
            rg = sg.executeQuery("SELECT id_prod_unidade, descricao FROM prod_unidade WHERE descricao IS NOT NULL");
            while (rg.next()) {
                int idUn    = rg.getInt(1);
                String desc = fit(rg.getString(2), MAX_DESC).toUpperCase();
                Integer id  = unidByDesc.get(desc);
                if (idUn > 0 && id != null) mapa.put(idUn, id);
            }
        } catch (SQLException e) {
            LOG.warning("[LinkProUnidadeStep] mapa prod_unidade: " + e.getMessage());
        } finally { close(rg); close(sg); }

        ctx.put("mapaUnidadeLinkPro", mapa);
        contarInseridos(ctx, ins);
    }

    /** numero_casas_decimais → fator_conversao; 0/nulo/inválido → 1. */
    private static double fatorConversao(String raw) {
        if (raw == null) return 1.0;
        String v = raw.trim().replace(',', '.');
        if (v.isEmpty()) return 1.0;
        try {
            double d = Double.parseDouble(v);
            return d <= 0 ? 1.0 : d;
        } catch (NumberFormatException e) {
            return 1.0;
        }
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.unidade WHERE id > 36", "rollback LinkProUnidadeStep");
    }
}

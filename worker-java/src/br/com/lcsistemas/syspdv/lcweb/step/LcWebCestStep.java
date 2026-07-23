package br.com.lcsistemas.syspdv.lcweb.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * LC WEB (Postgres) → lc_sistemas.cest
 * Códigos de CEST usados pelos produtos, via produto → produto_tributacao → grupo_tributacao_saida → cest.
 * Só os de 7 dígitos. Coluna destino é `cest`. Mapa codigo → lc.id (setMapaCest).
 */
public class LcWebCestStep extends StepBase {

    @Override public String getNome() { return "CestStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cest WHERE id > 1");

        int ins = 0;
        PreparedStatement pst = null; Statement st = null; ResultSet rs = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(
                "SELECT DISTINCT ce.codigo FROM public.produto p " +
                "JOIN public.produto_tributacao trib ON trib.id_produto = p.id " +
                "JOIN public.grupo_tributacao_saida g ON g.id = trib.id_grupo_tributacao_saida " +
                "JOIN public.cest ce ON ce.id = g.id_cest WHERE ce.codigo IS NOT NULL");
            pst = my.prepareStatement(
                "INSERT IGNORE INTO lc_sistemas.cest(cest, ncm, descricao) VALUES (?, '00000000', '')");
            while (rs.next()) {
                String cest = rs.getString(1);
                if (cest == null) continue;
                cest = cest.trim().replaceAll("[^0-9]", "");
                if (cest.length() != 7) continue;
                pst.setString(1, cest);
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* dup */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo CEST (cadeia tributos): " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        Map<String, Integer> mapa = new HashMap<>();
        Statement stMy = null; ResultSet rsMy = null;
        try {
            stMy = my.createStatement();
            rsMy = stMy.executeQuery("SELECT id, cest FROM lc_sistemas.cest");
            while (rsMy.next()) { String c = rsMy.getString(2); if (c != null) mapa.put(c.trim(), rsMy.getInt(1)); }
        } catch (SQLException e) { LOG.warning("[LcWebCestStep] mapa: " + e.getMessage()); }
        finally { close(rsMy); close(stMy); }

        ctx.setMapaCest(mapa);
        contarInseridos(ctx, ins);
    }
}

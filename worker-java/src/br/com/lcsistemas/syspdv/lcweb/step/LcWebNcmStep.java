package br.com.lcsistemas.syspdv.lcweb.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * LC WEB (Postgres) → lc_sistemas.ncm
 * Códigos de NCM usados pelos produtos, via produto → produto_tributacao → grupo_tributacao_saida → ncm.
 * Só os de 8 dígitos. Mapa codigo → lc.id em ctx (setMapaNcm).
 */
public class LcWebNcmStep extends StepBase {

    @Override public String getNome() { return "NcmStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.ncm WHERE id > 1");

        int ins = 0;
        PreparedStatement pst = null; Statement st = null; ResultSet rs = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(
                "SELECT DISTINCT n.codigo FROM public.produto p " +
                "JOIN public.produto_tributacao trib ON trib.id_produto = p.id " +
                "JOIN public.grupo_tributacao_saida g ON g.id = trib.id_grupo_tributacao_saida " +
                "JOIN public.ncm n ON n.id = g.id_ncm WHERE n.codigo IS NOT NULL");
            pst = my.prepareStatement(
                "INSERT IGNORE INTO lc_sistemas.ncm(codigo, ex, descricao, aliquota_nacional, aliquota_internacional, " +
                "aliquota_estadual, aliquota_municipal, vigenciainicio, vigenciafim, chave, versao, ativo) " +
                "VALUES (?, '', '', 0, 0, 0, 0, null, null, '', '', 1)");
            while (rs.next()) {
                String ncm = rs.getString(1);
                if (ncm == null) continue;
                ncm = ncm.trim().replaceAll("[^0-9]", "");
                if (ncm.length() != 8 || ncm.equals("00000000")) continue;
                pst.setString(1, ncm);
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* dup */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo NCM (cadeia tributos): " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        Map<String, Integer> mapa = new HashMap<>();
        Statement stMy = null; ResultSet rsMy = null;
        try {
            stMy = my.createStatement();
            rsMy = stMy.executeQuery("SELECT id, codigo FROM lc_sistemas.ncm");
            while (rsMy.next()) { String c = rsMy.getString(2); if (c != null) mapa.put(c.trim(), rsMy.getInt(1)); }
        } catch (SQLException e) { LOG.warning("[LcWebNcmStep] mapa: " + e.getMessage()); }
        finally { close(rsMy); close(stMy); }

        ctx.setMapaNcm(mapa);
        contarInseridos(ctx, ins);
    }
}

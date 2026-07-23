package br.com.lcsistemas.syspdv.better.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * BETTER DESKTOP (SQL Server dbo.ncmbd) → lc_sistemas.ncm
 *
 * <p>SCRIPT.txt (linhas 20-45): ncmbd.codigo com replace('.',''); só os NCMs
 * REFERENCIADOS por produto (via cadastroprodutosbd.codigoncm = ncmbd.idncm),
 * length=8 e &gt; 0. Depois o produto resolve id_ncm via
 * {@code cadastroprodutosbd.codigoncm → ncmbd.idncm → ncmbd.codigo → ncm.codigo}.
 * Aqui montamos ctx["mapaNcmBetter"]: ncmbd.idncm (String) → ncm.id (destino).
 */
public class BetterNcmStep extends StepBase {

    @Override public String getNome() { return "NcmStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.ncm WHERE id > 1");

        int ins = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            // Só NCMs usados por algum produto (espelha o INSERT do SCRIPT a partir de cadastroprodutosbd)
            rs = st.executeQuery(
                "SELECT DISTINCT CAST(n.codigo AS VARCHAR(30)) AS codigo FROM dbo.ncmbd n " +
                "INNER JOIN dbo.cadastroprodutosbd c ON c.codigoncm = n.idncm WHERE n.codigo IS NOT NULL");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.ncm(codigo, ex, descricao, aliquota_nacional, " +
                "aliquota_internacional, aliquota_estadual, aliquota_municipal, " +
                "vigenciainicio, vigenciafim, chave, versao, ativo) " +
                "VALUES (?, '', '', 0, 0, 0, 0, NULL, NULL, '', '', 1)");
            Set<String> vistos = new HashSet<>();
            while (rs.next()) {
                String ncm = limpar(rs.getString(1));
                if (ncm.length() != 8 || "00000000".equals(ncm)) continue;
                if (!vistos.add(ncm)) continue;
                pst.setString(1, ncm);
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo ncmbd: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        // codigo(8 díg) → ncm.id (destino)
        Map<String, Integer> ncmByCod = new HashMap<>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, codigo FROM lc_sistemas.ncm");
            while (rm.next()) { String c = rm.getString(2); if (c != null) ncmByCod.put(c.trim(), rm.getInt(1)); }
        } catch (SQLException e) { LOG.warning("[BetterNcmStep] ncmByCod: " + e.getMessage()); }
        finally { close(rm); close(sm); }

        // ncmbd.idncm → ncm.id (via codigo limpo)
        Map<String, Integer> mapa = new HashMap<>();
        Statement sg = null; ResultSet rg = null;
        try {
            sg = ms.createStatement();
            rg = sg.executeQuery(
                "SELECT CAST(idncm AS VARCHAR(30)) AS id, CAST(codigo AS VARCHAR(30)) AS codigo FROM dbo.ncmbd WHERE codigo IS NOT NULL");
            while (rg.next()) {
                String id = rg.getString(1);
                String cod = limpar(rg.getString(2));
                Integer ncmId = ncmByCod.get(cod);
                if (id != null && ncmId != null) mapa.put(id.trim(), ncmId);
            }
        } catch (SQLException e) { LOG.warning("[BetterNcmStep] mapa: " + e.getMessage()); }
        finally { close(rg); close(sg); }

        ctx.put("mapaNcmBetter", mapa);
        contarInseridos(ctx, ins);
    }

    /** replace('.','') + só dígitos + pad 7→8 (defensivo). */
    static String limpar(String raw) {
        if (raw == null) return "";
        String c = raw.replace(".", "").trim().replaceAll("[^0-9]", "");
        if (c.length() == 7) c = "0" + c;
        return c;
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.ncm WHERE id > 1", "rollback BetterNcmStep");
    }
}

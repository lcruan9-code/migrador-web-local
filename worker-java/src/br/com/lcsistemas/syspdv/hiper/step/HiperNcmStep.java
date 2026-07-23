package br.com.lcsistemas.syspdv.hiper.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * HIPER (SQL Server dbo.produto.id_ncm) → lc_sistemas.ncm
 *
 * <p>SCRIPT.txt (linhas 78-94): produto.id_ncm é o CÓDIGO NCM com pontos (ex "8708.93.00");
 * com replace('.',''), só length=8 e &gt; 0. O produto resolve id_ncm via
 * {@code ncm.codigo = replace(produto.id_ncm,'.','')}. Monta ctx["mapaNcmHiper"]:
 * codigo(8 díg) → ncm.id (destino).
 */
public class HiperNcmStep extends StepBase {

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
            rs = st.executeQuery(
                "SELECT DISTINCT CAST(id_ncm AS VARCHAR(30)) AS id_ncm FROM dbo.produto WHERE id_ncm IS NOT NULL");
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
            throw new MigracaoException(getNome(), "Erro lendo produto.id_ncm: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        Map<String, Integer> mapa = new HashMap<>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, codigo FROM lc_sistemas.ncm");
            while (rm.next()) { String c = rm.getString(2); if (c != null) mapa.put(c.trim(), rm.getInt(1)); }
        } catch (SQLException e) { LOG.warning("[HiperNcmStep] mapa: " + e.getMessage()); }
        finally { close(rm); close(sm); }

        ctx.put("mapaNcmHiper", mapa);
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
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.ncm WHERE id > 1", "rollback HiperNcmStep");
    }
}

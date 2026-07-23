package br.com.lcsistemas.syspdv.sti3.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * STI3 (MySQL sti3database.produtos.clasFiscal) → lc_sistemas.ncm
 *
 * <p>SCRIPT.txt (linhas 57-72): CORREÇÃO — remove '.', trim; só length=8 e clasfiscal &gt; 0.
 * ncm(codigo, ex='', descricao='', aliquotas=0, chave='', versao='', ativo=1). Monta
 * {@code ctx.mapaNcm}: codigo(8 díg) → ncm.id. O produto resolve id_ncm via
 * {@code ncm.codigo = clasfiscal(corrigido)}.
 */
public class Sti3NcmStep extends StepBase {

    @Override public String getNome() { return "NcmStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my     = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.ncm WHERE id > 1");
        execIgnore(my, "ALTER TABLE lc_sistemas.ncm AUTO_INCREMENT = 2", "reset AI ncm");

        int ins = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT DISTINCT clasFiscal FROM sti3database.produtos WHERE clasFiscal IS NOT NULL");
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
            throw new MigracaoException(getNome(), "Erro lendo produtos.clasFiscal: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        Map<String, Integer> mapa = new HashMap<>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, codigo FROM lc_sistemas.ncm");
            while (rm.next()) { String c = rm.getString(2); if (c != null) mapa.put(c.trim(), rm.getInt(1)); }
        } catch (SQLException e) { LOG.warning("[Sti3NcmStep] mapa: " + e.getMessage()); }
        finally { close(rm); close(sm); }

        ctx.setMapaNcm(mapa);
        contarInseridos(ctx, ins);
    }

    /** replace('.',''), só dígitos. */
    static String limpar(String raw) {
        if (raw == null) return "";
        return raw.replace(".", "").trim().replaceAll("[^0-9]", "");
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.ncm WHERE id > 1", "rollback Sti3NcmStep");
    }
}

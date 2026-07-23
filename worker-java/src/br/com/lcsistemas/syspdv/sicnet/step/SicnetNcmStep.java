package br.com.lcsistemas.syspdv.sicnet.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * SICNET (SQL Server dbo.tabest1.codipi) → lc_sistemas.ncm
 *
 * <p>SCRIPT.txt (linhas 73-89): CORREÇÃO — remove '.', trim, se length=7 prefixa
 * '0' (pad 7→8); só entra length=8 e codipi &gt; 0. NCM é texto na origem; lemos
 * como texto e filtramos no Java. Monta ctx.mapaNcm: codigo(8 díg) → ncm.id.
 * O produto resolve id_ncm via {@code ncm.codigo = codipi(corrigido)}.
 */
public class SicnetNcmStep extends StepBase {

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
                "SELECT DISTINCT CAST(codipi AS VARCHAR(20)) AS codipi FROM dbo.tabest1 WHERE codipi IS NOT NULL");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.ncm(codigo, ex, descricao, aliquota_nacional, " +
                "aliquota_internacional, aliquota_estadual, aliquota_municipal, " +
                "vigenciainicio, vigenciafim, chave, versao, ativo) " +
                "VALUES (?, '', '', 0, 0, 0, 0, NULL, NULL, '', '', 1)");
            Set<String> vistos = new HashSet<>();
            while (rs.next()) {
                String ncm = corrigir(rs.getString(1));
                if (ncm.length() != 8 || "00000000".equals(ncm)) continue;
                if (!vistos.add(ncm)) continue;
                pst.setString(1, ncm);
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo tabest1.codipi: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        Map<String, Integer> mapa = new HashMap<>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, codigo FROM lc_sistemas.ncm");
            while (rm.next()) { String c = rm.getString(2); if (c != null) mapa.put(c.trim(), rm.getInt(1)); }
        } catch (SQLException e) { LOG.warning("[SicnetNcmStep] mapa: " + e.getMessage()); }
        finally { close(rm); close(sm); }

        ctx.setMapaNcm(mapa);
        contarInseridos(ctx, ins);
    }

    /** Espelha a correção do SCRIPT: replace('.',''), trim, pad 7→8 com '0'. */
    static String corrigir(String raw) {
        if (raw == null) return "";
        String c = raw.replace(".", "").trim();
        c = c.replaceAll("[^0-9]", "");
        if (c.length() == 7) c = "0" + c;
        return c;
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.ncm WHERE id > 1", "rollback SicnetNcmStep");
    }
}

package br.com.lcsistemas.syspdv.moderniza.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * MODERNIZA (SQL Server dbo.produto.id_ncm) → lc_sistemas.ncm
 *
 * <p>SCRIPT MODERNIZA (linhas 149-165 do .txt): CORRECAO primeiro
 * ({@code replace(id_ncm, '.', '')}), depois filtro {@code length(id_ncm)=8 and id_ncm>0}
 * (comprimento EXATO 8, diferente de outros sistemas que aceitam &gt;=8). Insere
 * {@code (codigo, '', '', 0,0,0,0, null, null, '', '', 1)}. Monta ctx["mapaNcmModerniza"]:
 * id_ncm (normalizado) → ncm.id.
 */
public class ModernizaNcmStep extends StepBase {

    @Override public String getNome() { return "NcmStep"; }

    /** CORRECAO do SCRIPT: remove pontos. Não mexe em outros caracteres. */
    static String norm(String raw) {
        if (raw == null) return "";
        return raw.trim().replace(".", "");
    }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.ncm WHERE id > 1");

        int ins = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery("SELECT DISTINCT CAST(id_ncm AS VARCHAR(20)) AS c FROM dbo.produto WHERE id_ncm IS NOT NULL");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.ncm(codigo, ex, descricao, aliquota_nacional, " +
                "aliquota_internacional, aliquota_estadual, aliquota_municipal, " +
                "vigenciainicio, vigenciafim, chave, versao, ativo) " +
                "VALUES (?, '', '', 0, 0, 0, 0, NULL, NULL, '', '', 1)");
            Set<String> vistos = new HashSet<>();
            while (rs.next()) {
                String ncm = norm(rs.getString(1));
                if (ncm.length() != 8) continue;
                long v;
                try { v = Long.parseLong(ncm); } catch (NumberFormatException e) { continue; }
                if (v <= 0) continue;
                if (!vistos.add(ncm)) continue;
                pst.setString(1, fit(ncm, 10));
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo dbo.produto.id_ncm: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        Map<String, Integer> mapa = new HashMap<>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, codigo FROM lc_sistemas.ncm");
            while (rm.next()) { String c = rm.getString(2); if (c != null) mapa.put(c.trim(), rm.getInt(1)); }
        } catch (SQLException e) { LOG.warning("[ModernizaNcmStep] mapa: " + e.getMessage()); }
        finally { close(rm); close(sm); }

        ctx.put("mapaNcmModerniza", mapa);
        contarInseridos(ctx, ins);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.ncm WHERE id > 1", "rollback ModernizaNcmStep");
    }
}

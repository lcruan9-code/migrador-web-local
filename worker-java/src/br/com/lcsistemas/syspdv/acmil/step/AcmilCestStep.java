package br.com.lcsistemas.syspdv.acmil.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * ACMIL (Firebird TB_PRODUTO.CEST, enriquecido por TB_CEST) → lc_sistemas.cest
 *
 * <p>ORIGEM: {@code TB_PRODUTO.CEST} varchar(7) = CEST DIRETO (ex.: {@code 1708900}); pode vir
 * null/vazio. Popula {@code cest} a partir dos CEST distintos válidos (7 díg.) dos produtos e
 * enriquece {@code ncm}/{@code descricao} pelo catálogo {@code TB_CEST} (CEST char7, NCM char8,
 * DESCRICAO char1024) quando houver casamento.
 *
 * <p>DESTINO: colunas conferidas em banco_novo.sql — {@code cest(cest, ncm, descricao)}.
 * É {@code cest} (não {@code cod_cest}).
 *
 * <p>Monta ctx["mapaCestAcmil"]: cest(7 díg) → cest.id (destino). O produto resolve via o
 * próprio campo CEST.
 */
public class AcmilCestStep extends StepBase {

    @Override public String getNome() { return "CestStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cest WHERE id > 1");

        // Catálogo TB_CEST: cest(7 díg) → [ncm(8 díg), descricao] (best-effort).
        Map<String, String[]> catByCest = new HashMap<>();
        Statement sc = null; ResultSet rc = null;
        try {
            sc = fb.createStatement();
            rc = sc.executeQuery("SELECT CEST, NCM, DESCRICAO FROM TB_CEST WHERE CEST IS NOT NULL");
            while (rc.next()) {
                String cest = dig(rc.getString(1));
                if (cest.length() != 7) continue;
                String ncm = dig(rc.getString(2));
                if (ncm.length() != 8) ncm = "00000000";
                String desc = rc.getString(3);
                catByCest.putIfAbsent(cest, new String[]{ ncm, desc != null ? desc.trim() : "" });
            }
        } catch (SQLException e) { LOG.warning("[AcmilCestStep] TB_CEST: " + e.getMessage()); }
        finally { close(rc); close(sc); }

        int ins = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT DISTINCT CEST FROM TB_PRODUTO WHERE CEST IS NOT NULL AND COALESCE(EXCLUIDO,'') <> '*'");
            pst = my.prepareStatement("INSERT INTO lc_sistemas.cest(cest, ncm, descricao) VALUES (?, ?, ?)");
            Set<String> vistos = new HashSet<>();
            while (rs.next()) {
                String cest = dig(rs.getString(1));
                if (cest.length() != 7 || "0000000".equals(cest)) continue;
                if (!vistos.add(cest)) continue;
                String[] cat = catByCest.get(cest);
                pst.setString(1, cest);
                pst.setString(2, cat != null ? cat[0] : "00000000");
                pst.setString(3, cat != null ? cat[1] : "");
                try {
                    pst.executeUpdate(); ins++;
                } catch (SQLException e) {
                    String m = e.getMessage() != null ? e.getMessage().toLowerCase() : "";
                    boolean dup = m.contains("duplicat") || m.contains("unique")
                        || m.contains("primary key") || m.contains("violation of primary");
                    if (!dup) { // erro inesperado: não some com a FK do produto silenciosamente
                        LOG.warning("[AcmilCestStep] cest=" + cest + ": " + e.getMessage());
                        guardarAmostraErro(ctx, "cest " + cest + " -> " + e.getMessage());
                        contarErros(ctx, 1);
                    }
                    /* duplicado: ignora silenciosamente (comportamento atual) */
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo TB_PRODUTO.CEST: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        Map<String, Integer> mapa = new HashMap<>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, cest FROM lc_sistemas.cest");
            while (rm.next()) { String c = rm.getString(2); if (c != null) mapa.put(c.trim(), rm.getInt(1)); }
        } catch (SQLException e) { LOG.warning("[AcmilCestStep] mapa: " + e.getMessage()); }
        finally { close(rm); close(sm); }

        ctx.put("mapaCestAcmil", mapa);
        contarInseridos(ctx, ins);
    }

    private static String dig(String raw) {
        return raw == null ? "" : raw.trim().replaceAll("[^0-9]", "");
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cest WHERE id > 1", "rollback AcmilCestStep");
    }
}

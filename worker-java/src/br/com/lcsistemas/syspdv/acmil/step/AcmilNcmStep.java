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
 * ACMIL (Firebird TB_PRODUTO.NBM, enriquecido por TB_NCM) → lc_sistemas.ncm
 *
 * <p>ORIGEM: {@code TB_PRODUTO.NBM} char(12) = NCM COM pontos (ex.: {@code 0811.90.00}).
 * Regra do mapeamento: remove tudo que não é dígito; só entra se sobrarem exatamente 8 dígitos
 * (senão o produto fica SEM NCM). Popula {@code ncm} a partir dos NBM distintos válidos e
 * enriquece {@code descricao} pelo catálogo {@code TB_NCM} (NCM char12 + DESCRICAO char100)
 * quando houver casamento pelo código limpo (8 díg.).
 *
 * <p>DESTINO: colunas conferidas em banco_novo.sql — {@code ncm(codigo, ex, descricao,
 * aliquota_nacional, aliquota_internacional, aliquota_estadual, aliquota_municipal,
 * vigenciainicio, vigenciafim, chave, versao, ativo)}. NÃO existe {@code datahora_alteracao}.
 *
 * <p>Monta ctx["mapaNcmAcmil"]: codigo(8 díg) → ncm.id (destino).
 */
public class AcmilNcmStep extends StepBase {

    @Override public String getNome() { return "NcmStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.ncm WHERE id > 1");

        // Catálogo TB_NCM: codigo limpo (8 díg) → descrição (best-effort).
        Map<String, String> descByCod = new HashMap<>();
        Statement sc = null; ResultSet rc = null;
        try {
            sc = fb.createStatement();
            rc = sc.executeQuery("SELECT NCM, DESCRICAO FROM TB_NCM WHERE NCM IS NOT NULL");
            while (rc.next()) {
                String cod = limpar(rc.getString(1));
                if (cod.length() != 8) continue;
                String desc = rc.getString(2);
                if (desc != null && !desc.trim().isEmpty()) descByCod.putIfAbsent(cod, desc.trim());
            }
        } catch (SQLException e) { LOG.warning("[AcmilNcmStep] TB_NCM: " + e.getMessage()); }
        finally { close(rc); close(sc); }

        int ins = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT DISTINCT NBM FROM TB_PRODUTO WHERE NBM IS NOT NULL AND COALESCE(EXCLUIDO,'') <> '*'");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.ncm(codigo, ex, descricao, aliquota_nacional, " +
                "aliquota_internacional, aliquota_estadual, aliquota_municipal, " +
                "vigenciainicio, vigenciafim, chave, versao, ativo) " +
                "VALUES (?, '', ?, 0, 0, 0, 0, NULL, NULL, '', '', 1)");
            Set<String> vistos = new HashSet<>();
            while (rs.next()) {
                String ncm = limpar(rs.getString(1));
                if (ncm.length() != 8 || "00000000".equals(ncm)) continue;
                if (!vistos.add(ncm)) continue;
                pst.setString(1, ncm);
                String desc = descByCod.get(ncm);
                pst.setString(2, desc != null ? desc : "");
                try {
                    pst.executeUpdate(); ins++;
                } catch (SQLException e) {
                    String m = e.getMessage() != null ? e.getMessage().toLowerCase() : "";
                    boolean dup = m.contains("duplicat") || m.contains("unique")
                        || m.contains("primary key") || m.contains("violation of primary");
                    if (!dup) { // erro inesperado: não some com a FK do produto silenciosamente
                        LOG.warning("[AcmilNcmStep] ncm=" + ncm + ": " + e.getMessage());
                        guardarAmostraErro(ctx, "ncm " + ncm + " -> " + e.getMessage());
                        contarErros(ctx, 1);
                    }
                    /* duplicado: ignora silenciosamente (comportamento atual) */
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo TB_PRODUTO.NBM: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        Map<String, Integer> mapa = new HashMap<>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, codigo FROM lc_sistemas.ncm");
            while (rm.next()) { String c = rm.getString(2); if (c != null) mapa.put(c.trim(), rm.getInt(1)); }
        } catch (SQLException e) { LOG.warning("[AcmilNcmStep] mapa: " + e.getMessage()); }
        finally { close(rm); close(sm); }

        ctx.put("mapaNcmAcmil", mapa);
        contarInseridos(ctx, ins);
    }

    /** Remove tudo que não é dígito (o NBM vem com pontos). pad 7→8 defensivo. */
    static String limpar(String raw) {
        if (raw == null) return "";
        String c = raw.trim().replaceAll("[^0-9]", "");
        if (c.length() == 7) c = "0" + c;
        return c;
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.ncm WHERE id > 1", "rollback AcmilNcmStep");
    }
}

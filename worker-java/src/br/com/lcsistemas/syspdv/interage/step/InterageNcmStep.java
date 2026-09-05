package br.com.lcsistemas.syspdv.interage.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * INTERAGE (Firebird TABPRO.clasfiscal) → lc_sistemas.ncm
 *
 * <p>"2 - SCRIPT MAIS COMPLETO.txt" (linhas 89-103): CORREÇÃO — trim + remove '.', ',',
 * 'null', 'N', '-', ' ', ';' (aqui generalizado para qualquer caractere não-numérico,
 * mesmo padrão do PROSYSTEM/GALAGO); preenche com '0' à esquerda se sobrar 7 dígitos; só
 * ncm com 8 dígitos e diferente de '00000000' (a linha id=1 já é o registro-padrão fixo do
 * schema). Monta {@code ctx.mapaNcm}: codigo(8 díg) → ncm.id.
 */
public class InterageNcmStep extends StepBase {

    @Override public String getNome() { return "NcmStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.ncm WHERE id > 1");
        execIgnore(my, "ALTER TABLE lc_sistemas.ncm AUTO_INCREMENT = 2", "reset AI ncm");

        int ins = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT DISTINCT CLASFISCAL FROM TABPRO WHERE CLASFISCAL IS NOT NULL");
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.ncm(codigo, ex, descricao, aliquota_nacional, " +
                "aliquota_internacional, aliquota_estadual, aliquota_municipal, " +
                "vigenciainicio, vigenciafim, chave, versao, ativo) " +
                "VALUES (?, '', '', 0.000, 0.000, 0.000, 0.000, NULL, NULL, '', '', 1)");

            Set<String> vistos = new HashSet<>();
            while (rs.next()) {
                String ncm = limpar(rs.getString(1));
                if (ncm.length() == 7) ncm = "0" + ncm;
                if (ncm.length() != 8 || "00000000".equals(ncm)) continue;
                if (!vistos.add(ncm)) continue;
                pst.setString(1, ncm);
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo TABPRO.clasfiscal: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        Map<String, Integer> mapa = new HashMap<>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, codigo FROM lc_sistemas.ncm");
            while (rm.next()) { String c = rm.getString(2); if (c != null) mapa.put(c.trim(), rm.getInt(1)); }
        } catch (SQLException e) { LOG.warning("[InterageNcmStep] mapa: " + e.getMessage()); }
        finally { close(rm); close(sm); }

        ctx.setMapaNcm(mapa);
        contarInseridos(ctx, ins);
    }

    /** trim + remove tudo que não for dígito ('.', ',', 'null', 'N', '-', ' ', ';' do .txt). */
    static String limpar(String raw) {
        if (raw == null) return "";
        return raw.trim().replaceAll("[^0-9]", "");
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.ncm WHERE id > 1", "rollback InterageNcmStep");
    }
}

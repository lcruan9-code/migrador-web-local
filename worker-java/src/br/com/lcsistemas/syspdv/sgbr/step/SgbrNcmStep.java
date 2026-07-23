package br.com.lcsistemas.syspdv.sgbr.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * SGBR (Firebird TESTOQUE.ncm) → lc_sistemas.ncm
 * Salva mapaNcm: ncm_8dig → id
 */
public class SgbrNcmStep extends StepBase {

    @Override public String getNome() { return "NcmStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.ncm WHERE id > 1");
        execIgnore(my, "ALTER TABLE lc_sistemas.ncm AUTO_INCREMENT = 1", "reset AI ncm");

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        int ins = 0;
        Statement stFb = null; ResultSet rs = null;
        PreparedStatement pst = null;

        try {
            stFb = fb.createStatement();
            rs = stFb.executeQuery(
                "SELECT DISTINCT ncm FROM TESTOQUE " +
                "WHERE ncm IS NOT NULL AND CHAR_LENGTH(TRIM(ncm)) = 8");

            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.ncm(" +
                "codigo, ex, descricao, aliquota_nacional, aliquota_internacional, " +
                "aliquota_estadual, aliquota_municipal, vigenciainicio, vigenciafim, " +
                "chave, versao, ativo) VALUES (?,?,?,?,?,?,?,?,?,?,?,?)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String ncm = rs.getString(1);
                if (ncm == null) continue;
                ncm = ncm.trim();
                if (ncm.length() != 8) continue;
                // Filtra zeros ou vazios
                boolean apenasZero = true;
                for (char c : ncm.toCharArray()) { if (c != '0') { apenasZero = false; break; } }
                if (apenasZero) continue;

                try {
                    pst.setString(1, ncm);
                    pst.setString(2, "");
                    pst.setString(3, "");
                    pst.setDouble(4, 0.0);
                    pst.setDouble(5, 0.0);
                    pst.setDouble(6, 0.0);
                    pst.setDouble(7, 0.0);
                    pst.setNull(8, Types.DATE);
                    pst.setNull(9, Types.DATE);
                    pst.setString(10, "");
                    pst.setString(11, "");
                    pst.setInt(12, 1);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(ncm, gk.getInt(1));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.fine("[SgbrNcmStep] " + ncm + ": " + e.getMessage());
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo TESTOQUE.ncm: " + e.getMessage(), e);
        } finally { close(rs); close(stFb); close(pst); }

        ctx.setMapaNcm(mapa);
        contarInseridos(ctx, ins);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.ncm WHERE id > 1", "rollback SgbrNcmStep");
    }
}

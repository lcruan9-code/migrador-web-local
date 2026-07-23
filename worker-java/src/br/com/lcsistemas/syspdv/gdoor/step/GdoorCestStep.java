package br.com.lcsistemas.syspdv.gdoor.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * GDoor (Firebird tabela CEST) → lc_sistemas.cest
 * Se a tabela CEST não existir no banco, retorna 0 inserts (não falha).
 */
public class GdoorCestStep extends StepBase {

    @Override public String getNome() { return "CestStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cest WHERE id > 1");

        int ins = 0;
        PreparedStatement pst = null; Statement stFb = null; ResultSet rs = null;
        try {
            stFb = fb.createStatement();
            // Tenta tabela CEST — pode não existir em todos os bancos GDoor
            try {
                rs = stFb.executeQuery(
                    "SELECT DISTINCT CODIGO FROM CEST " +
                    "WHERE CHAR_LENGTH(TRIM(CODIGO)) = 7");
            } catch (SQLException missing) {
                LOG.warning("[GdoorCestStep] Tabela CEST não encontrada — ignorando: " + missing.getMessage());
                contarInseridos(ctx, 0);
                return;
            }
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.cest(cest, ncm, descricao) VALUES (?, '00000000', '')");
            while (rs.next()) {
                String cest = rs.getString(1);
                if (cest == null || cest.trim().isEmpty()) continue;
                pst.setString(1, cest.trim());
                try { pst.executeUpdate(); ins++; }
                catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo CEST: " + e.getMessage(), e);
        } finally { close(rs); close(stFb); close(pst); }

        // Mapa codigo_cest → id
        Map<String, Integer> mapa = new HashMap<>();
        Statement stMy = null; ResultSet rsMy = null;
        try {
            stMy = my.createStatement();
            rsMy = stMy.executeQuery("SELECT id, cest FROM lc_sistemas.cest");
            while (rsMy.next()) mapa.put(rsMy.getString(2), rsMy.getInt(1));
        } catch (SQLException e) {
            LOG.warning("[GdoorCestStep] mapa: " + e.getMessage());
        } finally { close(rsMy); close(stMy); }

        ctx.setMapaCest(mapa);
        contarInseridos(ctx, ins);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cest WHERE id > 1", "rollback GdoorCestStep");
    }
}

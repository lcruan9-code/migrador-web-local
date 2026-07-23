package br.com.lcsistemas.host_hotline.step;

import br.com.lcsistemas.host_hotline.core.MigracaoContext;
import br.com.lcsistemas.host_hotline.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * HOST-HOTLINE (MySQL host.produtos) -> lc_sistemas.ncm
 *
 * Le NCMs unicos de produtos.ncm. Corrige virgulas/pontos. Filtra length=8 e > 0.
 * Salva mapaNcm: ncm_code -> id em ctx para uso no ProdutoStep.
 */
public class NcmStep extends StepBase {

    @Override
    public String getNome() { return "NcmStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();  // MySQL host
        Connection my = ctx.getDestinoConn(); // H2

        exec(my, "DELETE FROM lc_sistemas.ncm WHERE id > 1");

        int ins = 0;
        PreparedStatement pst = null;
        Statement stFb = null;
        ResultSet rs = null;
        try {
            stFb = fb.createStatement();
            rs   = stFb.executeQuery(
                "SELECT DISTINCT REPLACE(REPLACE(TRIM(ncm),',',''),'.','') AS ncm_clean " +
                "FROM PRODUTOS " +
                "WHERE CHAR_LENGTH(REPLACE(REPLACE(TRIM(ncm),',',''),'.','')) = 8 " +
                "AND TRIM(ncm) IS NOT NULL AND TRIM(ncm) <> ''");

            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.ncm(codigo, ex, descricao, aliquota_nacional, " +
                "aliquota_internacional, aliquota_estadual, aliquota_municipal, " +
                "vigenciainicio, vigenciafim, chave, versao, ativo) " +
                "VALUES (?,'','',0,0,0,0,NULL,NULL,'','',1)");

            while (rs.next()) {
                String ncm = rs.getString("ncm_clean");
                if (ncm == null || ncm.trim().isEmpty()) continue;
                pst.setString(1, ncm.trim());
                try { pst.executeUpdate(); ins++; }
                catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo NCM do host: " + e.getMessage(), e);
        } finally { close(rs); close(stFb); close(pst); }

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        Statement stMy = null; ResultSet rsMy = null;
        try {
            stMy = my.createStatement();
            rsMy = stMy.executeQuery("SELECT id, codigo FROM lc_sistemas.ncm");
            while (rsMy.next()) mapa.put(rsMy.getString(2), rsMy.getInt(1));
        } catch (SQLException e) {
            LOG.warning("[NcmStep] Erro lendo mapa NCM: " + e.getMessage());
        } finally { close(rsMy); close(stMy); }

        ctx.setMapaNcm(mapa);
        contarInseridos(ctx, ins);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.ncm WHERE id > 1", "rollback NcmStep");
    }
}

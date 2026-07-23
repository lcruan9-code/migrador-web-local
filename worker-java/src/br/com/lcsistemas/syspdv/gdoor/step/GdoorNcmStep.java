package br.com.lcsistemas.syspdv.gdoor.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * GDoor (Firebird ESTOQUE.COD_NCM) → lc_sistemas.ncm
 */
public class GdoorNcmStep extends StepBase {

    @Override public String getNome() { return "NcmStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.ncm WHERE id > 1");

        int ins = 0;
        PreparedStatement pst = null; Statement stFb = null; ResultSet rs = null;
        try {
            stFb = fb.createStatement();
            // COD_NCM pode ser texto OU numérico conforme a base do cliente.
            // NÃO comparar com 0 no SQL: se a coluna for texto, o Firebird tenta converter
            // toda string para número e estoura em linhas vazias ("conversion error from string \"\"").
            // Lemos como VARCHAR (string→string ou número→string, ambos seguros) e filtramos no Java.
            rs = stFb.executeQuery(
                "SELECT DISTINCT CAST(COD_NCM AS VARCHAR(20)) AS ncm_str " +
                "FROM ESTOQUE " +
                "WHERE COD_NCM IS NOT NULL");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.ncm(codigo, ex, descricao, aliquota_nacional, " +
                "aliquota_internacional, aliquota_estadual, aliquota_municipal, " +
                "vigenciainicio, vigenciafim, chave, versao, ativo) " +
                "VALUES (?, '', '', 0, 0, 0, 0, NULL, NULL, '', '', 1)");
            while (rs.next()) {
                String raw = rs.getString(1);
                if (raw == null) continue;
                // Normaliza para 8 dígitos sem pontuação
                String ncm = raw.trim().replaceAll("[^0-9]", "");
                if (ncm.isEmpty()) continue;            // vazio / sem dígitos → ignora (não vira "00000000")
                // Pad com zeros à esquerda se necessário
                while (ncm.length() < 8) ncm = "0" + ncm;
                if (ncm.length() != 8) continue;
                if ("00000000".equals(ncm)) continue;   // NCM zerado não é válido
                pst.setString(1, ncm);
                try { pst.executeUpdate(); ins++; }
                catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo ESTOQUE.COD_NCM: " + e.getMessage(), e);
        } finally { close(rs); close(stFb); close(pst); }

        Map<String, Integer> mapa = new HashMap<>();
        Statement stMy = null; ResultSet rsMy = null;
        try {
            stMy = my.createStatement();
            rsMy = stMy.executeQuery("SELECT id, codigo FROM lc_sistemas.ncm");
            while (rsMy.next()) mapa.put(rsMy.getString(2), rsMy.getInt(1));
        } catch (SQLException e) {
            LOG.warning("[GdoorNcmStep] mapa: " + e.getMessage());
        } finally { close(rsMy); close(stMy); }

        ctx.setMapaNcm(mapa);
        contarInseridos(ctx, ins);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.ncm WHERE id > 1", "rollback GdoorNcmStep");
    }
}

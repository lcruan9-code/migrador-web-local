package br.com.lcsistemas.syspdv.clipppro.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * CLIP PRO / CLIPP STORE (Firebird) → lc_sistemas.lote + lotedet
 *
 * <p>Cadeia origem: TB_LOTE → TB_EST_IDENTIFICADOR → TB_ESTOQUE.ID_ESTOQUE,
 * que casa com produto.codigo (gravado pelo ClipProProdutoStep) → produto.id.
 * Gera lotedet (1 registro por lote) e marca produto.pode_lote='S'.
 * Executa após ClipProProdutoStep.
 */
public class ClipProLoteStep extends StepBase {

    @Override public String getNome() { return "LoteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        // produto.codigo (= ID_ESTOQUE origem) → produto.id destino
        Map<Integer, Integer> codigoToProdId = new HashMap<>();
        Statement stp = null; ResultSet rsp = null;
        try {
            stp = my.createStatement();
            rsp = stp.executeQuery("SELECT id, codigo FROM lc_sistemas.produto");
            while (rsp.next()) {
                String cod = rsp.getString(2);
                if (cod == null) continue;
                try { codigoToProdId.put(Integer.parseInt(cod.trim()), rsp.getInt(1)); }
                catch (NumberFormatException ignored) {}
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo produto p/ mapa de lote: " + e.getMessage(), e);
        } finally { close(rsp); close(stp); }

        if (codigoToProdId.isEmpty()) {
            LOG.warning("[ClipProLoteStep] nenhum produto no destino — lote vazio.");
            contarInseridos(ctx, 0); return;
        }

        execIgnore(my, "DELETE FROM lc_sistemas.lotedet", "limpa lotedet");
        exec(my, "DELETE FROM lc_sistemas.lote");

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT l.ID_LOTE, l.NUM_LOTE, l.DT_VALIDAD, l.DT_FABRICACAO, l.QTD_ATUAL, e.ID_ESTOQUE " +
                "FROM TB_LOTE l " +
                "JOIN TB_EST_IDENTIFICADOR i ON i.ID_IDENTIFICADOR = l.ID_IDENTIFICADOR " +
                "JOIN TB_ESTOQUE e ON e.ID_ESTOQUE = i.ID_ESTOQUE");

            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.lote(" +
                "id_empresa, id_produto, id_localestoque, nome, data_validade, data_fabricacao, saldo, tipo) " +
                "VALUES (1, ?, 1, ?, ?, ?, ?, 'OK')");

            while (rs.next()) {
                int idEstoque = rs.getInt("ID_ESTOQUE");
                Integer idProd = codigoToProdId.get(idEstoque);
                if (idProd == null) { ign++; continue; }

                String numLote = s(rs.getString("NUM_LOTE"));
                Date   dtVal   = safeGetDate(rs, "DT_VALIDAD");
                Date   dtFab   = safeGetDate(rs, "DT_FABRICACAO");
                double saldo   = clamp(rs.getDouble("QTD_ATUAL"));

                try {
                    pst.setInt(1, idProd);
                    pst.setString(2, fit(numLote, 40));
                    if (dtVal != null) pst.setDate(3, dtVal); else pst.setNull(3, Types.DATE);
                    if (dtFab != null) pst.setDate(4, dtFab); else pst.setNull(4, Types.DATE);
                    pst.setDouble(5, saldo);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[ClipProLoteStep] id_estoque=" + idEstoque + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "lote id_estoque=" + idEstoque + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err + ign) % 500 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo TB_LOTE: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        // lotedet: 1 registro por lote migrado (SCRIPT: tipo='LE', quantidade=0)
        int detIns = execUpdate(my,
            "INSERT INTO lc_sistemas.lotedet(id_lote, id_usuario, quantidade, data_hora, tipo, motivo) " +
            "SELECT id, 1, 0.000, NOW(), 'LE', 'MIGRACAO CLIP PRO' FROM lc_sistemas.lote");

        // marca produtos que possuem lote
        execIgnore(my,
            "UPDATE lc_sistemas.produto SET pode_lote = 'S' " +
            "WHERE id IN (SELECT id_produto FROM lc_sistemas.lote)", "produto.pode_lote");

        try { my.commit(); } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro no commit de lote/lotedet: " + e.getMessage(), e);
        }
        LOG.info("[ClipProLoteStep] lotes=" + ins + " lotedet=" + detIns + " ignorados=" + ign);

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    private static double clamp(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return 0;
        if (v > 99999999.9999 || v < -99999999.9999) return 0;
        return v;
    }
    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.lotedet", "rollback lotedet");
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.lote", "rollback lote");
    }
}

package br.com.lcsistemas.syspdv.salepro.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.Map;

/**
 * SALEPRO (Firebird) → lc_sistemas.pagar
 * CPAGAR onde DATA_PAGAMENTO is null. FKFORNECE → fornecedor.id via mapaFornecedor;
 * não mapeado é ignorado (SCRIPT: id_fornecedor is not null).
 */
public class SaleproPagarStep extends StepBase {

    @Override public String getNome() { return "PagarStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        Map<Integer, Integer> mapaForn = ctx.getMapaFornecedor();
        if (mapaForn == null) {
            LOG.warning("[SaleproPagarStep] mapaFornecedor ausente — pagar vazio.");
            contarInseridos(ctx, 0); return;
        }

        exec(my, "DELETE FROM lc_sistemas.pagar");

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT FKFORNECE, DOC, DATA, DTVENCIMENTO, VALOR FROM CPAGAR WHERE DATA_PAGAMENTO IS NULL");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.pagar(" +
                "id_usuario, id_empresa, id_pagamento, id_planocontas, id_fornecedor, id_contamovimento, " +
                "tipo, status, documento, numero_nf, lancamento, emissao, vencimento, parcela, " +
                "valor_original, valor, valor_desc, valor_pag, data_pag, juros_pag, multa_pag, multa, juros, " +
                "agencia, conta, conciliado, numero_cheque, numero_boleto, historico, valor_arec, obs) " +
                "VALUES (1, 1, 46, 108, ?, 1, 'FP', 'CA', ?, null, ?, ?, ?, '1/1', " +
                "?, ?, 0.000, 0.000, null, 0.000, 0.000, 0.000, 0.000, '', '', null, '', '', '', 0.000, ?)");

            String stamp = new Timestamp(System.currentTimeMillis()).toString();

            while (rs.next()) {
                int fkForn = rs.getInt("FKFORNECE");
                Integer idForn = mapaForn.get(fkForn);
                if (idForn == null) { ign++; continue; }

                String doc   = s(rs.getString("DOC"));
                Date   data  = safeGetDate(rs, "DATA");
                Date   dtVen = safeGetDate(rs, "DTVENCIMENTO");
                double valor = clamp(rs.getDouble("VALOR"));
                String dataStr = (data != null ? data.toString() : new Date(System.currentTimeMillis()).toString());

                try {
                    pst.setInt(1, idForn);
                    pst.setString(2, fit(doc, 20));               // documento
                    pst.setString(3, dataStr);                    // lancamento
                    pst.setString(4, dataStr + " 00:00:00");      // emissao
                    if (dtVen != null) pst.setDate(5, dtVen); else pst.setNull(5, Types.DATE);
                    pst.setDouble(6, valor);                      // valor_original
                    pst.setDouble(7, valor);                      // valor
                    pst.setString(8, "MIGRACAO SALEPRO: " + stamp);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[SaleproPagarStep] fkfornece=" + fkForn + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "pagar fkfornece=" + fkForn + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err + ign) % 500 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo CPAGAR: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins); contarIgnorados(ctx, ign); contarErros(ctx, err);
    }

    private static double clamp(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return 0;
        if (v > 99999999.9999 || v < -99999999.9999) return 0;
        return v;
    }
    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.pagar", "rollback SaleproPagarStep");
    }
}

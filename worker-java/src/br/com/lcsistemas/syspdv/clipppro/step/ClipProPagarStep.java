package br.com.lcsistemas.syspdv.clipppro.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.Map;

/**
 * CLIP PRO / CLIPP STORE (Firebird) → lc_sistemas.pagar
 *
 * <p>Origem: TB_CONTA_PAGAR (apenas títulos EM ABERTO — sem baixa em TB_CTAPAG_BAIXA).
 * ID_FORNEC (origem) → fornecedor.id via {@code ctx.getMapaFornecedor()} (ClipProFornecedorStep).
 * Fornecedor não mapeado é ignorado.
 */
public class ClipProPagarStep extends StepBase {

    @Override public String getNome() { return "PagarStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        Map<Integer, Integer> mapaForn = ctx.getMapaFornecedor();
        if (mapaForn == null) {
            LOG.warning("[ClipProPagarStep] mapaFornecedor ausente — pagar vazio.");
            contarInseridos(ctx, 0); return;
        }

        exec(my, "DELETE FROM lc_sistemas.pagar");

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT p.ID_CTAPAG, p.ID_FORNEC, p.DOCUMENTO, p.DT_EMISSAO, p.DT_VENCTO, " +
                "p.VLR_CTAPAG, p.HISTORICO FROM TB_CONTA_PAGAR p " +
                "WHERE NOT EXISTS (SELECT 1 FROM TB_CTAPAG_BAIXA b WHERE b.ID_CTAPAG = p.ID_CTAPAG)");

            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.pagar(" +
                "id_fornecedor, id_usuario, id_empresa, id_pagamento, id_planocontas, id_contamovimento, " +
                "tipo, status, documento, numero_nf, lancamento, emissao, vencimento, competencia, parcela, " +
                "valor_original, valor, valor_desc, valor_pag, data_pag, juros_pag, multa_pag, multa, juros, " +
                "agencia, conta, conciliado, numero_cheque, numero_boleto, historico, valor_arec, obs) " +
                "VALUES (?, 1, 1, 46, 108, 1, 'FP', 'CA', ?, '', ?, ?, ?, null, '1/1', " +
                "?, ?, 0.000, 0.000, null, 0.000, 0.000, 0.000, 0.000, '', '', null, '', '', ?, 0.000, ?)");

            String stamp   = new Timestamp(System.currentTimeMillis()).toString();
            String horaNow = new Time(System.currentTimeMillis()).toString();

            while (rs.next()) {
                int idCtaPag   = rs.getInt("ID_CTAPAG");
                int idFornOrig = rs.getInt("ID_FORNEC");

                Integer idForn = mapaForn.get(idFornOrig);
                if (idForn == null) { ign++; continue; }

                String docto = s(rs.getString("DOCUMENTO"));
                Date   dtEmis = safeGetDate(rs, "DT_EMISSAO");
                Date   dtVenc = safeGetDate(rs, "DT_VENCTO");
                double valor  = clamp(rs.getDouble("VLR_CTAPAG"));
                String hist   = s(rs.getString("HISTORICO"));

                String emisDate = (dtEmis != null ? dtEmis.toString()
                                                   : new Date(System.currentTimeMillis()).toString());

                try {
                    pst.setInt(1, idForn);
                    pst.setString(2, fit(docto, 20));            // documento
                    pst.setString(3, emisDate);                  // lancamento
                    pst.setString(4, emisDate + " " + horaNow);  // emissao
                    if (dtVenc != null) pst.setDate(5, dtVenc); else pst.setNull(5, Types.DATE);
                    pst.setDouble(6, valor);                     // valor_original
                    pst.setDouble(7, valor);                     // valor
                    pst.setString(8, fit(hist, 255));
                    pst.setString(9, "MIGRACAO CLIP PRO: " + stamp);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[ClipProPagarStep] id_ctapag=" + idCtaPag + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "pagar id_ctapag=" + idCtaPag + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err + ign) % 500 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo TB_CONTA_PAGAR: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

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
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.pagar", "rollback ClipProPagarStep");
    }
}

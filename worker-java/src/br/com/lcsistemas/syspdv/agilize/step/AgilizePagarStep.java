package br.com.lcsistemas.syspdv.agilize.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.Map;

/**
 * AGILIZE SISTEMAS (Firebird 4.0) → lc_sistemas.pagar
 * CPAGAR onde DATA_PAGAMENTO is null e SITUACAO in ('A','P'). FKFORNECE → fornecedor.id.
 * Não mapeado cai no fornecedor padrão (id=1), conforme SCRIPT.
 */
public class AgilizePagarStep extends StepBase {

    @Override public String getNome() { return "PagarStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        Map<Integer, Integer> mapaForn = ctx.getMapaFornecedor();
        if (mapaForn == null) {
            LOG.warning("[AgilizePagarStep] mapaFornecedor ausente — pagar vazio.");
            contarInseridos(ctx, 0); return;
        }

        exec(my, "DELETE FROM lc_sistemas.pagar");

        int ins = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT c.FKFORNECE, c.DOC, c.DATA, c.DTVENCIMENTO, c.VL_RESTANTE, c.HISTORICO, " +
                "p.FANTASIA, p.RAZAO FROM CPAGAR c " +
                "LEFT JOIN PESSOA p ON p.CODIGO = c.FKFORNECE " +
                "WHERE c.DATA_PAGAMENTO IS NULL AND c.SITUACAO IN ('A','P')");
            pst = prepararInsert(my, 
                "INSERT INTO lc_sistemas.pagar(" +
                "id_fornecedor, id_usuario, id_empresa, id_pagamento, id_planocontas, id_contamovimento, " +
                "tipo, status, documento, numero_nf, lancamento, emissao, vencimento, competencia, parcela, " +
                "valor_original, valor, historico, obs) " +
                "VALUES (?, 1, 1, 46, 108, 1, 'FP', 'CA', '00', ?, ?, ?, ?, null, '1/1', ?, ?, ?, ?)");

            String stamp   = new Timestamp(System.currentTimeMillis()).toString();
            String horaNow = new Time(System.currentTimeMillis()).toString();

            while (rs.next()) {
                int fkForn = rs.getInt("FKFORNECE");
                Integer idForn = mapaForn.get(fkForn);
                int idFornFinal = (idForn != null) ? idForn : 1;   // SCRIPT: não mapeado → 1

                String doc   = s(rs.getString("DOC"));
                Date   data  = safeGetDate(rs, "DATA");
                Date   dtVen = safeGetDate(rs, "DTVENCIMENTO");
                double valor = clamp(rs.getDouble("VL_RESTANTE"));
                String hist  = s(rs.getString("HISTORICO"));
                String fanta = s(rs.getString("FANTASIA"));
                String razao = s(rs.getString("RAZAO"));
                String fornNome = !fanta.isEmpty() ? fanta : razao;

                String dataStr = (data != null ? data.toString() : new Date(System.currentTimeMillis()).toString());
                String obs = "MIGRACAO PRODO: " + stamp + "\nFORNECEDOR: " + fornNome;

                try {
                    pst.setInt(1, idFornFinal);
                    pst.setString(2, fit(doc, 20));             // numero_nf
                    pst.setString(3, dataStr);                  // lancamento
                    pst.setString(4, dataStr + " " + horaNow);  // emissao
                    if (dtVen != null) pst.setDate(5, dtVen); else pst.setNull(5, Types.DATE);
                    pst.setDouble(6, valor);                    // valor_original
                    pst.setDouble(7, valor);                    // valor
                    pst.setString(8, fit(hist, 255));           // historico
                    pst.setString(9, fit(obs, 255));            // obs
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[AgilizePagarStep] fkfornece=" + fkForn + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "pagar fkfornece=" + fkForn + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo CPAGAR: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins); contarErros(ctx, err);
    }

    private static double clamp(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return 0;
        if (v > 99999999.9999 || v < -99999999.9999) return 0;
        return v;
    }
    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.pagar", "rollback AgilizePagarStep");
    }
}

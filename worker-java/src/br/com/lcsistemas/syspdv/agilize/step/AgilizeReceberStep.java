package br.com.lcsistemas.syspdv.agilize.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.Map;

/**
 * AGILIZE SISTEMAS (Firebird 4.0) → lc_sistemas.receber
 * CRECEBER onde SITUACAO in ('A','P'). FKCLIENTE → cliente.id via mapaCliente.
 * Não mapeado é ignorado (SCRIPT: id_cliente is not null).
 */
public class AgilizeReceberStep extends StepBase {

    @Override public String getNome() { return "ReceberStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        Map<Integer, Integer> mapaCli = ctx.getMapaCliente();
        if (mapaCli == null) {
            LOG.warning("[AgilizeReceberStep] mapaCliente ausente — receber vazio.");
            contarInseridos(ctx, 0); return;
        }

        exec(my, "DELETE FROM lc_sistemas.receber");

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT FKCLIENTE, DOC, DATA, DTVENCIMENTO, VL_RESTANTE, HISTORICO " +
                "FROM CRECEBER WHERE SITUACAO IN ('A','P')");
            pst = prepararInsert(my, 
                "INSERT INTO lc_sistemas.receber(" +
                "id_cliente, id_empresa, id_usuario, id_cobrador, id_vendedor, id_operador, " +
                "id_pagamento, id_planocontas, id_contamovimento, id_convenio, " +
                "tipo, status, documento, n_documento, lancamento, emissao, vencimento, parcela, " +
                "valor_original, valor_rec, data_rec, juros_rec, multa_rec, retencao_rec, " +
                "valor_arec, valor_desconto, historico, obs) " +
                "VALUES (?, 1, 1, 1, 1, 1, 6, 29, 1, 1, 'FD', 'CA', '00', ?, ?, ?, ?, '1/1', ?, " +
                "0.000, NULL, 0.000, 0.000, 0.000, 0.000, 0.000, ?, ?)");

            String stamp   = new Timestamp(System.currentTimeMillis()).toString();
            String horaNow = new Time(System.currentTimeMillis()).toString();

            while (rs.next()) {
                int fkCli = rs.getInt("FKCLIENTE");
                Integer idCli = mapaCli.get(fkCli);
                if (idCli == null) { ign++; continue; }

                String doc   = s(rs.getString("DOC"));
                Date   data  = safeGetDate(rs, "DATA");
                Date   dtVen = safeGetDate(rs, "DTVENCIMENTO");
                double valor = clamp(rs.getDouble("VL_RESTANTE"));
                String hist  = s(rs.getString("HISTORICO"));

                String dataStr = (data != null ? data.toString() : new Date(System.currentTimeMillis()).toString());

                try {
                    pst.setInt(1, idCli);
                    pst.setString(2, fit(doc, 20));             // n_documento
                    pst.setString(3, dataStr);                  // lancamento
                    pst.setString(4, dataStr + " " + horaNow);  // emissao
                    if (dtVen != null) pst.setDate(5, dtVen); else pst.setNull(5, Types.DATE);
                    pst.setDouble(6, valor);
                    pst.setString(7, "MIGRACAO PRODO: " + stamp);          // historico
                    pst.setString(8, fit("HISTORICO: " + hist, 255));      // obs
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[AgilizeReceberStep] fkcliente=" + fkCli + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "receber fkcliente=" + fkCli + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err + ign) % 500 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo CRECEBER: " + e.getMessage(), e);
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
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.receber", "rollback AgilizeReceberStep");
    }
}

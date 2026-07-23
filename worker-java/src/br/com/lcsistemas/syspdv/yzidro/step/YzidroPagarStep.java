package br.com.lcsistemas.syspdv.yzidro.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.Map;

/**
 * YZIDRO (Postgres public.contas_pagar where cp_saldo>0) → lc_sistemas.pagar
 * for_codigo → fornecedor.id via mapaFornYzidro; não mapeado é ignorado.
 */
@SuppressWarnings("unchecked")
public class YzidroPagarStep extends StepBase {

    @Override public String getNome() { return "PagarStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        Map<Integer, Integer> mapaForn = (Map<Integer, Integer>) ctx.get("mapaFornYzidro");
        if (mapaForn == null) { LOG.warning("[YzidroPagarStep] mapaFornYzidro ausente — pagar vazio."); contarInseridos(ctx, 0); return; }

        exec(my, "DELETE FROM lc_sistemas.pagar");

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(
                "SELECT for_codigo, cp_data_emissao, cp_vencimento, cp_num_parcela, cp_total_parcela, cp_saldo, " +
                "cp_num_documento, cp_operacao, cp_obs FROM public.contas_pagar WHERE cp_saldo > 0.0");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.pagar(id_fornecedor, id_usuario, id_empresa, id_pagamento, id_planocontas, " +
                "id_contamovimento, tipo, status, documento, numero_nf, lancamento, emissao, vencimento, competencia, " +
                "parcela, valor_original, valor, valor_desc, valor_pag, data_pag, juros_pag, multa_pag, multa, juros, " +
                "agencia, conta, conciliado, numero_cheque, numero_boleto, historico, valor_arec, obs) " +
                "VALUES (?, 1, 1, 46, 108, 1, 'FP', 'CA', '00', '', ?, ?, ?, null, ?, ?, ?, 0.000, 0.000, null, " +
                "0.000, 0.000, 0.000, 0.000, '', '', '', '', '', ?, ?, ?)");

            String hoje = new Date(System.currentTimeMillis()).toString();
            String horaNow = new Time(System.currentTimeMillis()).toString();

            while (rs.next()) {
                int forCod = rs.getInt("for_codigo");
                Integer idForn = mapaForn.get(forCod);
                if (idForn == null) { ign++; continue; }

                Date   dEmis = safeGetDate(rs, "cp_data_emissao");
                Date   dVen  = safeGetDate(rs, "cp_vencimento");
                String numP  = s(rs.getString("cp_num_parcela"));
                String totP  = s(rs.getString("cp_total_parcela"));
                double saldo = clamp(rs.getDouble("cp_saldo"));
                String doc   = s(rs.getString("cp_num_documento"));
                String oper  = s(rs.getString("cp_operacao"));
                String cpObs = s(rs.getString("cp_obs"));
                String emisStr = (dEmis != null ? dEmis.toString() : hoje);
                String parcela = (numP.isEmpty() ? "1" : numP) + "/" + (totP.isEmpty() ? "1" : totP);
                String obs = "DOC: " + doc + "\nTIPO: " + oper + "\nOBS: " + cpObs;

                try {
                    pst.setInt(1, idForn);
                    pst.setString(2, emisStr);                 // lancamento
                    pst.setString(3, emisStr + " " + horaNow); // emissao
                    if (dVen != null) pst.setDate(4, dVen); else pst.setNull(4, Types.DATE);
                    pst.setString(5, fit(parcela, 10));
                    pst.setDouble(6, saldo);                   // valor_original
                    pst.setDouble(7, saldo);                   // valor
                    pst.setString(8, "MIGRACAO: " + hoje);     // historico
                    pst.setDouble(9, saldo);                   // valor_arec
                    pst.setString(10, fit(obs, 255));
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[YzidroPagarStep] for=" + forCod + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "pagar for=" + forCod + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err + ign) % 500 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo public.contas_pagar: " + e.getMessage(), e);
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
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.pagar", "rollback YzidroPagarStep");
    }
}

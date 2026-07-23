package br.com.lcsistemas.syspdv.yzidro.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.Map;

/**
 * YZIDRO (Postgres public.contas_receber where cr_saldo_parcela>0 e emp_codigo=1) → lc_sistemas.receber
 * cli_codigo → cliente.id via mapaClienteYzidro; não mapeado é ignorado.
 */
@SuppressWarnings("unchecked")
public class YzidroReceberStep extends StepBase {

    @Override public String getNome() { return "ReceberStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        Map<Integer, Integer> mapaCli = (Map<Integer, Integer>) ctx.get("mapaClienteYzidro");
        if (mapaCli == null) { LOG.warning("[YzidroReceberStep] mapaClienteYzidro ausente — receber vazio."); contarInseridos(ctx, 0); return; }

        exec(my, "DELETE FROM lc_sistemas.receber");

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(
                "SELECT cli_codigo, cr_codigo, cr_data_emissao, cr_vencimento, cr_saldo_parcela, " +
                "cr_complemento, ven_cod_pedido, nf_codigo FROM public.contas_receber " +
                "WHERE cr_saldo_parcela > 0.0 AND emp_codigo = 1");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.receber(id_cliente, id_empresa, id_usuario, id_cobrador, id_vendedor, id_operador, " +
                "id_pagamento, id_planocontas, id_contamovimento, id_convenio, tipo, status, documento, n_documento, " +
                "lancamento, emissao, vencimento, parcela, valor_original, valor_rec, data_rec, juros_rec, multa_rec, " +
                "retencao_rec, valor_arec, valor_desconto, agencia, conta, conciliado, numero_cheque, numero_boleto, historico, obs) " +
                "VALUES (?, 1, 1, 1, 1, 1, 6, 28, 1, 0, 'FD', 'CA', '00', ?, ?, ?, ?, '1/1', ?, 0.000, null, 0.000, 0.000, " +
                "0.000, 0.000, 0.000, '', '', '', '', '', ?, ?)");

            String hoje = new Date(System.currentTimeMillis()).toString();
            String horaNow = new Time(System.currentTimeMillis()).toString();

            while (rs.next()) {
                int cliCod = rs.getInt("cli_codigo");
                Integer idCli = mapaCli.get(cliCod);
                if (idCli == null) { ign++; continue; }

                String crCod = s(rs.getString("cr_codigo"));
                Date   dEmis = safeGetDate(rs, "cr_data_emissao");
                Date   dVen  = safeGetDate(rs, "cr_vencimento");
                double saldo = clamp(rs.getDouble("cr_saldo_parcela"));
                String compl = s(rs.getString("cr_complemento"));
                String ped   = s(rs.getString("ven_cod_pedido"));
                String nf    = s(rs.getString("nf_codigo"));
                String emisStr = (dEmis != null ? dEmis.toString() : hoje);
                String obs = "Comple: " + compl + "\nPedido: " + ped + "\nNF: " + nf;

                try {
                    pst.setInt(1, idCli);
                    pst.setString(2, fit(crCod, 20));          // n_documento
                    pst.setString(3, emisStr);                 // lancamento
                    pst.setString(4, emisStr + " " + horaNow); // emissao
                    if (dVen != null) pst.setDate(5, dVen); else pst.setNull(5, Types.DATE);
                    pst.setDouble(6, saldo);                   // valor_original
                    pst.setString(7, "Migracao: " + hoje);     // historico
                    pst.setString(8, fit(obs, 255));
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[YzidroReceberStep] cli=" + cliCod + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "receber cli=" + cliCod + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err + ign) % 500 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo public.contas_receber: " + e.getMessage(), e);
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
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.receber", "rollback YzidroReceberStep");
    }
}

package br.com.lcsistemas.syspdv.lcweb.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.Map;

/**
 * LC WEB (Postgres public.receber where status='CA') → lc_sistemas.receber
 * id_pessoa → cliente.id via mapaCliente; não mapeado é ignorado (SCRIPT: id_cliente is not null).
 */
public class LcWebReceberStep extends StepBase {

    @Override public String getNome() { return "ReceberStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        @SuppressWarnings("unchecked")
        Map<String, Integer> mapaCli = (Map<String, Integer>) ctx.get("mapaClienteLcWeb");
        if (mapaCli == null) { LOG.warning("[LcWebReceberStep] mapaCliente ausente — receber vazio."); contarInseridos(ctx, 0); return; }

        exec(my, "DELETE FROM lc_sistemas.receber");

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(
                "SELECT id_pessoa, cod_interno, data_lancamento, data_vencimento, parcela, valor_original " +
                "FROM public.receber WHERE status = 'CA'");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.receber(" +
                "id_cliente, id_empresa, id_usuario, id_cobrador, id_vendedor, id_operador, " +
                "id_pagamento, id_planocontas, id_contamovimento, id_convenio, " +
                "tipo, status, documento, n_documento, lancamento, emissao, vencimento, parcela, " +
                "valor_original, valor_rec, data_rec, juros_rec, multa_rec, retencao_rec, valor_arec, valor_desconto, " +
                "agencia, conta, conciliado, numero_cheque, numero_boleto, historico, obs) " +
                "VALUES (?, 1, 1, 1, 1, 1, 6, 29, 1, 1, 'FD', 'CA', '00', ?, ?, ?, ?, ?, " +
                "?, 0.000, null, 0.000, 0.000, 0.000, 0.000, 0.000, '', '', '', '', '', '', ?)");

            String stamp   = new Timestamp(System.currentTimeMillis()).toString();
            String horaNow = new Time(System.currentTimeMillis()).toString();

            while (rs.next()) {
                String idPessoa = rs.getString("id_pessoa");
                Integer idCli = mapaCli.get(idPessoa);
                if (idCli == null) { ign++; continue; }

                String doc   = s(rs.getString("cod_interno"));
                Date   dLanc = safeGetDate(rs, "data_lancamento");
                Date   dVen  = safeGetDate(rs, "data_vencimento");
                String parc  = s(rs.getString("parcela"));
                double valor = clamp(rs.getDouble("valor_original"));
                String lancStr = (dLanc != null ? dLanc.toString() : new Date(System.currentTimeMillis()).toString());

                try {
                    pst.setInt(1, idCli);
                    pst.setString(2, fit(doc, 20));               // n_documento
                    pst.setString(3, lancStr);                    // lancamento
                    pst.setString(4, lancStr + " " + horaNow);    // emissao
                    if (dVen != null) pst.setDate(5, dVen); else pst.setNull(5, Types.DATE);
                    pst.setString(6, parc.isEmpty() ? "1/1" : fit(parc, 10));
                    pst.setDouble(7, valor);                      // valor_original
                    pst.setString(8, "MIGRACAO LC WEB: " + stamp);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[LcWebReceberStep] id_pessoa=" + idPessoa + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "receber id_pessoa=" + idPessoa + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err + ign) % 500 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo public.receber: " + e.getMessage(), e);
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
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.receber", "rollback LcWebReceberStep");
    }
}

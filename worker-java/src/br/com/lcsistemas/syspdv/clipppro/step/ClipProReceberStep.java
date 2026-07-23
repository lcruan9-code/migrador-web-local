package br.com.lcsistemas.syspdv.clipppro.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.Map;

/**
 * CLIP PRO / CLIPP STORE (Firebird) → lc_sistemas.receber
 *
 * <p>Origem: TB_CONTA_RECEBER (apenas títulos EM ABERTO — sem baixa em TB_CTAREC_BAIXA).
 * ID_CLIENTE (origem) → cliente.id via {@code ctx.getMapaCliente()} (ClipProClienteStep).
 * ID_CLIENTE = 0 cai no cliente padrão (id=1); não mapeado é ignorado.
 */
public class ClipProReceberStep extends StepBase {

    @Override public String getNome() { return "ReceberStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        Map<Integer, Integer> mapaCli = ctx.getMapaCliente();
        if (mapaCli == null) {
            LOG.warning("[ClipProReceberStep] mapaCliente ausente — receber vazio.");
            contarInseridos(ctx, 0); return;
        }

        exec(my, "DELETE FROM lc_sistemas.receber");

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT r.ID_CTAREC, r.ID_CLIENTE, r.DOCUMENTO, r.DT_EMISSAO, r.DT_VENCTO, " +
                "r.VLR_CTAREC, r.HISTORICO FROM TB_CONTA_RECEBER r " +
                "WHERE NOT EXISTS (SELECT 1 FROM TB_CTAREC_BAIXA b WHERE b.ID_CTAREC = r.ID_CTAREC)");

            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.receber(" +
                "id_cliente, id_empresa, id_usuario, id_cobrador, id_vendedor, id_operador, " +
                "id_pagamento, id_planocontas, id_contamovimento, id_convenio, " +
                "tipo, status, documento, n_documento, lancamento, emissao, vencimento, parcela, " +
                "valor_original, valor_rec, data_rec, juros_rec, multa_rec, retencao_rec, valor_arec, valor_desconto, " +
                "agencia, conta, conciliado, numero_cheque, numero_boleto, historico, obs) " +
                "VALUES (?, 1, 1, 1, 1, 1, 6, 29, 1, 1, 'FD', 'CA', '00', ?, ?, ?, ?, '1/1', " +
                "?, 0.000, null, 0.000, 0.000, 0.000, 0.000, 0.000, '', '', '', '', '', ?, ?)");

            String stamp = new Timestamp(System.currentTimeMillis()).toString();

            while (rs.next()) {
                int idCtaRec = rs.getInt("ID_CTAREC");
                int idClienteOrig = rs.getInt("ID_CLIENTE");

                Integer idCli;
                if (idClienteOrig == 0) {
                    idCli = 1;                                  // cliente padrão (SCRIPT: cliente_id=1 where id_cliente=0)
                } else {
                    idCli = mapaCli.get(idClienteOrig);
                    if (idCli == null) { ign++; continue; }     // não mapeado → ignora
                }

                String docto = s(rs.getString("DOCUMENTO"));
                Date   dtEmis = safeGetDate(rs, "DT_EMISSAO");
                Date   dtVenc = safeGetDate(rs, "DT_VENCTO");
                double valor  = clamp(rs.getDouble("VLR_CTAREC"));
                String hist   = s(rs.getString("HISTORICO"));

                String emisDate = (dtEmis != null ? dtEmis.toString()
                                                   : new Date(System.currentTimeMillis()).toString());

                try {
                    pst.setInt(1, idCli);
                    pst.setString(2, fit(docto, 20));            // n_documento
                    pst.setString(3, emisDate);                  // lancamento
                    pst.setString(4, emisDate + " 23:59:59");    // emissao
                    if (dtVenc != null) pst.setDate(5, dtVenc); else pst.setNull(5, Types.DATE);
                    pst.setDouble(6, valor);
                    pst.setString(7, fit(hist, 255));
                    pst.setString(8, "MIGRACAO CLIP PRO: " + stamp);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[ClipProReceberStep] id_ctarec=" + idCtaRec + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "receber id_ctarec=" + idCtaRec + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err + ign) % 500 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo TB_CONTA_RECEBER: " + e.getMessage(), e);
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
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.receber", "rollback ClipProReceberStep");
    }
}

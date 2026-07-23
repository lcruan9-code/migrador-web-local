package br.com.lcsistemas.syspdv.athenas.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.Map;

/**
 * ATHENAS C000049 (RECEBER) → lc_sistemas.receber. DOIS conjuntos (espelha o script):
 * <ul>
 *   <li>ABERTAS (valor_atual&gt;0 AND situacao=1): tipo='FD', status='CA', id_pagamento=6,
 *       valor_rec=0.</li>
 *   <li>PAGAS (valor_pago&gt;0 AND situacao=2): tipo='FD', status='CR', id_pagamento=1,
 *       valor_rec=valor_pago, data_rec=(data_pagamento|hoje), juros_rec=valor_juros.</li>
 * </ul>
 * id_planocontas=28, id_contamovimento=1, id_convenio=0. codcliente → mapaClienteAthenas;
 * se não achar e for aberto, usa id_cliente=1. historico='MIGRACAO INFORTEC: &lt;data&gt;'.
 */
@SuppressWarnings("unchecked")
public class AthenasReceberStep extends AthenasStepBase {

    private static final int ID_PAGAMENTO_ABERTA = 6;
    private static final int ID_PAGAMENTO_PAGA   = 1;
    private static final int ID_PLANOCONTAS      = 28;
    private static final int ID_CONTAMOV         = 1;
    private static final int ID_CONVENIO_REC     = 0;
    private static final int ID_CLIENTE_FALLBACK = 1;

    @Override public String getNome() { return "ReceberStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        Map<Integer, Integer> mapaCli = (Map<Integer, Integer>) ctx.get("mapaClienteAthenas");
        if (mapaCli == null) {
            LOG.warning("[AthenasReceberStep] mapaClienteAthenas ausente — receber vazio.");
            contarInseridos(ctx, 0); return;
        }

        exec(my, "DELETE FROM lc_sistemas.receber");

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT codcliente, valor_atual, valor_pago, valor_original, valor_juros, situacao, documento, " +
                "data_emissao, data_vencimento, data_pagamento, codvenda, tipo, numero_cupom FROM C000049");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.receber(id_cliente, id_empresa, id_usuario, id_cobrador, id_vendedor, " +
                "id_operador, id_pagamento, id_planocontas, id_contamovimento, id_convenio, tipo, status, documento, " +
                "n_documento, lancamento, emissao, vencimento, parcela, valor_original, valor_rec, data_rec, juros_rec, " +
                "multa_rec, retencao_rec, valor_arec, valor_desconto, agencia, conta, conciliado, numero_cheque, " +
                "numero_boleto, historico, obs) " +
                "VALUES (?, 1, 1, 1, 1, 1, ?, 28, 1, 0, 'FD', ?, ?, '', ?, ?, ?, '1/1', ?, ?, ?, ?, " +
                "0, 0, 0, 0, '', '', '', '', '', ?, ?)");

            String hoje = new Date(System.currentTimeMillis()).toString();
            String horaNow = new Time(System.currentTimeMillis()).toString();
            String historico = "MIGRACAO INFORTEC: " + hoje;

            while (rs.next()) {
                int situacao = iCol(rs, "situacao");
                double valorAtual = clampD(rs.getDouble("valor_atual"));
                double valorPago  = clampD(rs.getDouble("valor_pago"));
                boolean aberta = valorAtual > 0 && situacao == 1;
                boolean paga   = valorPago > 0 && situacao == 2;
                if (!aberta && !paga) { ign++; continue; }

                int cliCod = iCol(rs, "codcliente");
                Integer idCli = mapaCli.get(cliCod);
                if (idCli == null) {
                    if (aberta) idCli = ID_CLIENTE_FALLBACK;
                    else { ign++; continue; }
                }

                Date dEmis = safeGetDate(rs, "data_emissao");
                Date dVen  = safeGetDate(rs, "data_vencimento");
                Date dPag  = safeGetDate(rs, "data_pagamento");
                String lancamento = dEmis != null ? dEmis.toString() : hoje;

                String obs = "COD VENDA: " + sCol(rs, "codvenda") + "\nTIPO: " + sCol(rs, "tipo")
                           + "\nCUPOM: " + sCol(rs, "numero_cupom");

                try {
                    pst.setInt(1, idCli);
                    pst.setInt(2, aberta ? ID_PAGAMENTO_ABERTA : ID_PAGAMENTO_PAGA); // id_pagamento
                    pst.setString(3, aberta ? "CA" : "CR");                          // status
                    pst.setString(4, fit(sCol(rs, "documento"), 20));               // documento
                    pst.setString(5, lancamento);                                    // lancamento
                    pst.setString(6, lancamento + " " + horaNow);                    // emissao
                    if (dVen != null) pst.setDate(7, dVen); else pst.setNull(7, Types.DATE); // vencimento
                    pst.setDouble(8, valorAtual);                                    // valor_original
                    pst.setDouble(9, aberta ? 0 : valorPago);                        // valor_rec
                    if (aberta) {
                        pst.setNull(10, Types.DATE);                                 // data_rec
                        pst.setDouble(11, 0);                                        // juros_rec
                    } else {
                        if (dPag != null) pst.setDate(10, dPag); else pst.setDate(10, Date.valueOf(hoje));
                        pst.setDouble(11, clampD(rs.getDouble("valor_juros")));
                    }
                    pst.setString(12, historico);                                    // historico
                    pst.setString(13, obs);                                          // obs
                    pst.executeUpdate(); ins++;
                } catch (SQLException e) {
                    err++; guardarAmostraErro(ctx, "receber cli=" + cliCod + " → " + e.getMessage());
                }
                if ((ins + err + ign) % 500 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo C000049 (RECEBER): " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins); contarIgnorados(ctx, ign); contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.receber", "rollback ReceberStep");
    }
}

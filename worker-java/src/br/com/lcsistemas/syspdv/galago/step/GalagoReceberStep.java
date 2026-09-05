package br.com.lcsistemas.syspdv.galago.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.Map;

/**
 * GALAGO RECEBER (SITUACAO = 'em aberto') → lc_sistemas.receber. Espelha o bloco RECEBER do .txt.
 *
 * <p>FK id_cliente: RECEBER.CLIENTE (int) é o mesmo código de CLIENTES.CODIGO — resolvido via
 * {@link MigracaoContext#getMapaCliente()} (populado pelo {@link GalagoClienteStep}). Título sem
 * cliente casado NÃO é ignorado — cai em {@code id_cliente=1}, exatamente como o .txt faz
 * ({@code UPDATE receber SET id_cliente = 1 WHERE situacao='em aberto' AND id_cliente IS NULL}).
 *
 * <p>id_pagamento=6, id_planocontas=28, id_contamovimento=1, id_convenio=0, tipo='FD', status='CA',
 * documento='00' fixo (valores literais do .txt).
 */
public class GalagoReceberStep extends GalagoStepBase {

    @Override public String getNome() { return "ReceberStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.receber");

        Map<Integer, Integer> mapaCli = ctx.getMapaCliente();

        int ins = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            // Diagnostico: mostra como a SITUACAO esta gravada de fato. O .txt foi escrito
            // para MySQL (comparacao case-insensitive); no Firebird ela e' sensivel, entao
            // um 'EM ABERTO' gravado diferente do esperado zeraria o step em silencio.
            Statement diag = null; ResultSet rd = null;
            try {
                diag = fb.createStatement();
                rd = diag.executeQuery(
                    "SELECT SITUACAO, COUNT(*) QTD FROM RECEBER GROUP BY SITUACAO");
                StringBuilder sb = new StringBuilder();
                while (rd.next()) {
                    if (sb.length() > 0) sb.append(" | ");
                    sb.append("'").append(sCol(rd, "SITUACAO")).append("'=").append(rd.getInt("QTD"));
                }
                LOG.info("[ReceberStep] SITUACAO na origem: " + sb);
                guardarAmostraErro(ctx, "[diag] SITUACAO na origem: " + sb);
            } catch (SQLException ignored) {
            } finally { close(rd); close(diag); }

            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT CLIENTE, PORTADOR, NRO_DOCUMENTO, DT_LANCAMENTO, DT_VENCIMENTO, VR_PARCELA, OBSERVACAO " +
                "FROM RECEBER WHERE UPPER(TRIM(SITUACAO)) = 'EM ABERTO'");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.receber(id_cliente, id_usuario, id_cobrador, id_vendedor, id_operador, " +
                "id_empresa, id_pagamento, id_planocontas, id_contamovimento, id_convenio, tipo, status, documento, " +
                "n_documento, lancamento, emissao, vencimento, parcela, valor_original, valor_rec, juros_rec, " +
                "multa_rec, valor_arec, retencao_rec, valor_desconto, agencia, conta, conciliado, numero_cheque, " +
                "numero_boleto, historico, obs) " +
                "VALUES (?,1,1,1,1,1,6,28,1,0,'FD','CA','00',?,?,?,?,'1/1',?,0,0,0,0,0,0,'','','','','',?,?)");

            while (rs.next()) {
                Integer clienteCod = toIntOrNull(sCol(rs, "CLIENTE"));
                Integer idCliente = (clienteCod != null) ? mapaCli.get(clienteCod) : null;
                if (idCliente == null) idCliente = 1; // .txt: sem casar cliente → id_cliente=1

                Date lancamento = safeGetDate(rs, "DT_LANCAMENTO");
                Date vencimento = safeGetDate(rs, "DT_VENCIMENTO");
                Timestamp emissao = lancamento != null ? new Timestamp(lancamento.getTime())
                                                        : new Timestamp(System.currentTimeMillis());
                double valor = clampD(numBR(rs, "VR_PARCELA"));

                String obs = "Cliente: " + (clienteCod != null ? clienteCod : "") + " - " + sCol(rs, "PORTADOR");

                try {
                    pst.setInt(1, idCliente);
                    pst.setString(2, fit(sCol(rs, "NRO_DOCUMENTO"), 15)); // n_documento
                    pst.setDate(3, lancamento);                          // lancamento
                    pst.setTimestamp(4, emissao);                        // emissao
                    pst.setDate(5, vencimento);                          // vencimento
                    pst.setDouble(6, valor);                             // valor_original
                    pst.setString(7, sCol(rs, "OBSERVACAO"));            // historico (longtext, sem limite prático)
                    pst.setString(8, obs);                               // obs (longtext)
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    err++;
                    guardarAmostraErro(ctx, "receber cliente=" + clienteCod + " doc=" + sCol(rs, "NRO_DOCUMENTO")
                        + " → " + e.getMessage());
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo RECEBER: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins); contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.receber", "rollback ReceberStep");
    }
}

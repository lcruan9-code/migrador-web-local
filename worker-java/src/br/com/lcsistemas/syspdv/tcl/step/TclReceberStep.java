package br.com.lcsistemas.syspdv.tcl.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.*;
import java.util.Map;

/**
 * TCL ERP ({@code fin_parcela_receber} + {@code fin_lancamento_receber}) →
 * {@code lc_sistemas.receber}.
 *
 * <p><b>O que define "em aberto" aqui é o SALDO, e nada mais.</b> Medido na base real em
 * 18/11/2026: das 2.803 parcelas, 2.801 estão com {@code ID_FIN_STATUS_PARCELA} = 2
 * (QUITADO) — inclusive <b>as 13 que ainda têm saldo</b>, e essas 13 têm
 * {@code VALOR_RECEBIDO} = 0. E 2.800 das "quitadas" não têm
 * {@code DATA_ULTIMO_RECEBIMENTO}. Ou seja: status e data de baixa <b>mentem</b> nesta
 * origem; {@code SALDO_RECEBER &gt; 0} é o único campo que se sustenta.
 *
 * <p>O script do setor filtra por {@code saldo_receber IS NOT NULL} e migra a coluna
 * {@code VALOR}. São duas diferenças: o {@code IS NOT NULL} inclui uma parcela de saldo zero
 * (R$ 75,00 já recebidos), e migrar o VALOR em vez do SALDO cobra de novo o que já foi pago.
 * Aqui vai o saldo, e só o que tem saldo.
 *
 * <p><b>O CONSUMIDOR FINAL não entra</b> ({@link TclClienteStep}), e com ele somem
 * <b>12 dos 13</b> títulos em aberto. O que sobra para esta loja é <b>1 título</b>, de
 * R$ 4.280,90. Não é defeito: é o que a loja tem fiado em nome de cliente.
 *
 * <p>A parcela sai como "N/total", com o total contado nas parcelas gravadas — o script
 * escrevia "3/3" para a parcela 3 de qualquer carnê.
 */
public class TclReceberStep extends StepBase {

    @Override public String getNome() { return "ReceberStep"; }

    @Override
    @SuppressWarnings("unchecked")
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my     = ctx.getDestinoConn();

        Map<Integer, Integer> mapaCli = (Map<Integer, Integer>) ctx.get("mapaClienteTcl");
        if (mapaCli == null) {
            throw new MigracaoException(getNome(),
                "O mapa de clientes não chegou — rode o ClienteStep antes do ReceberStep.");
        }

        exec(my, "DELETE FROM lc_sistemas.receber");
        execIgnore(my, "ALTER TABLE lc_sistemas.receber AUTO_INCREMENT = 1", "reset AI receber");

        int ins = 0, ign = 0, err = 0;
        double somaMigrada = 0, somaIgnorada = 0;

        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT p.ID, p.ID_FIN_LANCAMENTO_RECEBER AS lanc, p.NUMERO_PARCELA, "
                + "       p.DATA_EMISSAO, p.DATA_VENCIMENTO, p.SALDO_RECEBER, "
                + "       l.ID_CLIENTE, l.NUMERO_DOCUMENTO, "
                + "       (SELECT COUNT(*) FROM tclerp.fin_parcela_receber x "
                + "         WHERE x.ID_FIN_LANCAMENTO_RECEBER = p.ID_FIN_LANCAMENTO_RECEBER) AS total_parc "
                + "FROM tclerp.fin_parcela_receber p "
                + "INNER JOIN tclerp.fin_lancamento_receber l ON l.ID = p.ID_FIN_LANCAMENTO_RECEBER "
                + "WHERE p.SALDO_RECEBER > 0 ORDER BY p.ID");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.receber(id_cliente, id_empresa, id_usuario, id_cobrador, "
                + "id_vendedor, id_operador, id_pagamento, id_planocontas, id_contamovimento, "
                + "id_convenio, tipo, status, documento, n_documento, lancamento, emissao, "
                + "vencimento, parcela, valor_original, valor_rec, data_rec, juros_rec, multa_rec, "
                + "retencao_rec, valor_arec, valor_desconto, agencia, conta, conciliado, "
                + "numero_cheque, numero_boleto, historico, obs) "
                + "VALUES (?,1,1,1,1,1,6,29,1,1,'FD','CA','00',?,?,?,?,?,?,"
                + "        0.000,NULL,0.000,0.000,0.000,0.000,0.000,'','','','','',?,'')");

            String hoje = new Date(System.currentTimeMillis()).toString();

            while (rs.next()) {
                int    idParc = rs.getInt("ID");
                int    codCli = rs.getInt("ID_CLIENTE");
                double saldo  = numBR(rs, "SALDO_RECEBER");

                Integer idCli = mapaCli.get(codCli);
                if (idCli == null) {   // CONSUMIDOR FINAL e qualquer cliente não migrado
                    ign++; somaIgnorada += saldo; continue;
                }

                Date emissao = safeGetDate(rs, "DATA_EMISSAO");
                Date vencto  = safeGetDate(rs, "DATA_VENCIMENTO");
                String lanc  = emissao != null ? emissao.toString() : hoje;
                int nParc    = rs.getInt("NUMERO_PARCELA");
                int totParc  = Math.max(rs.getInt("total_parc"), nParc > 0 ? nParc : 1);

                try {
                    pst.setInt(1, idCli);
                    pst.setString(2, fit(s(rs.getString("NUMERO_DOCUMENTO")), 15));
                    pst.setString(3, lanc);
                    pst.setString(4, lanc + " 00:00:00");
                    if (vencto != null) pst.setDate(5, vencto); else pst.setNull(5, Types.DATE);
                    pst.setString(6, fit((nParc > 0 ? nParc : 1) + "/" + totParc, 6));
                    pst.setDouble(7, saldo);
                    pst.setString(8, "MIGRACAO TCL: " + hoje + " · parcela de origem " + idParc);
                    pst.executeUpdate();
                    ins++; somaMigrada += saldo;
                } catch (SQLException e) {
                    LOG.warning("[TclReceberStep] parcela=" + idParc + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "receber parcela=" + idParc + " → " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo fin_parcela_receber: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info(String.format("[TclReceberStep] %d titulo(s) migrado(s), somando R$ %.2f."
            + " %d ignorado(s) por serem de cliente nao migrado (CONSUMIDOR FINAL),"
            + " somando R$ %.2f.", ins, somaMigrada, ign, somaIgnorada));

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.receber", "rollback TclReceberStep");
    }
}

package br.com.lcsistemas.syspdv.atxxpert.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.Map;

/**
 * ATX XPERT (SQL Server dbo.CONTASRECEBER) → lc_sistemas.receber
 *
 * <p><b>O script do setor não cobre o financeiro</b> — e a origem tem 4.370 títulos, dos quais
 * <b>275 em aberto somando R$ 16.985,00</b> (MEDIDO em 03/12/2026).
 *
 * <p><b>Em aberto é o saldo, não um status.</b> Não existe marcador de situação utilizável:
 * {@code SIT_CONTA} é 0 e {@code VINCULADO} é 1 em todas as 4.370 linhas, {@code ID_SITUACOES} é
 * NULL em todas, e não há nada que marque cancelado ou estornado. O que separa pago de aberto é
 * {@code VALOR > VLRPAGO}. O corte de 0,02 mata resíduo de centavo de baixa parcial.
 *
 * <p>Datas: {@code DTAVCTO} é o vencimento e {@code DTACONTA} a emissão — as duas preenchidas nas
 * 4.370. Os 275 em aberto vencem entre 03/01/2025 e 01/12/2026, <b>todos já vencidos</b>.
 *
 * <p>Nenhum título é órfão: {@code ID_ENTIDADE} é NOT NULL e todos apontam para entidade
 * existente. Dos R$ 16.985,00, R$ 11.267,00 estão em 12 entidades que são controle interno da
 * loja (transferência, despesa, produtos vencidos, funcionário) — migram do mesmo jeito, porque
 * são títulos reais no sistema do cliente e o único critério para excluí-los seria o texto do
 * nome. Ver o {@link AtxXpertClienteStep}.
 *
 * <p>O {@code HISTORICO} da origem vai para a obs: as 4.370 linhas começam com "Venda para " e
 * 4.259 citam a NFC-e — é o que o operador usa para reconhecer o título no LC.
 */
@SuppressWarnings("unchecked")
public class AtxXpertReceberStep extends StepBase {

    @Override public String getNome() { return "ReceberStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        Map<String, Integer> mapaCli = (Map<String, Integer>) ctx.get("mapaClienteAtxXpert");
        if (mapaCli == null) {
            LOG.warning("[AtxXpertReceberStep] mapaClienteAtxXpert ausente — receber vazio.");
            contarInseridos(ctx, 0); return;
        }

        exec(my, "DELETE FROM lc_sistemas.receber");

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery(
                "SELECT CAST(ID_ENTIDADE AS VARCHAR(30)) AS identidade, " +
                "CAST(DOCUMENTO AS VARCHAR(40)) AS documento, " +
                "CAST(NRODOC AS VARCHAR(30)) AS nrodoc, " +
                "VALOR, VLRPAGO, DTAVCTO, DTACONTA, HISTORICO " +
                "FROM dbo.CONTASRECEBER " +
                "WHERE (ISNULL(VALOR,0) - ISNULL(VLRPAGO,0)) > 0.02");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.receber(" +
                "id_cliente, id_empresa, id_usuario, id_cobrador, id_vendedor, id_operador, " +
                "id_pagamento, id_planocontas, id_contamovimento, id_convenio, " +
                "tipo, status, documento, n_documento, " +
                "lancamento, emissao, vencimento, parcela, " +
                "valor_original, valor_rec, data_rec, juros_rec, multa_rec, " +
                "retencao_rec, valor_arec, valor_desconto, " +
                "agencia, conta, conciliado, numero_cheque, numero_boleto, " +
                "historico, obs) " +
                "VALUES (?,?,?,?,?,?, ?,?,?,?, ?,?,?,?, ?,?,?,?, ?,0.000,NULL,0.000,0.000, " +
                "        0.000,0.000,0.000, '','','','','', ?,?)");

            String stamp = new Timestamp(System.currentTimeMillis()).toString();

            while (rs.next()) {
                String identidade = s(rs.getString("identidade"));
                String doc   = s(rs.getString("documento"));
                String nrodoc = s(rs.getString("nrodoc"));
                double valor = clamp(rs.getDouble("VALOR"));
                double pago  = clamp(rs.getDouble("VLRPAGO"));
                double saldo = round2(valor) - round2(pago);
                Date vencto  = safeGetDate(rs, "DTAVCTO");
                Date emissao = safeGetDate(rs, "DTACONTA");
                String hist  = s(rs.getString("HISTORICO"));

                Integer idCli = mapaCli.get(identidade);
                if (idCli == null) { ign++; continue; }
                if (saldo <= 0.02) { ign++; continue; }

                String nDoc = !doc.isEmpty() ? doc : nrodoc;
                String emiStr = (emissao != null ? emissao.toString()
                    : new Date(System.currentTimeMillis()).toString());
                String emiDatetime = emiStr + " " + new Time(System.currentTimeMillis()).toString();

                try {
                    pst.setInt(1, idCli);
                    pst.setInt(2, ID_EMPRESA);
                    pst.setInt(3, ID_USUARIO);
                    pst.setInt(4, ID_COBRADOR);
                    pst.setInt(5, ID_VENDEDOR);
                    pst.setInt(6, ID_OPERADOR);
                    pst.setInt(7, ID_PAGAMENTO_REC);
                    pst.setInt(8, ID_PLANOCONTAS_REC);
                    pst.setInt(9, ID_CONTAMOV_REC);
                    pst.setInt(10, ID_CONVENIO);
                    pst.setString(11, "FD");
                    pst.setString(12, "CA");
                    pst.setString(13, "00");          // a venda de origem não é migrada
                    pst.setString(14, fit(nDoc, 15));
                    pst.setString(15, emiStr);
                    pst.setString(16, emiDatetime);
                    if (vencto != null) pst.setDate(17, vencto); else pst.setNull(17, Types.DATE);
                    pst.setString(18, "1/1");         // a origem não tem coluna de parcela
                    pst.setDouble(19, clamp(saldo));
                    pst.setString(20, "MIGRACAO ATX XPERT: " + stamp);
                    pst.setString(21, fit(hist, 100));
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[AtxXpertReceberStep] ID_ENTIDADE=" + identidade + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "receber ID_ENTIDADE=" + identidade + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err + ign) % 500 == 0) { try { my.commit(); } catch (SQLException ex) { /* segue */ } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo dbo.CONTASRECEBER: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    private static double round2(double v) { return Math.round(v * 100.0) / 100.0; }
    private static double clamp(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return 0;
        if (v > 99999999.9999 || v < -99999999.9999) return 0;
        return v;
    }
    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.receber", "rollback AtxXpertReceberStep");
    }
}

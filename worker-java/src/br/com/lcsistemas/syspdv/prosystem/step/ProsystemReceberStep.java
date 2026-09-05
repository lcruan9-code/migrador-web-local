package br.com.lcsistemas.syspdv.prosystem.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.Map;

/**
 * PROSYSTEM (MySQL prosystem.receber + prosystem.total) → lc_sistemas.receber
 *
 * <p>1 - SCRIPT.txt (linhas 382-438): cada parcela de {@code receber} é religada à venda
 * ({@code total}) por {@code receber.id_total = total.id}; o cliente da venda
 * ({@code total.cliente}) é o mesmo {@code codigo} usado como {@code numero_cartao} no
 * ClienteStep. Registros sem cliente casado são ignorados (o .txt faz o mesmo —
 * {@code where id_cliente is not null}). Defaults fixos do .txt: id_pagamento=6,
 * id_planocontas=29, id_contamovimento=1, id_convenio=1, tipo='FD', status='CA',
 * documento='00' (fixo), n_documento=total.documento, parcela='1/1'.
 */
@SuppressWarnings("unchecked")
public class ProsystemReceberStep extends StepBase {

    @Override public String getNome() { return "ReceberStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my     = ctx.getDestinoConn();

        Map<String, Integer> mapaCli = (Map<String, Integer>) ctx.get("mapaClienteProsystem");
        if (mapaCli == null) {
            LOG.warning("[ProsystemReceberStep] mapaClienteProsystem ausente — receber vazio.");
            contarInseridos(ctx, 0); return;
        }

        exec(my, "DELETE FROM lc_sistemas.receber");

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT r.vencimento, r.valor, t.documento, t.data AS data_total, t.cliente " +
                "FROM prosystem.receber r " +
                "INNER JOIN prosystem.total t ON r.id_total = t.id " +
                "WHERE t.cliente IS NOT NULL");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.receber(" +
                "id_cliente, id_empresa, id_usuario, id_cobrador, id_vendedor, id_operador, " +
                "id_pagamento, id_planocontas, id_contamovimento, id_convenio, tipo, status, " +
                "documento, n_documento, lancamento, emissao, vencimento, parcela, " +
                "valor_original, valor_rec, data_rec, juros_rec, multa_rec, retencao_rec, " +
                "valor_arec, valor_desconto, agencia, conta, conciliado, numero_cheque, " +
                "numero_boleto, historico, obs) " +
                "VALUES (?,1,1,1,1,1, 6,29,1,1,'FD','CA', " +
                "        '00',?,?,?,?, '1/1', " +
                "        ?,0.000,NULL,0.000,0.000,0.000, 0.000,0.000,'','','','', '',?,'')");

            String hoje    = new Date(System.currentTimeMillis()).toString();
            String horaNow = new Time(System.currentTimeMillis()).toString();

            while (rs.next()) {
                Date   vencto    = safeGetDate(rs, "vencimento");
                double valor     = numBR(rs, "valor");
                String documento = s(rs.getString("documento"));
                Date   dataTotal = safeGetDate(rs, "data_total");
                String codCli    = s(rs.getString("cliente"));

                Integer idCli = mapaCli.get(codCli);
                if (idCli == null) { ign++; continue; }

                String lancStr = dataTotal != null ? dataTotal.toString() : hoje;
                String emissao = lancStr + " " + horaNow;

                try {
                    pst.setInt(1, idCli);
                    pst.setString(2, fit(documento, 15));   // n_documento
                    pst.setString(3, lancStr);              // lancamento (date)
                    pst.setString(4, emissao);              // emissao (datetime)
                    if (vencto != null) pst.setDate(5, vencto); else pst.setNull(5, Types.DATE);
                    pst.setDouble(6, valor);                // valor_original
                    pst.setString(7, "MIGRACAO PROSYSTEM: " + hoje);   // historico (longtext)
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[ProsystemReceberStep] cliente=" + codCli + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "receber cliente=" + codCli + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err + ign) % 500 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo receber/total: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.receber", "rollback ProsystemReceberStep");
    }
}

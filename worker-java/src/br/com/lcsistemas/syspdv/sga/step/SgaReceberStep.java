package br.com.lcsistemas.syspdv.sga.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.Map;

/**
 * SGA SISTEMAS (Firebird ARECEBER + VENDAS + RECEBIMENTOS) → lc_sistemas.receber
 *
 * <p>SCRIPT: source onde {@code PAGAMENTO='' AND DOCUMENTO<>'TROCA' AND IDCARTAO=''}.
 * ARECEBER.IDCOMPRA → VENDAS.IDCOMPRA dá IDCLIENTE/NUMNOTA/DATA/VALOR/DESCONTO/
 * VLRENTRADA; ARECEBER.IDPARCELA → RECEBIMENTOS.IDPARCELA dá VALORPAGO.
 * id_cliente via VENDAS.IDCLIENTE → mapaClienteSga (pula se não casar).
 * id_pagamento=6, <b>id_planocontas=28</b> (igual ao CMM, difere do padrão 29),
 * id_convenio=0 (não a constante 1). documento/n_documento com fallback '00'/'';
 * parcela=PARCELA concatenado consigo mesmo. <b>valor_original = VALOR − PAGO</b>
 * (saldo em aberto). obs = AGENCIA/TAXA/DESCONTO/ENTRADA (texto informativo).
 */
@SuppressWarnings("unchecked")
public class SgaReceberStep extends StepBase {

    private static final int ID_PLANOCONTAS_REC_SGA = 28;

    @Override public String getNome() { return "ReceberStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        Map<String, Integer> mapaCli = (Map<String, Integer>) ctx.get("mapaClienteSga");
        if (mapaCli == null) {
            LOG.warning("[SgaReceberStep] mapaClienteSga ausente — receber vazio.");
            contarInseridos(ctx, 0); return;
        }

        exec(my, "DELETE FROM lc_sistemas.receber");

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT r.DOCUMENTO, v.IDCLIENTE, v.NUMNOTA, v.DATA, v.VALOR, " +
                "rec.VALORPAGO, r.VENCIMENTO, r.PARCELA, r.AGENCIA, r.TAXADIA, v.DESCONTO, v.VLRENTRADA " +
                "FROM ARECEBER r " +
                "INNER JOIN VENDAS v ON v.IDCOMPRA = r.IDCOMPRA " +
                "LEFT JOIN RECEBIMENTOS rec ON rec.IDPARCELA = r.IDPARCELA " +
                "WHERE r.PAGAMENTO = '' AND r.DOCUMENTO <> 'TROCA' AND r.IDCARTAO = ''");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.receber(" +
                "id_cliente, id_operador, id_empresa, id_usuario, id_cobrador, id_vendedor, " +
                "id_pagamento, id_planocontas, id_contamovimento, id_convenio, " +
                "tipo, status, documento, n_documento, lancamento, emissao, vencimento, parcela, " +
                "valor_original, valor_rec, data_rec, juros_rec, multa_rec, retencao_rec, " +
                "valor_arec, valor_desconto, historico, obs) " +
                "VALUES (?,?,?,?,?,?, ?,?,?,?, ?,?,?,?, ?,?,?,?, ?, " +
                "0.000, NULL, 0.000, 0.000, 0.000, 0.000, 0.000, ?, ?)");

            String stamp = new Timestamp(System.currentTimeMillis()).toString();

            while (rs.next()) {
                String documento = s(rs.getString("DOCUMENTO"));
                String idCliente = s(rs.getString("IDCLIENTE"));
                Integer idCli = idCliente.isEmpty() ? null : mapaCli.get(idCliente);
                if (idCli == null) { ign++; continue; }

                String numNota = s(rs.getString("NUMNOTA"));
                Date data = safeGetDate(rs, "DATA");
                double valor = numBR(rs, "VALOR");
                double pago = numBR(rs, "VALORPAGO");
                Date vencimento = safeGetDate(rs, "VENCIMENTO");
                String parcelaRaw = s(rs.getString("PARCELA"));
                String agencia = s(rs.getString("AGENCIA"));
                double taxaDia = numBR(rs, "TAXADIA");
                double desconto = numBR(rs, "DESCONTO");
                double vlrEntrada = numBR(rs, "VLRENTRADA");

                String docStr = documento.isEmpty() ? "00" : documento;
                String emiStr = (data != null ? data.toString() : new Date(System.currentTimeMillis()).toString());
                String emiDatetime = emiStr + " " + new Time(System.currentTimeMillis()).toString();
                String parcela = parcelaRaw.isEmpty() ? "1/1" : (parcelaRaw + "/" + parcelaRaw);
                double valorOriginal = valor - pago;
                String obs = "AGENCIA: " + agencia + "\nTAXA RS: " + taxaDia
                           + "\nDESCONTO RS: " + desconto + "\nENTRADA RS: " + vlrEntrada;

                try {
                    int i = 1;
                    pst.setInt(i++, idCli);
                    pst.setInt(i++, ID_OPERADOR);
                    pst.setInt(i++, ID_EMPRESA);
                    pst.setInt(i++, ID_USUARIO);
                    pst.setInt(i++, ID_COBRADOR);
                    pst.setInt(i++, ID_VENDEDOR);
                    pst.setInt(i++, ID_PAGAMENTO_REC);
                    pst.setInt(i++, ID_PLANOCONTAS_REC_SGA);
                    pst.setInt(i++, ID_CONTAMOV_REC);
                    pst.setInt(i++, 0); // id_convenio (SCRIPT usa 0)
                    pst.setString(i++, "FD");
                    pst.setString(i++, "CA");
                    pst.setString(i++, fit(docStr, 30));
                    pst.setString(i++, fit(numNota, 15));
                    pst.setString(i++, emiStr);
                    pst.setString(i++, emiDatetime);
                    if (vencimento != null) pst.setDate(i++, vencimento); else pst.setNull(i++, Types.DATE);
                    pst.setString(i++, fit(parcela, 10));
                    pst.setDouble(i++, valorOriginal);
                    pst.setString(i++, "MIGRACAO SGA: " + stamp);
                    pst.setString(i++, obs);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[SgaReceberStep] documento=" + documento + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "receber documento=" + documento + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err + ign) % 500 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo ARECEBER: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.receber", "rollback SgaReceberStep");
    }
}

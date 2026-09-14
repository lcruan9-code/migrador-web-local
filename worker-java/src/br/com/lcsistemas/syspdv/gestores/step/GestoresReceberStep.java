package br.com.lcsistemas.syspdv.gestores.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.Map;

/**
 * GESTORES (Postgres public.crb_documento) → lc_sistemas.receber
 *
 * Migra apenas títulos em aberto (valor_pago &lt; valor_original). Resolve
 * id_cliente via mapaCliente (id_pessoa → id). valor_original do destino recebe
 * o saldo aberto (valor_original − valor_pago).
 */
public class GestoresReceberStep extends StepBase {

    @Override public String getNome() { return "ReceberStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        Map<Integer, Integer> mapaCli = ctx.getMapaCliente();
        if (mapaCli == null) {
            LOG.warning("[GestoresReceberStep] mapaCliente ausente — receber vazio.");
            contarInseridos(ctx, 0); return;
        }

        exec(my, "DELETE FROM lc_sistemas.receber");

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(
                // situacao = 1 entrou com a revisao do script do setor (14/09/2026):
                // sem ele vinham tambem os titulos cancelados/baixados, que nao sao
                // divida — o saldo aberto batia, a lista nao.
                "SELECT id_pessoa, documento, data_emissao, data_vencimento, valor_original, valor_pago " +
                "FROM crb_documento WHERE valor_pago < valor_original AND situacao = 1");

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

            while (rs.next()) {
                int    idPessoa = rs.getInt(1);
                String documento = s(rs.getString(2));
                Date   emissao  = rs.getDate(3);
                Date   vencto   = rs.getDate(4);
                double valorOrig = rs.getDouble(5);
                double valorPago = rs.getDouble(6);

                Integer idCli = mapaCli.get(idPessoa);
                if (idCli == null) { ign++; continue; }

                double saldo = valorOrig - valorPago;
                if (saldo <= 0) { ign++; continue; }

                String emissaoStr = (emissao != null ? emissao.toString()
                                   : new Date(System.currentTimeMillis()).toString());
                String lancStr = emissaoStr + " " + new Time(System.currentTimeMillis()).toString();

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
                    pst.setString(13, "00");
                    pst.setString(14, fit(documento.isEmpty() ? String.valueOf(idPessoa) : documento, 20));
                    pst.setString(15, emissaoStr);
                    pst.setString(16, lancStr);
                    if (vencto != null) pst.setDate(17, vencto); else pst.setNull(17, Types.DATE);
                    pst.setString(18, "1/1");
                    pst.setDouble(19, saldo);
                    pst.setString(20, "");                                  // historico
                    pst.setString(21, "MIGRACAO GESTORES/BRAJAN: " + new Timestamp(System.currentTimeMillis()));
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[GestoresReceberStep] doc=" + documento + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "receber doc='" + documento + "' id_pessoa=" + idPessoa + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err + ign) % 500 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo crb_documento: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.receber", "rollback GestoresReceberStep");
    }
}

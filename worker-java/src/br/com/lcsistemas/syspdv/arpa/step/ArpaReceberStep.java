package br.com.lcsistemas.syspdv.arpa.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.Map;

/**
 * ARPA (Postgres parcelas + parcelas_clientes − parcelas_quitadas) → lc_sistemas.receber
 *
 * Espelha o bloco RECEBER do script: junta parcelas com o cliente (parcelas_clientes),
 * exclui as quitadas e resolve id_cliente via mapaCliente (codigo → id).
 */
public class ArpaReceberStep extends StepBase {

    @Override public String getNome() { return "ReceberStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        Map<Integer, Integer> mapaCli = ctx.getMapaCliente();
        if (mapaCli == null) {
            LOG.warning("[ArpaReceberStep] mapaCliente ausente — receber vazio.");
            contarInseridos(ctx, 0); return;
        }

        exec(my, "DELETE FROM lc_sistemas.receber");

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(
                "SELECT p.codigo, p.ordem, p.data, p.vencimento, p.valor, pc.cliente " +
                "FROM parcelas p " +
                "INNER JOIN parcelas_clientes pc ON pc.parcela = p.codigo " +
                "LEFT JOIN parcelas_quitadas q ON q.parcela = p.codigo " +
                "WHERE q.parcela IS NULL");

            pst = my.prepareStatement(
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

            // 1 receber por parcela (o script insere FROM parcelas — evita duplicar
            // caso parcelas_clientes tenha mais de uma linha para a mesma parcela).
            java.util.Set<Integer> seenParcela = new java.util.HashSet<>();
            while (rs.next()) {
                int     cod      = rs.getInt(1);
                if (!seenParcela.add(cod)) continue;
                String  ordem    = s(rs.getString(2));
                Date    data     = rs.getDate(3);
                Date    vencto   = rs.getDate(4);
                double  valor    = rs.getDouble(5);
                int     codCli   = rs.getInt(6);

                Integer idCli = mapaCli.get(codCli);
                if (idCli == null) { ign++; continue; }

                String dataStr = (data != null ? data.toString()
                                : new Date(System.currentTimeMillis()).toString());
                String emissaoStr = dataStr + " " + new Time(System.currentTimeMillis()).toString();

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
                    pst.setString(14, fit(ordem.isEmpty() ? String.valueOf(cod) : ordem, 20));
                    pst.setString(15, dataStr);
                    pst.setString(16, emissaoStr);
                    if (vencto != null) pst.setDate(17, vencto); else pst.setNull(17, Types.DATE);
                    pst.setString(18, "1/1");
                    pst.setDouble(19, valor);
                    pst.setString(20, "");                                  // historico
                    pst.setString(21, "SISTEMA ARPA: " + new Timestamp(System.currentTimeMillis())); // obs
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[ArpaReceberStep] parcela=" + cod + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "receber parcela=" + cod + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err + ign) % 500 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo parcelas: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.receber", "rollback ArpaReceberStep");
    }
}

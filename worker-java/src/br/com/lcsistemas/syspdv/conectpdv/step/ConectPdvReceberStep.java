package br.com.lcsistemas.syspdv.conectpdv.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.Map;

/**
 * CONECT PDV (Firebird CONTA) → lc_sistemas.receber
 * CONTA.CODIGO = código do cliente → cliente.id via ctx["mapaClienteConect"].
 */
@SuppressWarnings("unchecked")
public class ConectPdvReceberStep extends StepBase {

    @Override public String getNome() { return "ReceberStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        Map<Integer, Integer> mapaCli = (Map<Integer, Integer>) ctx.get("mapaClienteConect");
        if (mapaCli == null) {
            LOG.warning("[ConectPdvReceberStep] mapaClienteConect ausente — receber vazio.");
            contarInseridos(ctx, 0); return;
        }

        exec(my, "DELETE FROM lc_sistemas.receber");

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT CODIGO, CLIENTE, DESCRICAO, NUMEROVENDA, DATACOMPRA, HORACOMPRA, " +
                "DATAVENCIMENTO, TOTALLINHA FROM CONTA");
            pst = prepararInsert(my, 
                "INSERT INTO lc_sistemas.receber(" +
                "id_cliente, id_empresa, id_usuario, id_cobrador, id_vendedor, id_operador, " +
                "id_pagamento, id_planocontas, id_contamovimento, id_convenio, " +
                "tipo, status, documento, n_documento, lancamento, emissao, vencimento, parcela, " +
                "valor_original, historico, obs) " +
                "VALUES (?,?,?,?,?,?, ?,?,?,?, ?,?,?,?,?,?,?,?, ?,?,?)");

            while (rs.next()) {
                int    codCli = rs.getInt("CODIGO");
                Integer idCli = mapaCli.get(codCli);
                if (idCli == null) { ign++; continue; }

                String cliente = s(rs.getString("CLIENTE"));
                String descr   = s(rs.getString("DESCRICAO"));
                String numVenda= s(rs.getString("NUMEROVENDA"));
                Date   dtCompra= safeGetDate(rs, "DATACOMPRA");
                String hora    = s(rs.getString("HORACOMPRA"));
                Date   dtVenc  = safeGetDate(rs, "DATAVENCIMENTO");
                double total   = clamp(rs.getDouble("TOTALLINHA"));

                // No destino `lancamento` é DATE e `emissao` é DATETIME — não é simétrico.
                // Estes dois estavam TROCADOS: a string com hora ia para o lancamento e o H2
                // recusava a linha inteira ("Cannot parse DATE constant 2022-11-29 13:39:47"),
                // derrubando os 7 títulos da base do CONNECT PDC (04/11/2026). Passar um
                // Timestamp tipado numa coluna DATE o H2 converte sozinho — é o que SGBR e os
                // steps genéricos fazem —, mas uma STRING com hora ele lê ao pé da letra.
                String dataStr = dtCompra != null ? dtCompra.toString()
                               : new Date(System.currentTimeMillis()).toString();
                String dataHoraStr = dataStr + " "
                    + (hora.isEmpty() ? new Time(System.currentTimeMillis()).toString() : hora);
                String obs = "COD VENDA: " + numVenda + " | CLIENTE: " + cliente + " | PRODUTO: " + descr;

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
                    pst.setString(14, fit(numVenda, 15));   // n_documento é varchar(15)
                    pst.setString(15, dataStr);            // lancamento  DATE
                    pst.setString(16, dataHoraStr);        // emissao     DATETIME
                    if (dtVenc != null) pst.setDate(17, dtVenc); else pst.setNull(17, Types.DATE);
                    pst.setString(18, "1/1");
                    pst.setDouble(19, total);
                    pst.setString(20, "MIGRACAO CONECT PDV: " + new Timestamp(System.currentTimeMillis()));
                    pst.setString(21, fit(obs, 255));
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[ConectPdvReceberStep] cliCod=" + codCli + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "receber cliCod=" + codCli + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err + ign) % 500 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo CONTA: " + e.getMessage(), e);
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
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.receber", "rollback ConectPdvReceberStep");
    }
}

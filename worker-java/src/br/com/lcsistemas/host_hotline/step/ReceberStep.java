package br.com.lcsistemas.host_hotline.step;

import br.com.lcsistemas.host_hotline.core.MigracaoContext;
import br.com.lcsistemas.host_hotline.core.MigracaoException;

import java.sql.*;
import java.util.Map;

/**
 * HOST-HOTLINE (MySQL host.contas_receber WHERE situacao='ABERTO') -> lc_sistemas.receber
 *
 * Le contas a receber em aberto do host. Resolve id_cliente via mapaCliente
 * (preenchido pelo ClienteStep: id_cliente_host -> id_cliente_lc).
 *
 * id_pagamento=6, id_planocontas=28, id_contamovimento=1, id_convenio=0.
 * Registros sem id_cliente mapeado sao ignorados.
 */
public class ReceberStep extends StepBase {

    @Override
    public String getNome() { return "ReceberStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.receber");
        execIgnore(my, "ALTER TABLE lc_sistemas.receber AUTO_INCREMENT = 1", "reset AI receber");

        Map<Integer, Integer> mapaCliente = ctx.getMapaCliente();

        int ins = 0, err = 0, ign = 0;
        PreparedStatement pst = null;
        Statement stFb = null;
        ResultSet rs = null;

        try {
            stFb = fb.createStatement();
            rs   = stFb.executeQuery(
                "SELECT id_cliente, numero_documento, dt_conta, dt_venc, " +
                "vlr_conta, vlr_quitacao, historico " +
                "FROM CONTAS_RECEBER " +
                "WHERE situacao = 'ABERTO'");

            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.receber(" +
                "id_cliente,id_usuario,id_operador,id_cobrador,id_vendedor,id_empresa," +
                "id_pagamento,id_planocontas,id_contamovimento,id_convenio," +
                "tipo,status,documento,n_documento,lancamento,emissao,vencimento,parcela," +
                "valor_original,valor_rec,data_rec,juros_rec,multa_rec,valor_arec,valor_desconto," +
                "agencia,conta,conciliado,numero_cheque,numero_boleto,historico,obs) " +
                "VALUES (?,1,1,1,1,1,6,28,1,0,'FD','CA','00',?,?,?,?,?," +
                "?,0,NULL,0,0,0,0,'','','','','',?,NULL)");

            while (rs.next()) {
                int    idClienteHost = rs.getInt(1);
                String numDoc        = rs.getString(2);
                Date   dtConta       = safeGetDate(rs, 3);
                Date   dtVenc        = safeGetDate(rs, 4);
                double vlrConta      = rs.getDouble(5);
                double vlrQuitacao   = rs.getDouble(6);
                String historico     = rs.getString(7);

                Integer idClienteLc = mapaCliente.get(idClienteHost);
                if (idClienteLc == null) { ign++; continue; }

                double valorOriginal = vlrConta - vlrQuitacao;
                if (valorOriginal < 0) valorOriginal = 0;

                Timestamp emissao = new Timestamp(System.currentTimeMillis());
                String hist = "MIGRAÇÃO HOST\n" + (historico != null ? historico : "");

                try {
                    pst.setInt(1, idClienteLc);
                    pst.setString(2, numDoc != null ? numDoc.trim() : "");
                    if (dtConta != null) pst.setDate(3, dtConta); else pst.setNull(3, Types.DATE);
                    pst.setTimestamp(4, emissao);
                    if (dtVenc != null) pst.setDate(5, dtVenc); else pst.setNull(5, Types.DATE);
                    pst.setString(6, "1/1");
                    pst.setDouble(7, valorOriginal);
                    pst.setString(8, hist);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[ReceberStep] Erro id_cliente=" + idClienteHost + ": " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo contas_receber do host: " + e.getMessage(), e);
        } finally { close(rs); close(stFb); close(pst); }

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.receber", "rollback ReceberStep");
    }
}

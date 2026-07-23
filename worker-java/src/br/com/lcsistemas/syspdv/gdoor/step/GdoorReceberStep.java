package br.com.lcsistemas.syspdv.gdoor.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.Map;

/**
 * GDoor (Firebird RECEBER) → lc_sistemas.receber
 *
 * <p>Faz JOIN com CLIENTE para obter CODIGO do cliente e resolve o id MySQL
 * via {@link MigracaoContext#getMapaCliente()} (preenchido por {@link GdoorClienteStep}).
 *
 * <p>Filtra registros já quitados via saldo: VALOR_DUP - (VALOR_REC + VALOR_DES) &lt;= 0.
 */
public class GdoorReceberStep extends StepBase {

    @Override public String getNome() { return "ReceberStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Map<Integer, Integer> mapaCli = ctx.getMapaCliente();
        if (mapaCli == null) {
            LOG.warning("[GdoorReceberStep] mapaCliente não encontrado — receber será vazio.");
            contarInseridos(ctx, 0);
            return;
        }

        exec(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.receber");

        String selectSql =
            "SELECT r.DOCUMENTO, r.EMISSAO, r.VENCIMENTO, r.HISTORICO, " +
            "       r.VALOR_DUP, r.VALOR_REC, r.VALOR_DES, " +
            "       c.CODIGO AS COD_CLI " +
            "FROM RECEBER r " +
            "LEFT JOIN CLIENTE c ON c.CODIGO = r.COD_CLIENTE";

        String insertSql =
            "INSERT INTO lc_sistemas.receber " +
            "  (id_cliente, id_empresa, id_usuario, id_cobrador, id_vendedor, id_operador, " +
            "   id_pagamento, id_planocontas, id_contamovimento, id_convenio, " +
            "   tipo, status, documento, n_documento, " +
            "   lancamento, emissao, vencimento, parcela, " +
            "   valor_original, valor_rec, data_rec, juros_rec, multa_rec, " +
            "   retencao_rec, valor_arec, valor_desconto, " +
            "   agencia, conta, conciliado, numero_cheque, numero_boleto, " +
            "   historico, obs) " +
            "VALUES (?,?,?,?,?,?, ?,?,?,?, ?,?,?,?, ?,?,?,?, ?,0.000,NULL,0.000,0.000, " +
            "        0.000,0.000,0.000, '','','','','', ?,?)";

        int ins = 0, err = 0;
        Statement stFb = null; ResultSet rsFb = null;
        PreparedStatement psIns = null;
        try {
            stFb  = ctx.getOrigemConn().createStatement();
            rsFb  = stFb.executeQuery(selectSql);
            psIns = ctx.getDestinoConn().prepareStatement(insertSql);

            while (rsFb.next()) {
                int    codCli   = rsFb.getInt("COD_CLI");
                Integer idCli   = mapaCli.get(codCli);
                if (idCli == null || idCli == 0) { contarIgnorados(ctx, 1); continue; }

                double valorDup = rsFb.getDouble("VALOR_DUP");
                double valorRec = rsFb.getDouble("VALOR_REC");
                double valorDes = rsFb.getDouble("VALOR_DES");
                double saldo    = valorDup - (valorRec + valorDes);
                if (saldo <= 0) { contarIgnorados(ctx, 1); continue; } // já quitado

                String documento = fit(rsFb.getString("DOCUMENTO"), 20);
                java.sql.Date emissao = rsFb.getDate("EMISSAO");
                java.sql.Date vencto  = rsFb.getDate("VENCIMENTO");
                String historico      = fit(rsFb.getString("HISTORICO"), 100);

                String emissaoStr = emissao != null
                    ? emissao.toString()
                    : new java.sql.Date(System.currentTimeMillis()).toString();
                String lancStr = emissaoStr + " " + new java.sql.Time(System.currentTimeMillis()).toString();

                try {
                    psIns.setInt   (1,  idCli);
                    psIns.setInt   (2,  ID_EMPRESA);
                    psIns.setInt   (3,  ID_USUARIO);
                    psIns.setInt   (4,  ID_COBRADOR);
                    psIns.setInt   (5,  ID_VENDEDOR);
                    psIns.setInt   (6,  ID_OPERADOR);
                    psIns.setInt   (7,  ID_PAGAMENTO_REC);
                    psIns.setInt   (8,  ID_PLANOCONTAS_REC);
                    psIns.setInt   (9,  ID_CONTAMOV_REC);
                    psIns.setInt   (10, ID_CONVENIO);
                    psIns.setString(11, "FD");
                    psIns.setString(12, "CA");
                    psIns.setString(13, "00");
                    psIns.setString(14, documento);
                    psIns.setString(15, emissaoStr);                      // lancamento (DATE)
                    psIns.setString(16, lancStr);                          // emissao (DATETIME)
                    if (vencto != null) psIns.setDate(17, vencto); else psIns.setNull(17, Types.DATE);
                    psIns.setString(18, "1/1");
                    psIns.setDouble(19, saldo);
                    psIns.setString(20, historico);
                    psIns.setString(21, "MIGRACAO GDOOR: " +
                        new java.sql.Timestamp(System.currentTimeMillis()));
                    psIns.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[GdoorReceberStep] doc=" + documento + ": " + e.getMessage());
                    guardarAmostraErro(ctx,
                        "receber doc='" + documento + "' codCli=" + codCli + " → " + e.getMessage());
                    err++;
                }
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo RECEBER: " + e.getMessage(), e);
        } finally {
            close(rsFb); close(stFb); close(psIns);
        }

        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.receber", "rollback GdoorReceberStep");
    }
}

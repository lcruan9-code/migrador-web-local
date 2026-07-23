package br.com.lcsistemas.syspdv.vrsystem.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * E-Trade/VR System (SQL Server dbo.Financeiro_Conta) → lc_sistemas.receber
 *
 * Migra apenas títulos a RECEBER em aberto: Pagar_Receber='R', Situacao='A',
 * Filial__Codigo=1, Tipo='P' (espelha o script). Resolve id_cliente via
 * ctx["vrMapaCliente"] (Cli_For.Codigo → cliente.id). Sem contas a pagar.
 */
@SuppressWarnings("unchecked")
public class VrSystemReceberStep extends StepBase {

    @Override public String getNome() { return "ReceberStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        Map<Long, Integer> mapaCli = (Map<Long, Integer>) ctx.get("vrMapaCliente");
        if (mapaCli == null) {
            LOG.warning("[VrSystemReceberStep] vrMapaCliente ausente — receber vazio.");
            contarInseridos(ctx, 0); return;
        }

        exec(my, "DELETE FROM lc_sistemas.receber");

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery(
                "SELECT Cliente__Codigo, Descricao, Emissao, Vencimento, Valor, Parcela_Descricao " +
                "FROM dbo.Financeiro_Conta " +
                "WHERE Pagar_Receber = 'R' AND Situacao = 'A' AND Filial__Codigo = 1 AND Tipo = 'P'");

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

            while (rs.next()) {
                long   cliCod = rs.getLong("Cliente__Codigo");
                String doc    = s(rs.getString("Descricao"));
                Date   emissao = rs.getDate("Emissao");
                Date   vencto  = rs.getDate("Vencimento");
                double valor   = clamp(rs.getDouble("Valor"));
                String parcela = s(rs.getString("Parcela_Descricao"));

                Integer idCli = mapaCli.get(cliCod);
                if (idCli == null) { ign++; continue; }
                if (valor <= 0) { ign++; continue; }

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
                    pst.setString(14, fit(doc.isEmpty() ? String.valueOf(cliCod) : doc, 20));
                    pst.setString(15, emissaoStr);
                    pst.setString(16, lancStr);
                    if (vencto != null) pst.setDate(17, vencto); else pst.setNull(17, Types.DATE);
                    pst.setString(18, fit(parcela.isEmpty() ? "1/1" : parcela, 10));
                    pst.setDouble(19, valor);
                    pst.setString(20, "");
                    pst.setString(21, "MIGRACAO VR SYSTEM: " + new Timestamp(System.currentTimeMillis()));
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[VrSystemReceberStep] cliCod=" + cliCod + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "receber cliCod=" + cliCod + " doc='" + doc + "' → " + e.getMessage());
                    err++;
                }
                if ((ins + err + ign) % 500 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo Financeiro_Conta: " + e.getMessage(), e);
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
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.receber", "rollback VrSystemReceberStep");
    }
}

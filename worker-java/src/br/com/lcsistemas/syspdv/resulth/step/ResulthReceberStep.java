package br.com.lcsistemas.syspdv.resulth.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * RESULTH DOCUREC (SITUACAO IN '1','3') → lc_sistemas.receber. Espelha o bloco RECEBER do .txt.
 * FK id_cliente via {@code mapaCliResulth} (CODCLIENTE → id); títulos sem cliente resolvido são
 * ignorados (o .txt filtra {@code id_cliente is not null}).
 * valor_original = VALORDOCTO - (VALORPAGO + VALORDESC).
 */
public class ResulthReceberStep extends ResulthStepBase {

    @Override public String getNome() { return "ReceberStep"; }

    @Override
    @SuppressWarnings("unchecked")
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.receber");

        Object m = ctx.get("mapaCliResulth");
        Map<String, Integer> mapaCli = (m instanceof Map) ? (Map<String, Integer>) m : new HashMap<>();
        String hoje = new Date(System.currentTimeMillis()).toString();

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT CODCLIENTE, TIPODOCTO, CODDOCTO, DT_EMISSAO, DT_VENCIMENTO, VALORDOCTO, VALORPAGO, " +
                "VALORDESC, NUMDOCORIG, OBSERVACAO FROM DOCUREC WHERE SITUACAO IN ('1', '3')");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.receber(id_cliente, id_empresa, id_usuario, id_cobrador, id_vendedor, " +
                "id_operador, id_pagamento, id_planocontas, id_contamovimento, id_convenio, tipo, status, " +
                "documento, n_documento, lancamento, emissao, vencimento, parcela, valor_original, valor_rec, " +
                "data_rec, juros_rec, multa_rec, retencao_rec, valor_arec, valor_desconto, agencia, conta, " +
                "conciliado, numero_cheque, numero_boleto, historico, obs) " +
                "VALUES (?,1,1,1,1,1,6,28,1,0,'FD','CA',?,?,?,?,?,'1/1',?,0,null,0,0,0,0,0,'','','','','',?,?)");

            while (rs.next()) {
                String codcliente = sCol(rs, "CODCLIENTE");
                Integer idCliente = mapaCli.get(codcliente);
                if (idCliente == null) { ign++; continue; }

                Date emissao = safeGetDate(rs, "DT_EMISSAO");
                Date vencimento = safeGetDate(rs, "DT_VENCIMENTO");
                double valorOrig = clampD(rs.getDouble("VALORDOCTO"))
                    - (clampD(rs.getDouble("VALORPAGO")) + clampD(rs.getDouble("VALORDESC")));

                String numdocorig = sCol(rs, "NUMDOCORIG");
                String documento = numdocorig.isEmpty() ? "00" : numdocorig;
                String obs = "TIPO: " + sCol(rs, "TIPODOCTO") + "\nOBS: " + sCol(rs, "OBSERVACAO");

                Timestamp lanc = emissao != null ? new Timestamp(emissao.getTime())
                                                  : new Timestamp(System.currentTimeMillis());
                try {
                    pst.setInt(1, idCliente);
                    pst.setString(2, fit(documento, 20));                 // documento
                    pst.setString(3, fit(sCol(rs, "CODDOCTO"), 15));      // n_documento
                    pst.setDate(4, emissao);                             // lancamento
                    pst.setTimestamp(5, lanc);                          // emissao
                    pst.setDate(6, vencimento);                          // vencimento
                    pst.setDouble(7, valorOrig);                        // valor_original
                    pst.setString(8, "Migracao: " + hoje);              // historico
                    pst.setString(9, obs);                              // obs
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    err++;
                    guardarAmostraErro(ctx, "receber cliente=" + codcliente + " doc=" + sCol(rs, "CODDOCTO") + " → " + e.getMessage());
                }
                if ((ins + err + ign) % 500 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo DOCUREC: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins); contarIgnorados(ctx, ign); contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.receber", "rollback ReceberStep");
    }
}

package br.com.lcsistemas.syspdv.arpa.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.Map;

/**
 * ARPA (Postgres apagar − apagar_quitadas) → lc_sistemas.pagar
 *
 * Espelha o bloco PAGAR do script: migra apenas títulos NÃO pagos (sem registro
 * em apagar_quitadas) e resolve id_fornecedor via mapaFornecedor (codigo → id).
 */
public class ArpaPagarStep extends StepBase {

    @Override public String getNome() { return "PagarStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        Map<Integer, Integer> mapaForn = ctx.getMapaFornecedor();
        if (mapaForn == null) {
            LOG.warning("[ArpaPagarStep] mapaFornecedor ausente — pagar vazio.");
            contarInseridos(ctx, 0); return;
        }

        exec(my, "DELETE FROM lc_sistemas.pagar");

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(
                "SELECT a.codigo, a.documento, a.data_emissao, a.vencimento, a.valor, a.fornecedor " +
                "FROM apagar a " +
                "LEFT JOIN apagar_quitadas q ON q.parcela = a.codigo " +
                "WHERE q.parcela IS NULL");

            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.pagar(" +
                "id_usuario, id_empresa, id_pagamento, id_planocontas, id_fornecedor, " +
                "id_contamovimento, tipo, status, documento, numero_nf, " +
                "lancamento, emissao, vencimento, parcela, " +
                "valor_original, valor, valor_desc, valor_pag, data_pag, " +
                "juros_pag, multa_pag, multa, juros, agencia, conta, " +
                "conciliado, numero_cheque, numero_boleto, historico, valor_arec, obs) " +
                "VALUES (?,?,?,?,?, ?,?,?,?,NULL, ?,?,?,?, ?,?,0.000,0.000,NULL, " +
                "        0.000,0.000,0.000,0.000,'','', NULL,'','', ?,0.000,?)");

            while (rs.next()) {
                int    cod       = rs.getInt(1);
                String documento = s(rs.getString(2));
                Date   emissao   = rs.getDate(3);
                Date   vencto    = rs.getDate(4);
                double valor     = rs.getDouble(5);
                int    codForn   = rs.getInt(6);

                Integer idForn = mapaForn.get(codForn);
                if (idForn == null) { ign++; continue; }

                String emissaoStr = (emissao != null ? emissao.toString()
                                   : new Date(System.currentTimeMillis()).toString());

                try {
                    pst.setInt(1, ID_USUARIO);
                    pst.setInt(2, ID_EMPRESA);
                    pst.setInt(3, ID_PAGAMENTO_PAGAR);
                    pst.setInt(4, ID_PLANOCONTAS_PAGAR);
                    pst.setInt(5, idForn);
                    pst.setInt(6, ID_CONTAMOV_PAGAR);
                    pst.setString(7, "FP");
                    pst.setString(8, "CA");
                    pst.setString(9, fit(documento.isEmpty() ? String.valueOf(cod) : documento, 20));
                    pst.setString(10, emissaoStr);
                    pst.setString(11, emissaoStr + " 00:00:00");
                    if (vencto != null) pst.setDate(12, vencto); else pst.setNull(12, Types.DATE);
                    pst.setString(13, "1/1");
                    pst.setDouble(14, valor);
                    pst.setDouble(15, valor);
                    pst.setString(16, "");                                  // historico
                    pst.setString(17, "SISTEMA ARPA: " + new Timestamp(System.currentTimeMillis())); // obs
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[ArpaPagarStep] apagar=" + cod + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "pagar apagar=" + cod + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err + ign) % 500 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo apagar: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.pagar", "rollback ArpaPagarStep");
    }
}

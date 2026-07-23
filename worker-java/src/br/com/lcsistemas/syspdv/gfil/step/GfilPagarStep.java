package br.com.lcsistemas.syspdv.gfil.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.Map;

/**
 * GFIL CONTASPAGAR (RESTANTE>0 e FILIAL=1) → lc_sistemas.pagar.
 * FORNECEDOR → fornecedor.id via mapaFornGfil; não mapeado é ignorado. Espelha o bloco
 * de contas a pagar do .txt (obs com DOC/REFERENCIA, limpando o caractere 'ｺ').
 */
@SuppressWarnings("unchecked")
public class GfilPagarStep extends GfilStepBase {

    @Override public String getNome() { return "PagarStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        Map<Integer, Integer> mapaForn = (Map<Integer, Integer>) ctx.get("mapaFornGfil");
        if (mapaForn == null) { LOG.warning("[GfilPagarStep] mapaFornGfil ausente — pagar vazio."); contarInseridos(ctx, 0); return; }

        exec(my, "DELETE FROM lc_sistemas.pagar");

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT FORNECEDOR, EMISSAO, VENCIMENTO, PARCELA, QTDE_PARCELAS, RESTANTE, NUMERODOCUMENTO, " +
                "REFERENCIA FROM CONTASPAGAR WHERE RESTANTE > 0 AND FILIAL = " + FILIAL_CONTAS);
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.pagar(id_fornecedor, id_usuario, id_empresa, id_pagamento, id_planocontas, " +
                "id_contamovimento, tipo, status, documento, numero_nf, lancamento, emissao, vencimento, competencia, " +
                "parcela, valor_original, valor, valor_desc, valor_pag, data_pag, juros_pag, multa_pag, multa, juros, " +
                "agencia, conta, conciliado, numero_cheque, numero_boleto, historico, valor_arec, obs) " +
                "VALUES (?, 1, 1, 46, 108, 1, 'FP', 'CA', '00', '', ?, ?, ?, null, ?, ?, ?, 0.000, 0.000, null, " +
                "0.000, 0.000, 0.000, 0.000, '', '', '', '', '', ?, 0.00, ?)");

            String hoje = new Date(System.currentTimeMillis()).toString();
            String horaNow = new Time(System.currentTimeMillis()).toString();
            String historico = "MIGRACAO: " + hoje;

            while (rs.next()) {
                int fornCod = rs.getInt("FORNECEDOR");
                Integer idForn = mapaForn.get(fornCod);
                if (idForn == null) { ign++; continue; }

                Date dEmis = safeGetDate(rs, "EMISSAO");
                Date dVen  = safeGetDate(rs, "VENCIMENTO");
                int parcela = rs.getInt("PARCELA");
                int qtde = rs.getInt("QTDE_PARCELAS");
                double restante = clampD(rs.getDouble("RESTANTE"));
                String lancamento = dEmis != null ? dEmis.toString() : hoje;
                String referencia = sCol(rs, "REFERENCIA").replace("ｺ", "");
                String obs = "DOC: " + sCol(rs, "NUMERODOCUMENTO") + "\nREFERENCIA: " + referencia;

                try {
                    pst.setInt(1, idForn);
                    pst.setString(2, lancamento);                       // lancamento
                    pst.setString(3, lancamento + " " + horaNow);       // emissao
                    if (dVen != null) pst.setDate(4, dVen); else pst.setNull(4, Types.DATE);
                    pst.setString(5, parcela + "/" + (qtde >= 1 ? qtde : 1)); // parcela
                    pst.setDouble(6, restante);                         // valor_original
                    pst.setDouble(7, restante);                         // valor
                    pst.setString(8, historico);                        // historico
                    pst.setString(9, fit(obs, 255));                    // obs
                    pst.executeUpdate(); ins++;
                } catch (SQLException e) {
                    err++; guardarAmostraErro(ctx, "pagar forn=" + fornCod + " → " + e.getMessage());
                }
                if ((ins + err + ign) % 500 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo CONTASPAGAR: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins); contarIgnorados(ctx, ign); contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.pagar", "rollback GfilPagarStep");
    }
}

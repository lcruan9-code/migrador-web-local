package br.com.lcsistemas.syspdv.lcweb.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.Map;

/**
 * LC WEB (Postgres public.pagar where status='CA') → lc_sistemas.pagar
 * id_pessoa → fornecedor.id via mapaFornecedor; não mapeado é ignorado (SCRIPT: id_fornecedor is not null).
 */
public class LcWebPagarStep extends StepBase {

    @Override public String getNome() { return "PagarStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        @SuppressWarnings("unchecked")
        Map<String, Integer> mapaForn = (Map<String, Integer>) ctx.get("mapaFornecedorLcWeb");
        if (mapaForn == null) { LOG.warning("[LcWebPagarStep] mapaFornecedor ausente — pagar vazio."); contarInseridos(ctx, 0); return; }

        exec(my, "DELETE FROM lc_sistemas.pagar");

        int ins = 0, ign = 0, err = 0;
        boolean temEmAberto = probeColumns(pg, "public.pagar").contains("VALOR_EM_ABERTO");
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(
                "SELECT id_pessoa, cod_interno, data_lancamento, data_vencimento, parcela, valor_original, " +
                (temEmAberto ? "valor_em_aberto" : "valor_original") + " AS valor_devido " +
                "FROM public.pagar WHERE status = 'CA'");
            pst = prepararInsert(my, 
                "INSERT INTO lc_sistemas.pagar(" +
                "id_usuario, id_empresa, id_pagamento, id_planocontas, id_fornecedor, id_contamovimento, " +
                "tipo, status, documento, numero_nf, lancamento, emissao, vencimento, parcela, " +
                "valor_original, valor, valor_desc, valor_pag, data_pag, juros_pag, multa_pag, multa, juros, " +
                "agencia, conta, conciliado, numero_cheque, numero_boleto, historico, valor_arec, obs) " +
                "VALUES (1, 1, 46, 108, ?, 1, 'FP', 'CA', ?, null, ?, ?, ?, ?, " +
                "?, ?, 0.000, 0.000, null, 0.000, 0.000, 0.000, 0.000, '', '', null, '', '', '', 0.000, ?)");

            String stamp = new Timestamp(System.currentTimeMillis()).toString();

            while (rs.next()) {
                String idPessoa = rs.getString("id_pessoa");
                Integer idForn = mapaForn.get(idPessoa);
                if (idForn == null) { ign++; continue; }

                String doc   = s(rs.getString("cod_interno"));
                Date   dLanc = safeGetDate(rs, "data_lancamento");
                Date   dVen  = safeGetDate(rs, "data_vencimento");
                String parc  = s(rs.getString("parcela"));
                double valor    = clamp(rs.getDouble("valor_original"));
                double devido   = clamp(rs.getDouble("valor_devido"));
                String lancStr = (dLanc != null ? dLanc.toString() : new Date(System.currentTimeMillis()).toString());

                try {
                    pst.setInt(1, idForn);
                    pst.setString(2, fit(doc, 20));               // documento
                    pst.setString(3, lancStr);                    // lancamento
                    pst.setString(4, lancStr + " 00:00:00");      // emissao
                    if (dVen != null) pst.setDate(5, dVen); else pst.setNull(5, Types.DATE);
                    pst.setString(6, parc.isEmpty() ? "1/1" : fit(parc, 10));
                    pst.setDouble(7, valor);                      // valor_original (o cheio)
                    // 'valor' e' o que se deve. Mesmo defeito do receber: titulo parcialmente
                    // pago saia com o valor cheio. Nesta base o pagar nao tem abatimento nenhum
                    // (120 titulos CA, original == em_aberto), entao aqui a mudanca e' de
                    // semantica — passa a estar certo quando aparecer um.
                    pst.setDouble(8, devido);                     // valor (saldo devedor)
                    pst.setString(9, "MIGRACAO LC WEB: " + stamp);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[LcWebPagarStep] id_pessoa=" + idPessoa + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "pagar id_pessoa=" + idPessoa + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err + ign) % 500 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo public.pagar: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins); contarIgnorados(ctx, ign); contarErros(ctx, err);
    }

    private static double clamp(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return 0;
        if (v > 99999999.9999 || v < -99999999.9999) return 0;
        return v;
    }
    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.pagar", "rollback LcWebPagarStep");
    }
}

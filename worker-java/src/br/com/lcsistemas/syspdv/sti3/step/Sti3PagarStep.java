package br.com.lcsistemas.syspdv.sti3.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.Map;

/**
 * STI3 (MySQL sti3database.cond_pagto_pagar + contas_pagar) → lc_sistemas.pagar
 *
 * <p>SCRIPT.txt (linhas 353-390): parcelas em aberto (dataPagto IS NULL) de contas a pagar
 * (codContasPagar NOT NULL) da empresa 1. Ligação: {@code cond_pagto_pagar.codContasPagar →
 * contas_pagar.codigo → contas_pagar.codFor} (= fornecedores.codigo) → mapaFornecedor.
 * Ignora registros sem fornecedor mapeado. valor = valor_original = valor - (valorPagto + desconto).
 *
 * <p>Defaults (.txt): id_pagamento=46, id_planocontas=108, id_contamovimento=1, tipo='FP',
 * status='CA', numero_nf='', historico='MIGRACAO: ...', parcela=('0'→'1/1' senão 'N/N').
 */
@SuppressWarnings("unchecked")
public class Sti3PagarStep extends StepBase {

    @Override public String getNome() { return "PagarStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my     = ctx.getDestinoConn();

        Map<String, Integer> mapaForn = (Map<String, Integer>) ctx.get("mapaFornecedorSti3");
        if (mapaForn == null) {
            LOG.warning("[Sti3PagarStep] mapaFornecedorSti3 ausente — pagar vazio.");
            contarInseridos(ctx, 0); return;
        }

        exec(my, "DELETE FROM lc_sistemas.pagar");

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT cpp.parcela, cpp.vencimento, cpp.valor, cpp.valorPagto, cpp.desconto, " +
                "cpp.competencia, cp.dataEmissao, cp.documento, cp.codFor " +
                "FROM sti3database.cond_pagto_pagar cpp " +
                "INNER JOIN sti3database.contas_pagar cp ON cp.codigo = cpp.codContasPagar " +
                "WHERE cpp.dataPagto IS NULL AND cpp.codContasPagar IS NOT NULL AND cp.codEmp = 1");

            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.pagar(" +
                "id_fornecedor, id_usuario, id_empresa, id_pagamento, id_planocontas, id_contamovimento, " +
                "tipo, status, documento, numero_nf, lancamento, emissao, vencimento, competencia, parcela, " +
                "valor_original, valor, valor_desc, valor_pag, data_pag, juros_pag, multa_pag, multa, juros, " +
                "agencia, conta, conciliado, numero_cheque, numero_boleto, historico, valor_arec, obs) " +
                "VALUES (?, 1, 1, 46, 108, 1, 'FP', 'CA', ?, '', ?, ?, ?, ?, ?, " +
                "        ?, ?, 0.000, 0.000, NULL, 0.000, 0.000, 0.000, 0.000, " +
                "        '', '', '', '', '', ?, 0.000, ?)");

            String hoje    = new Date(System.currentTimeMillis()).toString();
            String horaNow = new Time(System.currentTimeMillis()).toString();

            while (rs.next()) {
                String parcela = s(rs.getString("parcela"));
                Date   vencto  = safeGetDate(rs, "vencimento");
                double valor   = clamp(rs.getDouble("valor"));
                double valorPg = clamp(rs.getDouble("valorPagto"));
                double descto  = clamp(rs.getDouble("desconto"));
                Date   compet  = safeGetDate(rs, "competencia");
                Date   dataEm  = safeGetDate(rs, "dataEmissao");
                String docto   = s(rs.getString("documento"));
                String codFor  = s(rs.getString("codFor"));

                Integer idForn = mapaForn.get(codFor);
                if (idForn == null) { ign++; continue; }

                double valorOrig = valor - (valorPg + descto);
                String lancStr   = (dataEm != null ? dataEm.toString() : hoje);
                String emissao   = lancStr + " " + horaNow;
                String parc      = "0".equals(parcela) ? "1/1" : (parcela + "/" + parcela);
                String documento = docto.replace(".", "");
                String obs = "PAGO RS: " + fmt(valorPg) + "\nDATA: \nFORNECEDOR: " + codFor;

                try {
                    pst.setInt(1, idForn);
                    pst.setString(2, fit(documento, 20));       // documento
                    pst.setString(3, lancStr);                  // lancamento (date)
                    pst.setString(4, emissao);                  // emissao (datetime)
                    if (vencto != null) pst.setDate(5, vencto); else pst.setNull(5, Types.DATE);
                    if (compet != null) pst.setDate(6, compet); else pst.setNull(6, Types.DATE);
                    pst.setString(7, fit(parc, 6));             // parcela
                    pst.setDouble(8, valorOrig);                // valor_original
                    pst.setDouble(9, valorOrig);                // valor
                    pst.setString(10, "MIGRACAO: " + hoje);     // historico (longtext)
                    pst.setString(11, obs);                     // obs (longtext)
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[Sti3PagarStep] codFor=" + codFor + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "pagar codFor=" + codFor + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err + ign) % 500 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo cond_pagto_pagar/contas_pagar: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    private static String fmt(double v) { return String.format(java.util.Locale.US, "%.2f", v); }
    private static double clamp(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return 0;
        if (v > 99999999.9999 || v < -99999999.9999) return 0;
        return v;
    }
    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.pagar", "rollback Sti3PagarStep");
    }
}

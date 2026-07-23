package br.com.lcsistemas.syspdv.sicnet.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.Map;

/**
 * SICNET (SQL Server dbo.tabcp1) → lc_sistemas.pagar
 *
 * <p>SCRIPT.txt (linhas 224-241): só valor &gt; 0; id_fornecedor via
 * {@code fornecedor.codigo = tabcp1.lkfornec} (aqui mapaFornecedorSicnet:
 * controle→id); entrada→lancamento/emissao, vencimento, valor_original/valor←valor,
 * parcela default '1/1'; id_pagamento=46, id_planocontas=108, id_contamovimento=1,
 * tipo='FP', status='CA', documento='00', valor_arec←valor,
 * obs='Credor: .. / Doc: .. / Origem: .. / Obs: ..'. Ignora sem fornecedor mapeado.
 */
@SuppressWarnings("unchecked")
public class SicnetPagarStep extends StepBase {

    @Override public String getNome() { return "PagarStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        Map<String, Integer> mapaForn = (Map<String, Integer>) ctx.get("mapaFornecedorSicnet");
        if (mapaForn == null) {
            LOG.warning("[SicnetPagarStep] mapaFornecedorSicnet ausente — pagar vazio.");
            contarInseridos(ctx, 0); return;
        }

        exec(my, "DELETE FROM lc_sistemas.pagar");

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery(
                "SELECT CAST(lkfornec AS VARCHAR(30)) AS lkfornec, entrada, vencimento, valor, parcela, " +
                "credor, numdoc, origem, obs " +
                "FROM dbo.tabcp1 WHERE valor > 0");

            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.pagar(" +
                "id_fornecedor, id_usuario, id_empresa, id_pagamento, id_planocontas, id_contamovimento, " +
                "tipo, status, documento, numero_nf, lancamento, emissao, vencimento, competencia, parcela, " +
                "valor_original, valor, historico, valor_arec, obs) " +
                "VALUES (?, 1, 1, 46, 108, 1, 'FP', 'CA', '00', '', ?, ?, ?, NULL, ?, " +
                "?, ?, ?, ?, ?)");

            String stamp = new Timestamp(System.currentTimeMillis()).toString();

            while (rs.next()) {
                String lkforn  = s(rs.getString("lkfornec"));
                Date   entrada = safeGetDate(rs, "entrada");
                Date   vencto  = safeGetDate(rs, "vencimento");
                double valor   = clamp(rs.getDouble("valor"));
                String parcela = s(rs.getString("parcela"));
                String credor  = s(rs.getString("credor"));
                String numdoc  = s(rs.getString("numdoc"));
                String origem  = s(rs.getString("origem"));
                String obsOrig = s(rs.getString("obs"));

                Integer idForn = mapaForn.get(lkforn);
                if (idForn == null) { ign++; continue; }
                if (valor <= 0) { ign++; continue; }

                String entradaStr = (entrada != null ? entrada.toString() : new Date(System.currentTimeMillis()).toString());
                String emissaoStr = entradaStr + " " + new Time(System.currentTimeMillis()).toString();
                String parc = parcela.isEmpty() ? "1/1" : parcela;
                String obs = "Credor: " + credor + "\nDoc: " + numdoc + "\nOrigem: " + origem + "\nObs: " + obsOrig;

                try {
                    pst.setInt(1, idForn);
                    pst.setString(2, entradaStr);          // lancamento (date)
                    pst.setString(3, emissaoStr);          // emissao (datetime)
                    if (vencto != null) pst.setDate(4, vencto); else pst.setNull(4, Types.DATE);
                    pst.setString(5, fit(parc, 6));         // parcela varchar(6)
                    pst.setDouble(6, valor);                // valor_original
                    pst.setDouble(7, valor);                // valor
                    pst.setString(8, "Migracao: " + stamp); // historico (longtext)
                    pst.setDouble(9, valor);                // valor_arec
                    pst.setString(10, obs);                 // obs (longtext)
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[SicnetPagarStep] lkfornec=" + lkforn + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "pagar lkfornec=" + lkforn + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err + ign) % 500 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo tabcp1: " + e.getMessage(), e);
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
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.pagar", "rollback SicnetPagarStep");
    }
}

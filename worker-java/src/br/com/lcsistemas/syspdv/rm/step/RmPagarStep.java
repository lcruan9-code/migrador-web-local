package br.com.lcsistemas.syspdv.rm.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.Map;

/**
 * RM SISTEMAS (SQL Server dbo.tab_pagar) → lc_sistemas.pagar
 *
 * <p>SCRIPT RM: source onde statuspagar='NÃO PAGO'. id_fornecedor via codforpagar →
 * mapaFornecedorRmControle (controlefor→id do FornecedorStep). id_usuario/empresa/contamovimento=1,
 * id_pagamento=46, id_planocontas=108, tipo='FP', status='CA', documento='', numero_nf='',
 * lancamento=date(dataemissaopagar), emissao=date+hora, vencimento=date(vencimentopagar),
 * competencia=null, parcela (regra de comprimento), valor_original=valor=valordividapagar,
 * obs=concat(DOC/VALOR TITULO...), historico='MIGRACAO RM SISTEMAS: now()'.
 * Pula linha se id_fornecedor não resolver.
 *
 * <p>Filtro de status via LIKE 'N%PAGO' + normalização em Java (acentuação de 'NÃO PAGO').
 */
@SuppressWarnings("unchecked")
public class RmPagarStep extends StepBase {

    @Override public String getNome() { return "PagarStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        Map<String, Integer> mapaForn = (Map<String, Integer>) ctx.get("mapaFornecedorRmControle");
        if (mapaForn == null) {
            LOG.warning("[RmPagarStep] mapaFornecedorRmControle ausente — pagar vazio.");
            contarInseridos(ctx, 0); return;
        }

        exec(my, "DELETE FROM lc_sistemas.pagar");

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery(
                "SELECT CAST(codforpagar AS VARCHAR(30)) AS codfor, statuspagar, " +
                "dataemissaopagar, vencimentopagar, CAST(parcelapagar AS VARCHAR(20)) AS parcela, " +
                "valordividapagar " +
                "FROM dbo.tab_pagar WHERE statuspagar LIKE 'N%PAGO'");

            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.pagar(" +
                "id_fornecedor, id_usuario, id_empresa, id_pagamento, id_planocontas, id_contamovimento, " +
                "tipo, status, documento, numero_nf, lancamento, emissao, vencimento, competencia, parcela, " +
                "valor_original, valor, obs, historico) " +
                "VALUES (?,?,?,?,?,?, ?,?,?,?, ?,?,?,NULL,?, ?,?,?,?)");

            String stamp = new Timestamp(System.currentTimeMillis()).toString();

            while (rs.next()) {
                if (!RmReceberStep.isNaoPago(rs.getString("statuspagar"))) { ign++; continue; }
                String codfor = s(rs.getString("codfor"));
                Integer idForn = mapaForn.get(codfor);
                if (idForn == null) { ign++; continue; }

                Date emissao = safeGetDate(rs, "dataemissaopagar");
                Date vencto  = safeGetDate(rs, "vencimentopagar");
                String parcelaRaw = s(rs.getString("parcela"));
                double valorDivida = clamp(numBR(rs, "valordividapagar"));

                String emiStr = (emissao != null ? emissao.toString()
                    : new Date(System.currentTimeMillis()).toString());
                String emiDatetime = emiStr + " " + new Time(System.currentTimeMillis()).toString();
                String parcela = RmReceberStep.montarParcela(parcelaRaw);
                String obs = "VALOR TITULO:  " + valorDivida;

                try {
                    pst.setInt(1, idForn);
                    pst.setInt(2, ID_USUARIO);
                    pst.setInt(3, ID_EMPRESA);
                    pst.setInt(4, ID_PAGAMENTO_PAGAR);    // 46
                    pst.setInt(5, ID_PLANOCONTAS_PAGAR);  // 108
                    pst.setInt(6, ID_CONTAMOV_PAGAR);     // 1
                    pst.setString(7, "FP");
                    pst.setString(8, "CA");
                    pst.setString(9, "");
                    pst.setString(10, "");
                    pst.setString(11, emiStr);            // lancamento (date)
                    pst.setString(12, emiDatetime);       // emissao (datetime)
                    if (vencto != null) pst.setDate(13, vencto); else pst.setNull(13, Types.DATE);
                    pst.setString(14, fit(parcela, 6));
                    pst.setDouble(15, valorDivida);       // valor_original
                    pst.setDouble(16, valorDivida);       // valor
                    pst.setString(17, obs);
                    pst.setString(18, "MIGRACAO RM SISTEMAS: " + stamp);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[RmPagarStep] codfor=" + codfor + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "pagar codfor=" + codfor + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err + ign) % 500 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo tab_pagar: " + e.getMessage(), e);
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
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.pagar", "rollback RmPagarStep");
    }
}

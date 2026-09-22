package br.com.lcsistemas.syspdv.cmm.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.Map;

/**
 * CMM SISTEMAS (SQL Server dbo.ContasPagar) → lc_sistemas.pagar
 *
 * <p>SCRIPT: source onde {@code Situacao='A'}. id_fornecedor via CodFor → mapaFornecedorCmm
 * (pula a linha se não casar — o fornecedor mora em Clientes/CadFor=1, indexado por CodCli).
 * id_pagamento=46, id_planocontas=108, id_contamovimento=1 (iguais às constantes padrão do
 * worker). documento=IF(Documento IS NULL,'00',TRIM(0 à esquerda de Documento)); numero_nf=
 * IF(NumNota IS NULL,'00',NumNota); parcela='1/1' fixo. <b>valor_original = valor =
 * Valor − ValorPago</b> (saldo em aberto).
 */
@SuppressWarnings("unchecked")
public class CmmPagarStep extends StepBase {

    @Override public String getNome() { return "PagarStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        Map<String, Integer> mapaForn = (Map<String, Integer>) ctx.get("mapaFornecedorCmm");
        if (mapaForn == null) {
            LOG.warning("[CmmPagarStep] mapaFornecedorCmm ausente — pagar vazio.");
            contarInseridos(ctx, 0); return;
        }

        exec(my, "DELETE FROM lc_sistemas.pagar");

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery(
                "SELECT CodFor, Documento, NumNota, DataEmissao, DataVencimento, Valor, ValorPago, " +
                "Descricao " +
                "FROM dbo.ContasPagar WHERE Situacao = 'A'");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.pagar(" +
                "id_fornecedor, id_usuario, id_empresa, id_pagamento, id_planocontas, id_contamovimento, " +
                "tipo, status, documento, numero_nf, lancamento, emissao, vencimento, competencia, parcela, " +
                "valor_original, valor, obs, historico) " +
                "VALUES (?,?,?,?,?,?, ?,?,?,?, ?,?,?,NULL,?, ?,?,?,?)");

            String stamp = new Timestamp(System.currentTimeMillis()).toString();

            while (rs.next()) {
                String codFor = s(rs.getString("CodFor"));
                Integer idForn = mapaForn.get(codFor);
                if (idForn == null) { ign++; continue; }

                String documentoRaw = rs.getString("Documento");
                String numNotaRaw = rs.getString("NumNota");
                Date emissao = safeGetDate(rs, "DataEmissao");
                Date vencto  = safeGetDate(rs, "DataVencimento");
                double valor      = clamp(numBR(rs, "Valor"));
                double valorPago  = clamp(numBR(rs, "ValorPago"));
                String descricao  = s(rs.getString("Descricao"));

                String documento = documentoRaw == null ? "00" : trimLeadingZeros(documentoRaw.trim());
                String numeroNf  = (numNotaRaw == null || numNotaRaw.trim().isEmpty()) ? "00" : numNotaRaw.trim();

                String emiStr = (emissao != null ? emissao.toString()
                    : new Date(System.currentTimeMillis()).toString());
                String emiDatetime = emiStr + " " + new Time(System.currentTimeMillis()).toString();
                double valorOriginal = valor - valorPago;
                String obs = "DESCRICAO: " + descricao;

                try {
                    int i = 1;
                    pst.setInt(i++, idForn);
                    pst.setInt(i++, ID_USUARIO);
                    pst.setInt(i++, ID_EMPRESA);
                    pst.setInt(i++, ID_PAGAMENTO_PAGAR);
                    pst.setInt(i++, ID_PLANOCONTAS_PAGAR);
                    pst.setInt(i++, ID_CONTAMOV_PAGAR);
                    pst.setString(i++, "FP");
                    pst.setString(i++, "CA");
                    pst.setString(i++, fit(documento, 30));
                    pst.setString(i++, fit(numeroNf, 15));
                    pst.setString(i++, emiStr);
                    pst.setString(i++, emiDatetime);
                    if (vencto != null) pst.setDate(i++, vencto); else pst.setNull(i++, Types.DATE);
                    pst.setString(i++, "1/1");
                    pst.setDouble(i++, valorOriginal);
                    pst.setDouble(i++, valorOriginal);
                    pst.setString(i++, obs);
                    pst.setString(i++, "MIGRACAO CMM SISTEMAS: " + stamp);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[CmmPagarStep] CodFor=" + codFor + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "pagar CodFor=" + codFor + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err + ign) % 500 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo ContasPagar: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** Equivalente a TRIM(LEADING 0 FROM v) do MySQL. */
    private static String trimLeadingZeros(String v) {
        if (v == null) return "";
        int i = 0;
        while (i < v.length() - 1 && v.charAt(i) == '0') i++;
        return v.substring(i);
    }

    private static double clamp(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return 0;
        if (v > 99999999.9999 || v < -99999999.9999) return 0;
        return v;
    }
    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.pagar", "rollback CmmPagarStep");
    }
}

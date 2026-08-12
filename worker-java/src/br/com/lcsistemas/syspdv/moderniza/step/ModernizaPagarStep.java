package br.com.lcsistemas.syspdv.moderniza.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.Map;

/**
 * MODERNIZA (SQL Server dbo.documento_pagar WHERE data_quitacao IS NULL) → lc_sistemas.pagar
 *
 * <p>SCRIPT MODERNIZA (linhas 278-297 do .txt): "em aberto" = {@code data_quitacao IS NULL}.
 * id_fornecedor via {@code id_entidade} → {@link ModernizaFornecedorStep} — mas aqui o
 * .txt junta por NOME (linhas 285-289: {@code f.nome = fantasiaEfetiva de e}), não por
 * código, ao contrário do {@link ModernizaProdutoStep} — por isso usa
 * ctx["mapaFornecedorModernizaNome"]. id_usuario/id_empresa/id_contamovimento=1,
 * id_pagamento=46 (ID_PAGAMENTO_PAGAR), id_planocontas=108 (ID_PLANOCONTAS_PAGAR)
 * — MODERNIZA usa as MESMAS constantes padrão do worker. tipo='FP', status='CA',
 * documento='00', numero_nf='', competencia=null, parcela='1/1' fixo,
 * valor_original=valor=saldo (mesmo valor duplicado, conforme .txt), valor_arec=saldo,
 * historico="Migracao: <now>", obs="Doc: <numero_documento_pagar>\nObs: <observacao>".
 * Pula linha se id_fornecedor não resolver.
 */
@SuppressWarnings("unchecked")
public class ModernizaPagarStep extends StepBase {

    @Override public String getNome() { return "PagarStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        Map<String, Integer> mapaForn = (Map<String, Integer>) ctx.get("mapaFornecedorModernizaNome");
        if (mapaForn == null) {
            LOG.warning("[ModernizaPagarStep] mapaFornecedorModernizaNome ausente — pagar vazio.");
            contarInseridos(ctx, 0); return;
        }

        exec(my, "DELETE FROM lc_sistemas.pagar");

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery(
                "SELECT dp.id_entidade, e.tipo_entidade, e.nome, pj.nome_fantasia AS fantasia, " +
                "dp.data_emissao, dp.data_vencimento, CAST(dp.saldo AS VARCHAR(30)) AS saldo, " +
                "CAST(dp.numero_documento_pagar AS VARCHAR(30)) AS numero_documento_pagar, " +
                "dp.observacao " +
                "FROM dbo.documento_pagar dp " +
                "INNER JOIN dbo.entidade e ON e.id_entidade = dp.id_entidade " +
                "LEFT JOIN dbo.pessoa_juridica pj ON pj.id_entidade = e.id_entidade " +
                "WHERE dp.data_quitacao IS NULL AND e.flag_fornecedor = 1");

            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.pagar(" +
                "id_fornecedor, id_usuario, id_empresa, id_pagamento, id_planocontas, id_contamovimento, " +
                "tipo, status, documento, numero_nf, lancamento, emissao, vencimento, competencia, parcela, " +
                "valor_original, valor, obs, historico, valor_arec) " +
                "VALUES (?,?,?,?,?,?, ?,?,?,?, ?,?,?,NULL,?, ?,?,?,?,?)");

            String stamp = new Timestamp(System.currentTimeMillis()).toString();

            while (rs.next()) {
                int idEntidade = rs.getInt("id_entidade");
                int tipoEntidade = rs.getInt("tipo_entidade");
                String nomeR = s(rs.getString("nome"));
                String fantasia = rs.getString("fantasia");
                String fantasiaEfetiva = (fantasia == null || fantasia.trim().isEmpty()) ? nomeR : fantasia.trim();
                String nomeFornecedor = (tipoEntidade == 2) ? nomeR : fantasiaEfetiva;

                Integer idForn = mapaForn.get(nomeFornecedor.toUpperCase().trim());
                if (idForn == null) { ign++; continue; }

                Date emissao = safeGetDate(rs, "data_emissao");
                Date vencto  = safeGetDate(rs, "data_vencimento");
                double saldo = clamp(numBR(rs, "saldo"));
                String numeroDoc = s(rs.getString("numero_documento_pagar"));
                String obsOrigem = s(rs.getString("observacao"));

                String emiStr = emissao != null ? emissao.toString() : new Date(System.currentTimeMillis()).toString();
                String emiDatetime = emiStr + " " + new Time(System.currentTimeMillis()).toString();
                String obs = "Doc: " + numeroDoc + "\nObs: " + obsOrigem;

                try {
                    pst.setInt(1, idForn);
                    pst.setInt(2, ID_USUARIO);
                    pst.setInt(3, ID_EMPRESA);
                    pst.setInt(4, ID_PAGAMENTO_PAGAR);    // 46
                    pst.setInt(5, ID_PLANOCONTAS_PAGAR);  // 108
                    pst.setInt(6, ID_CONTAMOV_PAGAR);     // 1
                    pst.setString(7, "FP");
                    pst.setString(8, "CA");
                    pst.setString(9, "00");
                    pst.setString(10, "");
                    pst.setString(11, emiStr);            // lancamento (date)
                    pst.setString(12, emiDatetime);       // emissao (datetime)
                    if (vencto != null) pst.setDate(13, vencto); else pst.setNull(13, Types.DATE);
                    pst.setString(14, "1/1");
                    pst.setDouble(15, saldo);             // valor_original
                    pst.setDouble(16, saldo);             // valor
                    pst.setString(17, obs);
                    pst.setString(18, "Migracao: " + stamp);
                    pst.setDouble(19, saldo);             // valor_arec
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[ModernizaPagarStep] id_entidade=" + idEntidade + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "pagar id_entidade=" + idEntidade + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err + ign) % 500 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo dbo.documento_pagar: " + e.getMessage(), e);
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
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.pagar", "rollback ModernizaPagarStep");
    }
}

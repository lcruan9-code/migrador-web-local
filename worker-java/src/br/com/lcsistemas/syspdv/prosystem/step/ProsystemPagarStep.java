package br.com.lcsistemas.syspdv.prosystem.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.Map;

/**
 * PROSYSTEM (MySQL prosystem.financeiro WHERE tipo_pagto='') → lc_sistemas.pagar
 *
 * <p>1 - SCRIPT.txt (linhas 382-399): parcelas em aberto ({@code tipo_pagto = ''}) da
 * empresa (fornecedor) ligada por {@code financeiro.empresa = empresa.codigo}. Registros
 * sem fornecedor mapeado são ignorados (o .txt faz o mesmo — {@code id_fornecedor is not
 * null}). Defaults fixos: id_pagamento=46, id_planocontas=108, id_contamovimento=1,
 * tipo='FP', status='CA', parcela='1/1'.
 */
@SuppressWarnings("unchecked")
public class ProsystemPagarStep extends StepBase {

    @Override public String getNome() { return "PagarStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my     = ctx.getDestinoConn();

        Map<Integer, Integer> mapaForn = (Map<Integer, Integer>) ctx.get("mapaFornecedorProsystem");
        if (mapaForn == null) {
            LOG.warning("[ProsystemPagarStep] mapaFornecedorProsystem ausente — pagar vazio.");
            contarInseridos(ctx, 0); return;
        }

        exec(my, "DELETE FROM lc_sistemas.pagar");

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT empresa, documento, data, vencimento, valor FROM prosystem.financeiro " +
                "WHERE tipo_pagto = ''");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.pagar(" +
                "id_usuario, id_empresa, id_pagamento, id_planocontas, id_fornecedor, " +
                "id_contamovimento, tipo, status, documento, numero_nf, lancamento, emissao, " +
                "vencimento, parcela, valor_original, valor, valor_desc, valor_pag, data_pag, " +
                "juros_pag, multa_pag, multa, juros, agencia, conta, conciliado, numero_cheque, " +
                "numero_boleto, historico, valor_arec, obs) " +
                "VALUES (1,1,46,108,?,1,'FP','CA',?,NULL,?,?,?,'1/1', " +
                "        ?,?,0.000,0.000,NULL,0.000,0.000,0.000,0.000,'','','','','', '',0.000,?)");

            String hoje = new Date(System.currentTimeMillis()).toString();

            while (rs.next()) {
                Integer codEmpresaObj = toIntOrNull(rs.getString("empresa"));
                int    codEmpresa = codEmpresaObj != null ? codEmpresaObj : 0;
                String documento  = s(rs.getString("documento"));
                Date   dataLanc   = safeGetDate(rs, "data");
                Date   vencto     = safeGetDate(rs, "vencimento");
                double valor      = numBR(rs, "valor");

                Integer idForn = mapaForn.get(codEmpresa);
                if (idForn == null) { ign++; continue; }

                String lancStr = dataLanc != null ? dataLanc.toString() : hoje;
                String emissao = lancStr + " 00:00:00";

                try {
                    pst.setInt(1, idForn);
                    pst.setString(2, fit(documento, 20));
                    pst.setString(3, lancStr);
                    pst.setString(4, emissao);
                    if (vencto != null) pst.setDate(5, vencto); else pst.setNull(5, Types.DATE);
                    pst.setDouble(6, valor);   // valor_original
                    pst.setDouble(7, valor);   // valor
                    pst.setString(8, "MIGRACAO PROSYSTEM: " + hoje);   // obs
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[ProsystemPagarStep] empresa=" + codEmpresa + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "pagar empresa=" + codEmpresa + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err + ign) % 500 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo financeiro: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.pagar", "rollback ProsystemPagarStep");
    }
}

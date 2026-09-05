package br.com.lcsistemas.syspdv.galago.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.Map;

/**
 * GALAGO PAGAR (DTPAGTO IS NULL AND SITUACAO='EM ABERTO' AND FORNECEDOR&gt;0) → lc_sistemas.pagar.
 * Espelha o bloco PAGAR do .txt.
 *
 * <p>FK id_fornecedor: PAGAR.FORNECEDOR (int) é o mesmo código de FORNECED.CODIGO — resolvido
 * via {@link MigracaoContext#getMapaFornecedor()} (populado pelo {@link GalagoFornecedorStep}).
 * Título sem fornecedor resolvido é IGNORADO (o .txt filtra {@code id_fornecedor is not null}).
 */
public class GalagoPagarStep extends GalagoStepBase {

    @Override public String getNome() { return "PagarStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.pagar");

        Map<Integer, Integer> mapaForn = ctx.getMapaFornecedor();

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT FORNECEDOR, NCOMPRA, LANCAMENTO, VENCIMENTO, VALOR " +
                "FROM PAGAR WHERE DTPAGTO IS NULL AND UPPER(TRIM(SITUACAO)) = 'EM ABERTO' AND FORNECEDOR > 0");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.pagar(id_fornecedor, id_usuario, id_empresa, id_pagamento, " +
                "id_planocontas, id_contamovimento, tipo, status, documento, numero_nf, lancamento, emissao, " +
                "vencimento, parcela, valor_original, valor, historico, obs) " +
                "VALUES (?,1,1,46,108,1,'FP','CA','00',?,?,?,?,'1/1',?,?,null,'MIGRACAO GALAGO')");

            while (rs.next()) {
                Integer fornecedorCod = toIntOrNull(sCol(rs, "FORNECEDOR"));
                Integer idFornecedor = (fornecedorCod != null) ? mapaForn.get(fornecedorCod) : null;
                if (idFornecedor == null) { ign++; continue; } // .txt: id_fornecedor is not null

                Date lancamento = safeGetDate(rs, "LANCAMENTO");
                Date vencimento = safeGetDate(rs, "VENCIMENTO");
                Timestamp emissao = lancamento != null
                    ? new Timestamp(lancamento.getTime() + 23L * 3600_000 + 59L * 60_000 + 59_000) // 23:59:59
                    : new Timestamp(System.currentTimeMillis());
                double valor = clampD(numBR(rs, "VALOR"));

                try {
                    pst.setInt(1, idFornecedor);
                    pst.setString(2, fit(sCol(rs, "NCOMPRA"), 12));  // numero_nf
                    pst.setDate(3, lancamento);                       // lancamento
                    pst.setTimestamp(4, emissao);                     // emissao (data 23:59:59)
                    pst.setDate(5, vencimento);                       // vencimento
                    pst.setDouble(6, valor);                          // valor_original
                    pst.setDouble(7, valor);                          // valor
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    err++;
                    guardarAmostraErro(ctx, "pagar fornecedor=" + fornecedorCod + " → " + e.getMessage());
                }
                if ((ins + err + ign) % 500 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo PAGAR: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins); contarIgnorados(ctx, ign); contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.pagar", "rollback PagarStep");
    }
}

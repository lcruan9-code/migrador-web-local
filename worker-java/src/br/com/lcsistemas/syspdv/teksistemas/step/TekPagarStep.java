package br.com.lcsistemas.syspdv.teksistemas.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Map;

/**
 * TEK Sistemas ({@code CONTASPAGAR}) &rarr; {@code lc_sistemas.pagar} (títulos EM ABERTO).
 *
 * <p>Mesma regra do {@link TekReceberStep}: em aberto é o que não tem data de pagamento, e o
 * {@code STATUS='C'} (cancelado) fica de fora.
 *
 * <p><b>A loja não usa o contas a pagar.</b> Na base de referência a tabela inteira tem
 * <b>uma linha</b>: R$ 538,34 da NESTLE BRASIL, vencida em 15/08/2024, sem baixa. O step traz
 * essa, e traria as outras se existissem.
 *
 * <p>Sem fornecedor no cadastro o título fica de fora — o LC não tem a quem cobrar.
 */
public class TekPagarStep extends StepBase {

    /** O {@code STATUS} de cancelado, na origem. */
    private static final String STATUS_CANCELADO = "C";

    @Override public String getNome() { return "PagarStep"; }

    @SuppressWarnings("unchecked")
    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.pagar");
        execIgnore(my, "ALTER TABLE lc_sistemas.pagar AUTO_INCREMENT = 1", "reset AI pagar");

        Object o = ctx.get(TekUtil.MAPA_FORNECEDOR);
        Map<String, Integer> mapaForn = o instanceof Map ? (Map<String, Integer>) o : null;
        if (mapaForn == null || mapaForn.isEmpty()) {
            LOG.info("[TekPagarStep] nenhum fornecedor no cadastro — pagar fica vazio.");
            contarInseridos(ctx, 0);
            return;
        }

        String hoje = new Date(System.currentTimeMillis()).toString();
        int ins = 0, ign = 0, err = 0, semDono = 0;
        PreparedStatement pst = null;
        Statement st = null; ResultSet rs = null;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.pagar(id_fornecedor, id_usuario, id_empresa, "
                + "id_pagamento, id_planocontas, id_contamovimento, tipo, status, documento, "
                + "numero_nf, lancamento, emissao, vencimento, competencia, parcela, "
                + "valor_original, valor, valor_desc, valor_pag, data_pag, juros_pag, multa_pag, "
                + "multa, juros, agencia, conta, conciliado, numero_cheque, numero_boleto, "
                + "historico, valor_arec, obs) "
                + "VALUES (?, " + ID_USUARIO + ", " + ID_EMPRESA + ", " + ID_PAGAMENTO_PAGAR + ", "
                + ID_PLANOCONTAS_PAGAR + ", " + ID_CONTAMOV_PAGAR + ", 'FP', 'CA', '00', ?, "
                + "?,?,?,?,'1/1', ?,?,?,0.000,NULL,0.000,0.000, 0.000,0.000, "
                + "'','','','','', ?,0.000,?)");

            st = ctx.getOrigemConn().createStatement();
            rs = st.executeQuery(
                "SELECT PRK, FRK_FORNECEDOR, DATALANCAMENTO, DATAVENCIMENTO, VALOR, DESCONTO, "
              + "DOCUMENTO, STATUS FROM CONTASPAGAR "
              + "WHERE DATAPAGAMENTO IS NULL ORDER BY DATAVENCIMENTO");

            while (rs.next()) {
                if (STATUS_CANCELADO.equalsIgnoreCase(TekUtil.txt(rs, "STATUS"))) { ign++; continue; }
                double valor = TekUtil.num(rs, "VALOR");
                if (valor <= 0) { ign++; continue; }

                String codigo = TekUtil.txt(rs, "FRK_FORNECEDOR");
                Integer idForn = codigo.isEmpty() ? null : mapaForn.get(codigo);
                if (idForn == null) { semDono++; ign++; continue; }

                String emissao = TekUtil.data(rs, "DATALANCAMENTO");
                if (emissao == null) emissao = hoje;
                String vencimento = TekUtil.data(rs, "DATAVENCIMENTO");
                if (vencimento == null) vencimento = emissao;
                String documento = TekUtil.txt(rs, "DOCUMENTO");
                if (documento.isEmpty()) documento = TekUtil.txt(rs, "PRK");

                try {
                    pst.setInt(1, idForn.intValue());
                    pst.setString(2, fit(documento, 15));
                    pst.setString(3, emissao);
                    pst.setString(4, emissao);
                    pst.setString(5, vencimento);
                    pst.setString(6, vencimento);
                    pst.setDouble(7, valor);
                    pst.setDouble(8, valor);
                    pst.setDouble(9, TekUtil.num(rs, "DESCONTO"));
                    pst.setString(10, fit("DOCUMENTO " + documento, 100));
                    pst.setString(11, "MIGRADO DO SISTEMA TEK SISTEMAS: " + hoje);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "pagar titulo=" + TekUtil.txt(rs, "PRK")
                        + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro gravando pagar: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        if (semDono > 0) {
            LOG.info("[TekPagarStep] " + semDono + " titulo(s) sem fornecedor no cadastro do LC.");
        }
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.pagar", "rollback pagar");
    }
}

package br.com.lcsistemas.syspdv.solucaomendes.step;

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
 * SOLUÇÃO MENDES ({@code CONTAS} do fornecedor) &rarr; {@code lc_sistemas.pagar}
 * (títulos EM ABERTO).
 *
 * <p>Mesma tabela do contas a receber, outro tipo de dono (ver {@link SmReceberStep}): título
 * de quem é {@code CLI_TIPO = '2'} é dívida da loja.
 *
 * <p><b>Como o receber, não foi conferido contra dado de cliente</b> — a {@code CONTAS} da base
 * de referência está vazia. Vale como norte para a próxima migração do SOLUÇÃO MENDES.
 */
public class SmPagarStep extends StepBase {

    @Override public String getNome() { return "PagarStep"; }

    @SuppressWarnings("unchecked")
    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.pagar");
        execIgnore(my, "ALTER TABLE lc_sistemas.pagar AUTO_INCREMENT = 1", "reset AI pagar");

        Object o = ctx.get(SmUtil.MAPA_FORNECEDOR);
        Map<String, Integer> mapaFor = o instanceof Map ? (Map<String, Integer>) o : null;
        if (mapaFor == null || mapaFor.isEmpty()) {
            LOG.info("[SmPagarStep] nenhum fornecedor no cadastro — pagar fica vazio.");
            contarInseridos(ctx, 0);
            return;
        }

        String hoje = new Date(System.currentTimeMillis()).toString();
        int ins = 0, ign = 0, err = 0;
        PreparedStatement pst = null;
        Statement st = null; ResultSet rs = null;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.pagar(id_fornecedor, id_empresa, id_usuario, "
                + "id_pagamento, id_planocontas, id_contamovimento, tipo, status, documento, "
                + "numero_nf, lancamento, emissao, vencimento, competencia, parcela, "
                + "valor_original, valor, valor_arec, numero_cheque, historico, obs) "
                + "VALUES (?, " + ID_EMPRESA + ", " + ID_USUARIO + ", " + ID_PAGAMENTO_PAGAR + ", "
                + ID_PLANOCONTAS_PAGAR + ", " + ID_CONTAMOV_PAGAR + ", 'FP', 'CA', '00', "
                + "?,?,?,?, NULL, ?,?,?,?,?,?,?)");

            st = ctx.getOrigemConn().createStatement();
            rs = st.executeQuery(SmContas.CONSULTA + " AND c.CLI_TIPO = '"
                               + SmUtil.TIPO_FORNECEDOR + "'");

            while (rs.next()) {
                double saldo = SmContas.saldo(rs);
                if (saldo <= 0) { ign++; continue; }

                String codigo = SmUtil.txt(rs, "CLI_CODIGO");
                Integer idFornecedor = codigo.isEmpty() ? null : mapaFor.get(codigo);
                if (idFornecedor == null) {
                    guardarAmostraErro(ctx, "pagar sem fornecedor no cadastro (doc="
                        + SmUtil.txt(rs, "CON_DOCUMENTO") + ", nome="
                        + SmUtil.txt(rs, "CLIENTE") + ")");
                    ign++; continue;
                }

                String emissao = SmUtil.data(rs, "CON_LANCTO");
                if (emissao == null) emissao = hoje;
                String vencimento = SmUtil.data(rs, "CON_VENCTO");
                if (vencimento == null) vencimento = emissao;

                try {
                    pst.setInt(1, idFornecedor.intValue());
                    pst.setString(2, fit(SmUtil.txt(rs, "CON_DOCUMENTO"), 15));
                    pst.setString(3, emissao);
                    pst.setString(4, emissao + " 00:00:00");
                    pst.setString(5, vencimento);
                    pst.setString(6, fit(SmContas.parcela(rs), 6));
                    pst.setDouble(7, saldo);
                    pst.setDouble(8, saldo);
                    pst.setDouble(9, saldo);
                    pst.setString(10, fit(SmUtil.txt(rs, "CHEQUE"), 20));
                    pst.setString(11, fit(SmContas.historico(rs), 100));
                    pst.setString(12, "MIGRADO DO SISTEMA SOLUCAO MENDES: " + hoje);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "pagar " + SmUtil.txt(rs, "CON_DOCUMENTO")
                        + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ex) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro gravando pagar: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.pagar", "rollback pagar");
    }
}

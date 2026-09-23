package br.com.lcsistemas.syspdv.sgf.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Map;

/**
 * SGF ({@code PAGAR}) → {@code lc_sistemas.pagar}.
 *
 * <p>Migra o que não está baixado ({@code BAIXA &lt;&gt; 'S'}) e não foi inativado
 * ({@code INATIVA &lt;&gt; 'S'}), com fornecedor correspondente. O valor é o que <b>falta
 * pagar</b>: {@code VALOR - VALORPAGO - DESCONTO}.
 *
 * <p><b>Aviso honesto:</b> na base de referência a tabela {@code PAGAR} está <b>vazia</b> (0
 * linhas), então estas regras vieram da estrutura das colunas e do que o script SERVSIC faz no
 * contas a pagar dele — não puderam ser conferidas contra dado real. O step avisa no log quando
 * a tabela vem vazia.
 */
public class SgfPagarStep extends StepBase {

    private static final int ID_PAGAMENTO_SGF   = 46;
    private static final int ID_PLANOCONTAS_SGF = 108;
    private static final int ID_CONTAMOV_SGF    = 1;

    @Override public String getNome() { return "PagarStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.pagar");
        execIgnore(my, "ALTER TABLE lc_sistemas.pagar AUTO_INCREMENT = 1", "reset AI pagar");

        Map<String, Integer> mapaFornecedor = SgfReceberStep.mapaTexto(ctx, SgfFornecedorStep.CHAVE_MAPA);
        String historico = "Migracao: " + SgfUtil.hoje();

        int ins = 0, ign = 0, err = 0, lidos = 0, semFornecedor = 0, semSaldo = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT LKFORNEC, DOCUMENTO, NOTAFISCAL, VALOR, VALORPAGO, DESCONTO, VENCIMENTO, "
                + "DATAPAG, HISTORICO FROM PAGAR WHERE BAIXA <> 'S' AND COALESCE(INATIVA, 'N') <> 'S'");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.pagar("
                + "id_fornecedor, id_usuario, id_empresa, id_pagamento, id_planocontas, "
                + "id_contamovimento, tipo, status, documento, numero_nf, lancamento, emissao, "
                + "vencimento, competencia, parcela, valor_original, valor, valor_desc, valor_pag, "
                + "data_pag, juros_pag, multa_pag, multa, juros, agencia, conta, conciliado, "
                + "numero_cheque, numero_boleto, historico, valor_arec, obs) "
                + "VALUES (?, " + ID_USUARIO + ", " + ID_EMPRESA + ", " + ID_PAGAMENTO_SGF + ", "
                + ID_PLANOCONTAS_SGF + ", " + ID_CONTAMOV_SGF + ", "
                + "'FP', 'CA', ?, ?, ?, ?, ?, NULL, '1/1', ?, ?, 0.000, 0.000, NULL, "
                + "0.000, 0.000, 0.000, 0.000, '', '', '', '', '', ?, 0.000, ?)");

            while (rs.next()) {
                lidos++;
                String chave = SgfUtil.chave(rs.getString("LKFORNEC"));
                Integer idFornecedor = chave.isEmpty() ? null : mapaFornecedor.get(chave);
                if (idFornecedor == null) { semFornecedor++; ign++; continue; }

                double saldo = numBR(rs, "VALOR") - numBR(rs, "VALORPAGO") - numBR(rs, "DESCONTO");
                if (saldo <= 0) { semSaldo++; ign++; continue; }

                String documento = SgfUtil.txt(rs.getString("DOCUMENTO"));
                String vencimento = SgfUtil.data(rs, "VENCIMENTO");

                try {
                    pst.setInt(1, idFornecedor.intValue());
                    pst.setString(2, fit(documento.isEmpty() ? "00" : documento, 20));
                    pst.setString(3, fit(SgfUtil.txt(rs.getString("NOTAFISCAL")), 12));
                    pst.setString(4, vencimento);
                    pst.setString(5, vencimento == null ? SgfUtil.agora()
                                                        : vencimento + " " + SgfUtil.horaAgora());
                    pst.setString(6, vencimento);
                    pst.setDouble(7, saldo);
                    pst.setDouble(8, saldo);
                    pst.setString(9, historico);
                    pst.setString(10, "Historico: " + SgfUtil.txt(rs.getString("HISTORICO")));
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[SgfPagarStep] fornecedor=" + chave + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "pagar fornecedor=" + chave + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo PAGAR: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        if (lidos == 0) {
            LOG.warning("[SgfPagarStep] A tabela PAGAR nao tem titulos em aberto nesta base — "
                + "contas a pagar fica vazio (nao e' erro).");
        }
        if (semFornecedor > 0) {
            LOG.warning("[SgfPagarStep] " + semFornecedor
                + " titulo(s) sem fornecedor correspondente — nao migrados.");
        }
        if (semSaldo > 0) {
            LOG.info("[SgfPagarStep] " + semSaldo + " titulo(s) ja' quitados (saldo <= 0) — ignorados.");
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

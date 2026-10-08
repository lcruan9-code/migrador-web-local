package br.com.lcsistemas.syspdv.hera.step;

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
 * HERA ({@code contaspagar}) &rarr; {@code lc_sistemas.pagar} (títulos EM ABERTO).
 *
 * <p>SCRIPT: em aberto aqui é {@code dataPagamento IS NULL} — diferente do receber, que olha o
 * saldo. É o critério do script, e bate com a origem: nos 221 títulos em aberto da base de
 * referência o {@code valorRestante} é igual ao {@code valor} (R$ 213.886,53), ou seja nenhum
 * deles tem pagamento parcial.
 *
 * <p>A ligação é pelo {@code ID_FORNECEDOR}, que o {@link HeraFornecedorStep} mapeou. Título de
 * fornecedor que não entrou no cadastro é ignorado com amostra de erro.
 *
 * <p>{@code documento = '00'}: o campo guarda o id da entrada no LC, e entrada não é migrada.
 */
public class HeraPagarStep extends StepBase {

    @Override public String getNome() { return "PagarStep"; }

    @SuppressWarnings("unchecked")
    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection or = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.pagar");
        execIgnore(my, "ALTER TABLE lc_sistemas.pagar AUTO_INCREMENT = 1", "reset AI pagar");

        Object o = ctx.get(HeraFornecedorStep.CHAVE_MAPA);
        Map<Integer, Integer> mapaForn = o instanceof Map ? (Map<Integer, Integer>) o : null;
        if (mapaForn == null || mapaForn.isEmpty()) {
            LOG.warning("[HeraPagarStep] mapa de fornecedores vazio — pagar fica vazio.");
            contarInseridos(ctx, 0);
            return;
        }

        String hoje = new java.sql.Date(System.currentTimeMillis()).toString();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = or.createStatement();
            rs = st.executeQuery(
                "SELECT id, ID_FORNECEDOR, numeroDocumento, parcela, valor, "
                + "dataEmissao, dataLancamento, dataVencimento "
                + "FROM " + HeraUtil.SCHEMA + ".contaspagar "
                + "WHERE dataPagamento IS NULL AND ID_FORNECEDOR IS NOT NULL");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.pagar(id_usuario, id_empresa, id_pagamento, "
                + "id_planocontas, id_fornecedor, id_contamovimento, tipo, status, documento, "
                + "numero_nf, lancamento, emissao, vencimento, parcela, valor_original, valor, "
                + "valor_desc, valor_pag, data_pag, juros_pag, multa_pag, multa, juros, "
                + "agencia, conta, conciliado, numero_cheque, numero_boleto, historico, "
                + "valor_arec, obs) "
                + "VALUES (" + ID_USUARIO + ", " + ID_EMPRESA + ", " + ID_PAGAMENTO_PAGAR + ", "
                + ID_PLANOCONTAS_PAGAR + ", ?, " + ID_CONTAMOV_PAGAR + ", 'FP', 'CA', '00', "
                + "?,?,?,?,?,?,?, 0.000, 0.000, NULL, 0.000, 0.000, 0.000, 0.000, "
                + "'', '', '', '', '', ?, 0.000, '')");

            while (rs.next()) {
                int idPessoa = rs.getInt("ID_FORNECEDOR");
                Integer idForn = mapaForn.get(Integer.valueOf(idPessoa));
                if (idForn == null) {
                    guardarAmostraErro(ctx, "pagar sem fornecedor no cadastro (ID_FORNECEDOR="
                        + idPessoa + ", titulo=" + rs.getInt("id") + ")");
                    ign++; continue;
                }

                String emissao = HeraUtil.data(rs, "dataEmissao");
                String lancamento = HeraUtil.data(rs, "dataLancamento");
                String vencimento = HeraUtil.data(rs, "dataVencimento");
                if (emissao == null) emissao = lancamento != null ? lancamento : hoje;
                if (lancamento == null) lancamento = emissao;
                if (vencimento == null) vencimento = emissao;
                double valor = numBR(rs, "valor");

                try {
                    pst.setInt(1, idForn.intValue());
                    pst.setString(2, fit(HeraUtil.txt(rs.getString("numeroDocumento")), 12));
                    pst.setString(3, lancamento);
                    pst.setString(4, emissao + " 00:00:00");
                    pst.setString(5, vencimento);
                    pst.setString(6, fit(parcela(rs), 6));
                    pst.setDouble(7, valor);
                    pst.setDouble(8, valor);
                    pst.setString(9, "Migracao HERA: " + hoje);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[HeraPagarStep] titulo=" + rs.getInt("id") + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "pagar titulo=" + rs.getInt("id") + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo contaspagar: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** SCRIPT: parcela fixa {@code 1/1}; quando a origem numera, o número vai dos dois lados. */
    static String parcela(ResultSet rs) {
        int n;
        try { n = rs.getInt("parcela"); } catch (SQLException e) { n = 1; }
        if (n <= 0) n = 1;
        return n + "/" + n;
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.pagar", "rollback pagar");
    }
}

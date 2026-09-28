package br.com.lcsistemas.syspdv.smallsoft.step;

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
 * SMALLSOFT ({@code PAGAR} sem baixa) &rarr; {@code lc_sistemas.pagar}.
 *
 * <p>SCRIPT: em aberto é {@code PAGAMENTO IS NULL}, e o fornecedor vem pelo <b>nome</b> — o
 * script usa INNER JOIN, então <b>título sem fornecedor casado não entra</b> (diferente do
 * receber, que joga no cliente 1). Aqui é igual, e o que fica de fora vai contado no log.
 *
 * <p>No banco de referência: 247 títulos em aberto, 246 casam fornecedor.
 */
public class SmPagarStep extends StepBase {

    private static final int ID_PAGAMENTO_SM   = 46;
    private static final int ID_PLANOCONTAS_SM = 36;
    private static final int ID_CONTAMOV_SM    = 1;

    @Override public String getNome() { return "PagarStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.pagar");
        execIgnore(my, "ALTER TABLE lc_sistemas.pagar AUTO_INCREMENT = 1", "reset AI pagar");

        Map<String, Integer> mapaFornecedor =
            SmProdutoStep.mapaTexto(ctx, SmFornecedorStep.CHAVE_MAPA_NOME);

        int ins = 0, ign = 0, err = 0, semFornecedor = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT NOME, DOCUMENTO, NUMERONF, EMISSAO, VENCIMENTO, VALOR_DUPL, HISTORICO "
                + "FROM PAGAR WHERE PAGAMENTO IS NULL");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.pagar(id_fornecedor, id_usuario, id_empresa, "
                + "id_pagamento, id_planocontas, id_contamovimento, tipo, status, documento, "
                + "numero_nf, lancamento, emissao, vencimento, parcela, valor_original, valor, "
                + "historico, obs) "
                + "VALUES (?, " + ID_USUARIO + ", " + ID_EMPRESA + ", " + ID_PAGAMENTO_SM + ", "
                + ID_PLANOCONTAS_SM + ", " + ID_CONTAMOV_SM + ", "
                + "'FP', 'CA', ?, ?, ?, ?, ?, '1/1', ?, ?, ?, 'MIGRACAO SMALLSOFT')");

            while (rs.next()) {
                String nome = SmUtil.txt(rs.getString("NOME"));
                Integer idForn = mapaFornecedor.get(nome.toUpperCase());
                if (idForn == null) { semFornecedor++; ign++; continue; }

                String emissao = SmUtil.data(rs, "EMISSAO");
                if (emissao == null) emissao = SmUtil.hoje();
                double valor = numBR(rs, "VALOR_DUPL");

                try {
                    pst.setInt(1, idForn.intValue());
                    pst.setString(2, fit(SmUtil.txt(rs.getString("DOCUMENTO")), 20));
                    pst.setString(3, fit(SmUtil.txt(rs.getString("NUMERONF")), 20));
                    pst.setString(4, emissao);
                    pst.setString(5, emissao + " 23:59:59");
                    pst.setString(6, SmUtil.data(rs, "VENCIMENTO"));
                    pst.setDouble(7, valor);
                    pst.setDouble(8, valor);
                    pst.setString(9, fit(SmUtil.txt(rs.getString("HISTORICO")), 100));
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[SmPagarStep] " + nome + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "pagar " + nome + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo PAGAR: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        if (semFornecedor > 0) {
            LOG.warning("[SmPagarStep] " + semFornecedor
                + " titulo(s) sem fornecedor casado pelo nome — nao migrados (regra do script).");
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

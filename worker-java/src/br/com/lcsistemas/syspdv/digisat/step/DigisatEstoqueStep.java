package br.com.lcsistemas.syspdv.digisat.step;

import br.com.lcsistemas.syspdv.step.StepBase;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.logging.Logger;

/**
 * DIGISAT — saldo de estoque por produto → {@code lc_sistemas.produto.estoque}.
 *
 * <p>No DIGISAT o estoque NÃO é um saldo pronto: vem das movimentações em
 * {@code estoques_quantidades} (cada linha é uma entrada/saída). O saldo é a soma
 * com sinal: {@code tipo LIKE '%Entrada%'} (+), {@code tipo LIKE '%Saida%'} (−),
 * ligando o produto via {@code produtos_servicos_empresa.estoque_referencia = estoques.id}
 * e {@code estoques_quantidades.parent_id = estoques.id}.
 *
 * <p>Fórmula validada contra o relatório oficial "Lista de produtos" (coluna Qtde):
 * 722/723 produtos exatos. Roda DEPOIS do {@code DigisatProdutoStep} (UPDATE por código).
 */
public class DigisatEstoqueStep extends StepBase {

    private static final Logger LOG = Logger.getLogger(DigisatEstoqueStep.class.getName());

    @Override public String getNome() { return "EstoqueStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ori = ctx.getOrigemConn();
        Connection my  = ctx.getDestinoConn();

        int upd = 0, err = 0;
        Statement stOri = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            stOri = ori.createStatement();
            rs = stOri.executeQuery(
                "SELECT ps.codigo_interno, " +
                "  SUM(CASE WHEN eq.tipo LIKE '%Entrada%' THEN eq.quantidade " +
                "           WHEN eq.tipo LIKE '%Saida%'   THEN -eq.quantidade " +
                "           ELSE eq.quantidade END) AS saldo " +
                "FROM produtos_servicos ps " +
                "JOIN produtos_servicos_empresa pse ON pse.produto_servico_referencia = ps.id " +
                "JOIN estoques es ON es.id = pse.estoque_referencia " +
                "JOIN estoques_quantidades eq ON eq.parent_id = es.id " +
                "WHERE ps.codigo_interno IS NOT NULL AND ps.codigo_interno <> '' " +
                "GROUP BY ps.codigo_interno");

            pst = my.prepareStatement(
                "UPDATE lc_sistemas.produto SET estoque = ? WHERE codigo = ? AND id_empresa = ?");

            while (rs.next()) {
                String codigo = rs.getString(1);
                double saldo  = rs.getDouble(2);
                if (codigo == null || codigo.trim().isEmpty()) { contarIgnorados(ctx, 1); continue; }
                try {
                    pst.setDouble(1, saldo);
                    pst.setString(2, fit(codigo, 50));
                    pst.setInt(3, ID_EMPRESA);
                    upd += pst.executeUpdate();
                } catch (SQLException e) {
                    LOG.warning("[" + getNome() + "] codigo=" + codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto.estoque codigo=" + codigo + " → " + e.getMessage());
                    err++;
                }
                if ((upd + err) % 200 == 0) {
                    try { my.commit(); } catch (SQLException ignored) {}
                }
            }
            my.commit();
            LOG.info("[" + getNome() + "] produtos com estoque atualizado=" + upd + " erros=" + err);
        } catch (SQLException e) {
            throw new MigracaoException(getNome(),
                "Erro calculando/aplicando saldo de estoque: " + e.getMessage(), e);
        } finally {
            close(rs); close(stOri); close(pst);
        }

        contarInseridos(ctx, upd);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "UPDATE lc_sistemas.produto SET estoque = NULL WHERE id_empresa = " + ID_EMPRESA,
            "rollback DigisatEstoqueStep");
    }
}

package br.com.lcsistemas.syspdv.imendes.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Saldo de estoque <b>por empresa</b>: {@code ajusteestoque} → {@code estoque} →
 * {@code estoquesaldo}.
 *
 * <p><b>Roda UMA VEZ, e por último — depois do {@code AjusteGeralStep}.</b> Isso não é detalhe
 * de ordenação: o {@code AjusteGeralStep} compartilhado <b>apaga a {@code estoquesaldo}
 * inteira e a reescreve</b> a partir de {@code produto.estoque}, com {@code id_empresa = 1} e
 * {@code id_localestoque = 1} fixos no código. Na primeira prova contra as bases reais do
 * cliente, a loja 2 gravou seus 302 saldos, o ajuste geral rodou em seguida e a empresa 2
 * terminou com <b>zero linhas</b> em {@code estoquesaldo} — sem erro nenhum no log. Vir depois
 * é o que garante que a separação por loja sobreviva.
 *
 * <p><b>Por que não usar o {@code AjusteEstoqueStep} compartilhado:</b> ele resolve o caso
 * normal, de uma loja só, e por isso também grava empresa e local fixos. Aqui os dois saem da
 * tabela {@code localestoque}, que o {@link ImendesEmpresaStep} montou — uma linha por
 * empresa.
 *
 * <p>O trio é o mesmo que o LC espera de um ajuste manual: um {@code ajusteestoque} de
 * natureza 13 ("correção de divergência"), o movimento de entrada em {@code estoque} apontando
 * para ele, e o saldo final em {@code estoquesaldo}. Gravar só o saldo deixaria a quantidade
 * sem origem na tela de estoque.
 *
 * <p><b>Só entra saldo positivo.</b> O negativo já foi zerado na leitura do produto (ver
 * {@code ImendesUtil.saldo}), e produto zerado não gera movimento — mesmo critério do step
 * compartilhado.
 */
public class ImendesEstoqueStep extends StepBase {

    /** Natureza "ajuste por correção de divergência" — a mesma do step compartilhado. */
    private static final int NATUREZA_AJUSTE = 13;

    @Override public String getNome() { return "EstoqueStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        boolean tudo = !ctx.getConfig().temSelecao();
        java.util.Set<String> sel = ctx.getConfig().getTabelasSelecionadas();
        boolean pedido = tudo || sel.contains("ESTOQUE") || sel.contains("AJUSTE_ESTOQUE")
                      || sel.contains("ESTOQUE_SALDO");
        if (!pedido) { contarInseridos(ctx, 0); return; }

        Connection my = ctx.getDestinoConn();

        // Refaz do zero: o AjusteGeralStep acabou de popular estas tabelas com a empresa 1
        // fixa, e o que vale é a divisão por loja.
        exec(my, "DELETE FROM lc_sistemas.estoquesaldo");
        exec(my, "DELETE FROM lc_sistemas.estoque");
        exec(my, "DELETE FROM lc_sistemas.ajusteestoque");

        List<int[]> lojas = carregarLojas(my);
        if (lojas.isEmpty()) {
            LOG.warning("[ImendesEstoqueStep] nenhum localestoque encontrado — estoque nao migrado.");
            contarInseridos(ctx, 0);
            return;
        }

        int ins = 0, err = 0;
        for (int[] loja : lojas) {
            int[] r = gravarLoja(ctx, my, loja[0], loja[1]);
            ins += r[0];
            err += r[1];
        }

        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    /** {@code [id_empresa, id_localestoque]} de cada loja, pela tabela localestoque. */
    private List<int[]> carregarLojas(Connection my) {
        List<int[]> out = new ArrayList<int[]>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id_empresa, MIN(id) FROM lc_sistemas.localestoque"
                + " GROUP BY id_empresa ORDER BY id_empresa");
            while (rs.next()) out.add(new int[]{ rs.getInt(1), rs.getInt(2) });
        } catch (SQLException e) {
            LOG.warning("[ImendesEstoqueStep] localestoque: " + e.getMessage());
        } finally { close(rs); close(st); }
        return out;
    }

    /** Grava o trio dos produtos de uma empresa. Devolve {@code [inseridos, erros]}. */
    private int[] gravarLoja(MigracaoContext ctx, Connection my, int empresa, int local)
            throws MigracaoException {
        int ins = 0, err = 0;
        double soma = 0;
        Statement st = null; ResultSet rs = null;
        PreparedStatement pAjuste = null, pMov = null, pSaldo = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery(
                "SELECT id, estoque FROM lc_sistemas.produto"
                + " WHERE id_empresa = " + empresa + " AND estoque > 0");

            pAjuste = prepararInsert(my,
                "INSERT INTO lc_sistemas.ajusteestoque(id_empresa, id_localestoque,"
                + " id_naturezaoperacao, id_usuario, id_produto, id_lote, estoque_desejado,"
                + " estoque_antigo, diferenca, data_hora, obs, status)"
                + " VALUES (?,?," + NATUREZA_AJUSTE + ",1,?,0,?,0,?,CURRENT_TIMESTAMP,"
                + " 'MIGRACAO', 'AEC')",
                Statement.RETURN_GENERATED_KEYS);

            pMov = prepararInsert(my,
                "INSERT INTO lc_sistemas.estoque(id_empresa, id_localestoque,"
                + " id_naturezaoperacao, id_controle, id_produto, id_lote, quantidade,"
                + " data_hora, operacao, tipo, descricao_tipo, descricao)"
                + " VALUES (?,?," + NATUREZA_AJUSTE + ",?,?,0,?,CURRENT_TIMESTAMP,'E','AEC',"
                + " 'AJUSTE DE ESTOQUE RAPIDO', 'AJUSTE DE ESTOQUE RAPIDO')");

            pSaldo = prepararInsert(my,
                "INSERT INTO lc_sistemas.estoquesaldo(id_empresa, id_produto, id_localestoque,"
                + " quantidade, datahora_alteracao) VALUES (?,?,?,?,CURRENT_TIMESTAMP)");

            while (rs.next()) {
                int idProduto = rs.getInt("id");
                double qtd    = rs.getDouble("estoque");
                try {
                    pAjuste.setInt(1, empresa);
                    pAjuste.setInt(2, local);
                    pAjuste.setInt(3, idProduto);
                    pAjuste.setDouble(4, qtd);
                    pAjuste.setDouble(5, qtd);
                    pAjuste.executeUpdate();
                    int idAjuste = 0;
                    ResultSet gk = pAjuste.getGeneratedKeys();
                    if (gk.next()) idAjuste = gk.getInt(1);
                    close(gk);

                    pMov.setInt(1, empresa);
                    pMov.setInt(2, local);
                    pMov.setInt(3, idAjuste);
                    pMov.setInt(4, idProduto);
                    pMov.setDouble(5, qtd);
                    pMov.executeUpdate();

                    pSaldo.setInt(1, empresa);
                    pSaldo.setInt(2, idProduto);
                    pSaldo.setInt(3, local);
                    pSaldo.setDouble(4, qtd);
                    pSaldo.executeUpdate();

                    soma += qtd;
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[ImendesEstoqueStep] empresa=" + empresa + " produto="
                        + idProduto + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "estoque empresa=" + empresa + " produto="
                        + idProduto + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 300 == 0) { try { my.commit(); } catch (SQLException ignored) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(),
                "Erro gravando estoque da empresa " + empresa + ": " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pAjuste); close(pMov); close(pSaldo); }

        LOG.info("[ImendesEstoqueStep] empresa " + empresa + " (local " + local + "): "
            + ins + " produto(s) com saldo, somando " + Math.round(soma * 1000) / 1000.0
            + " unidade(s).");
        return new int[]{ ins, err };
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        Connection my = ctx.getDestinoConn();
        execIgnore(my, "DELETE FROM lc_sistemas.estoquesaldo", "rollback ImendesEstoqueStep");
        execIgnore(my, "DELETE FROM lc_sistemas.estoque", "rollback ImendesEstoqueStep");
        execIgnore(my, "DELETE FROM lc_sistemas.ajusteestoque", "rollback ImendesEstoqueStep");
    }
}

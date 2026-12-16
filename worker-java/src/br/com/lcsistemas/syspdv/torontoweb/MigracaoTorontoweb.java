package br.com.lcsistemas.syspdv.torontoweb;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.torontoweb.step.*;
import br.com.lcsistemas.syspdv.step.AjusteGeralStep;
import br.com.lcsistemas.syspdv.step.AjustePosMigracaoStep;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Estratégia de migração TORONTO WEB — origem <b>dump MySQL</b>, destino {@code lc_sistemas}.
 *
 * <p>O dump tem <b>405 tabelas</b> e <b>não traz {@code CREATE DATABASE} nem {@code USE}</b>,
 * então as tabelas caem no schema que o restaurador escolher — que é o caminho normal do
 * {@code GerenciadorMysqlDump} (o caso problemático é o oposto, dump com {@code USE}
 * apontando para outro banco, como o do I9).
 *
 * <p><b>Esta origem não separa cliente de fornecedor por tabela</b>, separa por tipo de
 * nota. Ver {@link br.com.lcsistemas.syspdv.torontoweb.step.TorontoClienteStep} e
 * {@link br.com.lcsistemas.syspdv.torontoweb.step.TorontoFornecedorStep}.
 *
 * <p>De-para: {@code produto} → produto (preço em {@code valorUnitario}, estoque do local 1
 * da {@code produtoestoque}); {@code unidade} → unidade (só as 28 em uso);
 * {@code produto.NCM} e {@code produto.cest} → ncm e cest (do produto, não das tabelas
 * oficiais); {@code fontederecursos} → fornecedor; {@code consumidorvenda} de nota de
 * saída → cliente.
 *
 * <p><b>Fora do escopo desta entrega (16/12/2026):</b> contas a receber, contas a pagar e
 * grupo de tributação. Categoria, subcategoria e fabricante <b>não têm dado na origem</b>
 * (0, 1 e 1 linhas para 1.079 produtos), então os produtos ficam no padrão do destino —
 * decisão do operador.
 *
 * <p>Isolado em {@code br.com.lcsistemas.syspdv.torontoweb} — só o {@code StepBase} e os
 * steps compartilhados de fechamento são reaproveitados (contrato, seção 6).
 */
public class MigracaoTorontoweb implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoTorontoweb.class.getName());
    private static final String NOME = "MigracaoTorontoweb";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final CancelCheck cancelCheck;

    public MigracaoTorontoweb(MigracaoContext ctx,
                              MigracaoEngine.ProgressListener listener,
                              CancelCheck cancelCheck) {
        this.ctx = ctx; this.listener = listener; this.cancelCheck = cancelCheck;
    }

    @Override public String getNome() { return NOME; }

    @Override
    public void executar(Connection conn) throws Exception {
        List<MigracaoStep> steps = buildSteps();
        int total = steps.size();
        log("[TorontoWeb] Iniciando " + total + " steps (TORONTO WEB -> lc_sistemas)...");

        for (int i = 0; i < total; i++) {
            if (isCancelado()) {
                throw new MigracaoException(NOME, "Cancelado no step " + (i + 1) + "/" + total);
            }

            MigracaoStep step = steps.get(i);
            String nome = step.getNome();
            stepInicio(nome, i + 1, total);
            log("[Step " + (i + 1) + "/" + total + "] " + nome + " - executando...");

            try {
                step.prepare(ctx);
                step.execute(ctx);
                ctx.getDestinoConn().commit();

                MigracaoContext.StepStats st = ctx.getStats().get(nome);
                int insR = st != null ? st.inseridos : 0;
                int ignR = st != null ? st.ignorados : 0;
                int errR = st != null ? st.erros     : 0;
                log("[Step " + (i + 1) + "/" + total + "] " + nome
                    + " - OK. inseridos=" + insR + " ignorados=" + ignR + " erros=" + errR);

                if (errR > 0) {
                    @SuppressWarnings("unchecked")
                    List<String> amostras = (List<String>) ctx.get("amostraErros_" + nome);
                    if (amostras != null && !amostras.isEmpty()) {
                        log("[Step " + (i + 1) + "/" + total + "] " + nome
                            + " - Amostra dos primeiros " + amostras.size() + " erro(s):");
                        for (String em : amostras) log("    - " + em);
                    }
                }
                stepConcluido(nome, insR, ignR, errR, true);
            } catch (Exception e) {
                LOG.warning("[" + NOME + "] " + nome + " falhou: " + e.getMessage());
                log("[Step " + (i + 1) + "/" + total + "] " + nome + " - FALHOU: " + e.getMessage());
                try { ctx.getDestinoConn().rollback(); } catch (Exception rb) { /* ignora */ }
                step.rollback(ctx);
                stepConcluido(nome, 0, 0, 0, false);
                step.cleanup(ctx);
                throw new MigracaoException(NOME,
                    "Migracao interrompida em '" + nome + "': " + e.getMessage(), e);
            } finally {
                step.cleanup(ctx);
            }
        }
        log("[TorontoWeb] Todos os steps concluidos. Controle retorna ao MigracaoEngine.");
    }

    private List<MigracaoStep> buildSteps() {
        Set<String> sel  = ctx.getConfig().getTabelasSelecionadas();
        boolean     tudo = !ctx.getConfig().temSelecao();
        List<MigracaoStep> steps = new ArrayList<MigracaoStep>();

        boolean comProduto    = tudo || sel.contains("PRODUTO");
        boolean comFornecedor = tudo || sel.contains("FORNECEDORES");
        boolean comCliente    = tudo || sel.contains("CLIENTE");

        // O produto usa o de-para de fornecedor (produtofornecedor.IDFonte).
        if (comProduto) comFornecedor = true;

        if (comProduto || sel.contains("UNIDADE")) steps.add(new TorontoUnidadeStep());
        if (comProduto || sel.contains("NCM"))     steps.add(new TorontoNcmStep());
        if (comProduto || sel.contains("CEST"))    steps.add(new TorontoCestStep());
        if (comFornecedor)                         steps.add(new TorontoFornecedorStep());
        if (comProduto)                            steps.add(new TorontoProdutoStep());
        if (comCliente)                            steps.add(new TorontoClienteStep());

        steps.add(new AjustePosMigracaoStep());
        steps.add(new AjusteGeralStep());

        return steps;
    }

    private boolean isCancelado() { return cancelCheck != null && cancelCheck.isCancelado(); }
    private void log(String msg) { if (listener != null) listener.onLog(msg); }
    private void stepInicio(String n, int a, int t) {
        if (listener != null) listener.onStepInicio(n, a, t);
    }
    private void stepConcluido(String n, int ins, int ign, int err, boolean ok) {
        if (listener != null) listener.onStepConcluido(n, ins, ign, err, ok);
    }
}

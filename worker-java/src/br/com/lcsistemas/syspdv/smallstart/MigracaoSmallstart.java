package br.com.lcsistemas.syspdv.smallstart;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.smallstart.step.*;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Estratégia de migração SMALL START (Firebird) → lc_sistemas.
 *
 * <p>Sistema ISOLADO: pacote próprio {@code br.com.lcsistemas.syspdv.smallstart} e steps próprios;
 * só o framework compartilhado é reutilizado (StepBase, AjustePosMigracaoStep, AjusteGeralStep,
 * GrupoTributacaoStep).
 *
 * <p><b>Fonte de verdade:</b> {@code Script\SMALL_START - SCRIPT.txt}. Toda a origem sai de
 * cinco tabelas: ESTOQUE (produto e os cadastros de apoio), CLIFOR (cliente E fornecedor na mesma
 * tabela), CODEBAR (código de barras), RECEBER e PAGAR.
 *
 * <p><b>Ordem:</b> Unidade · Ncm · Cest · Categoria · Fornecedor · Produto · Cliente · Receber ·
 * Pagar · AjustePos · AjusteGeral · GrupoTributacao. Fornecedor vem antes do produto (o produto
 * referencia o fornecedor pelo nome) e antes do pagar; cliente vem antes do receber.
 *
 * <p><b>Estado:</b> gerado a partir do script, aprovado em estrutura (compila, pente fino limpo,
 * execução seca). Sem banco de cliente ainda — a tarja no portal segue "Mapeado" até rodar de
 * verdade. Os nomes de tabela/coluna vêm do script; o primeiro job real confirma ou corrige.
 */
public class MigracaoSmallstart implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoSmallstart.class.getName());
    private static final String NOME = "MigracaoSmallstart";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final AdaptadorMigracao.CancelCheck cancelCheck;

    public MigracaoSmallstart(MigracaoContext ctx,
                           MigracaoEngine.ProgressListener listener,
                           AdaptadorMigracao.CancelCheck cancelCheck) {
        this.ctx = ctx;
        this.listener = listener;
        this.cancelCheck = cancelCheck;
    }

    @Override public String getNome() { return NOME; }

    @Override
    public void executar(Connection conn) throws Exception {
        List<MigracaoStep> steps = buildSteps();
        int total = steps.size();
        log("[SMALL START] Iniciando " + total + " steps (RESULT BUSINESS Firebird 2.5 → lc_sistemas)...");

        for (int i = 0; i < total; i++) {
            if (isCancelado()) throw new MigracaoException(NOME, "Cancelado no step " + (i + 1) + "/" + total);

            MigracaoStep step = steps.get(i);
            String nome = step.getNome();
            stepInicio(nome, i + 1, total);
            log("[Step " + (i + 1) + "/" + total + "] " + nome + " — preparando...");

            try {
                step.prepare(ctx);
                log("[Step " + (i + 1) + "/" + total + "] " + nome + " — executando...");
                step.execute(ctx);
                ctx.getDestinoConn().commit();

                MigracaoContext.StepStats s = ctx.getStats().get(nome);
                int ins = s != null ? s.inseridos : 0, ign = s != null ? s.ignorados : 0, errs = s != null ? s.erros : 0;
                log("[Step " + (i + 1) + "/" + total + "] " + nome + " — OK. ins=" + ins + " ign=" + ign + " err=" + errs);

                if (errs > 0) {
                    Object a = ctx.get("amostraErros_" + nome);
                    if (a instanceof List) {
                        @SuppressWarnings("unchecked") List<String> amostras = (List<String>) a;
                        if (!amostras.isEmpty()) {
                            log("[Step " + (i + 1) + "/" + total + "] " + nome + " — Amostra dos primeiros " + amostras.size() + " erro(s):");
                            for (String em : amostras) log("    • " + em);
                        }
                    }
                }
                stepConcluido(nome, ins, ign, errs, true);

            } catch (MigracaoException e) {
                log("[Step " + (i + 1) + "/" + total + "] " + nome + " — FALHOU: " + e.getMessage());
                try { ctx.getDestinoConn().rollback(); } catch (Exception rb) {}
                step.rollback(ctx);
                MigracaoContext.StepStats s = ctx.getStats().get(nome);
                int ins = s != null ? s.inseridos : 0, ign = s != null ? s.ignorados : 0, errs = s != null ? s.erros : 0;
                stepConcluido(nome, ins, ign, errs, false);
                step.cleanup(ctx);
                throw new MigracaoException(NOME, "Migração interrompida em '" + nome + "': " + e.getMessage(), e);
            } finally {
                step.cleanup(ctx);
            }
        }
        log("[SMALL START] Todos os steps concluídos.");
    }

    private List<MigracaoStep> buildSteps() {
        Set<String> sel  = ctx.getConfig().getTabelasSelecionadas();
        boolean     tudo = !ctx.getConfig().temSelecao();
        List<MigracaoStep> steps = new ArrayList<MigracaoStep>();

        boolean comProduto    = tudo || sel.contains("PRODUTO");
        boolean comFornecedor = tudo || sel.contains("FORNECEDORES");
        boolean comCliente    = tudo || sel.contains("CLIENTE");
        boolean comReceber    = tudo || sel.contains("RECEBER");
        boolean comPagar      = tudo || sel.contains("PAGAR");

        // Dependências reais (as mesmas que o portal declara em GRUPOS_TABELAS.requires):
        // produto referencia fornecedor pelo nome; receber precisa do cliente; pagar do fornecedor.
        if (comProduto) comFornecedor = true;
        if (comReceber) comCliente = true;
        if (comPagar)   comFornecedor = true;

        if (comProduto || sel.contains("UNIDADE"))    steps.add(new SmallstartCadastrosStep.Unidade());
        if (comProduto || sel.contains("NCM"))        steps.add(new SmallstartCadastrosStep.Ncm());
        if (comProduto || sel.contains("CEST"))       steps.add(new SmallstartCadastrosStep.Cest());
        if (comProduto || sel.contains("CATEGORIA"))  steps.add(new SmallstartCadastrosStep.Categoria());
        if (comFornecedor)                            steps.add(new SmallstartFornecedorStep());
        if (comProduto)                               steps.add(new SmallstartProdutoStep());
        if (comCliente)                               steps.add(new SmallstartClienteStep());
        if (comReceber)                               steps.add(new SmallstartFinanceiroStep.Receber());
        if (comPagar)                                 steps.add(new SmallstartFinanceiroStep.Pagar());

        // Pós-processamento genérico do framework
        steps.add(new br.com.lcsistemas.syspdv.step.AjustePosMigracaoStep());
        steps.add(new br.com.lcsistemas.syspdv.step.AjusteGeralStep());
        if (comProduto || sel.contains("GRUPO_TRIBUTACAO"))
            steps.add(new br.com.lcsistemas.syspdv.step.GrupoTributacaoStep());

        return steps;
    }

    private boolean isCancelado() { return cancelCheck != null && cancelCheck.isCancelado(); }
    private void log(String msg) { LOG.info(msg); if (listener != null) listener.onLog(msg); }
    private void stepInicio(String nome, int atual, int total) { if (listener != null) listener.onStepInicio(nome, atual, total); }
    private void stepConcluido(String n, int ins, int ign, int err, boolean ok) { if (listener != null) listener.onStepConcluido(n, ins, ign, err, ok); }
}

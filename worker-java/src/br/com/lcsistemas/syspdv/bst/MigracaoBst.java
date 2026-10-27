package br.com.lcsistemas.syspdv.bst;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.bst.step.BstCategoriaStep;
import br.com.lcsistemas.syspdv.bst.step.BstCestStep;
import br.com.lcsistemas.syspdv.bst.step.BstClienteStep;
import br.com.lcsistemas.syspdv.bst.step.BstFornecedorStep;
import br.com.lcsistemas.syspdv.bst.step.BstNcmStep;
import br.com.lcsistemas.syspdv.bst.step.BstProdutoStep;
import br.com.lcsistemas.syspdv.bst.step.BstSubcategoriaStep;
import br.com.lcsistemas.syspdv.bst.step.BstUnidadeStep;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.step.AjusteGeralStep;
import br.com.lcsistemas.syspdv.step.AjustePosMigracaoStep;
import br.com.lcsistemas.syspdv.step.GrupoTributacaoStep;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Estratégia de migração do <b>BST SYSTEM</b> — origem <b>Access</b> (.mdb / Jet 3),
 * carregada pelo {@code GerenciadorAccess} no schema {@code bst} de um H2 em memória.
 *
 * <p>O backup do cliente sai do sistema com nome {@code .sql} e conteúdo Access; quem decide
 * o formato é a assinatura do cabeçalho, não a extensão.
 *
 * <p>Escopo: PRODUTO ({@code mercadorias} ⋈ {@code mercadorias2}) + lookups (NCM, CEST,
 * Unidade por {@code tipoun}, Categoria por {@code grupo}, Subcategoria por {@code setor}),
 * FORNECEDOR e CLIENTE ({@code clientes} ⋈ {@code clientes2}). <b>Sem contas a receber nem a
 * pagar</b>: as tabelas financeiras existem na origem e estão todas vazias.
 *
 * <p>Parente próximo do SUPERMARKET (Sam System): mesmas tabelas, mesmo formato de origem. A
 * diferença é que o BST tem NCM e CEST, e que aqui o .mdb é lido pelo worker em vez de ser
 * convertido à mão.
 *
 * <p>Isolado em {@code br.com.lcsistemas.syspdv.bst}; dos steps comuns usa só os de ajuste.
 */
public class MigracaoBst implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoBst.class.getName());
    private static final String NOME = "MigracaoBst";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final CancelCheck cancelCheck;

    public MigracaoBst(MigracaoContext ctx,
                       MigracaoEngine.ProgressListener listener,
                       CancelCheck cancelCheck) {
        this.ctx = ctx;
        this.listener = listener;
        this.cancelCheck = cancelCheck;
    }

    @Override public String getNome() { return NOME; }

    @Override
    public void executar(Connection conn) throws Exception {
        List<MigracaoStep> steps = buildSteps();
        int total = steps.size();
        log("[BST] Iniciando " + total + " steps (BST SYSTEM / Access → lc_sistemas)...");

        for (int i = 0; i < total; i++) {
            if (isCancelado()) throw new MigracaoException(NOME, "Cancelado no step " + (i + 1) + "/" + total);

            MigracaoStep step = steps.get(i);
            String nome = step.getNome();
            stepInicio(nome, i + 1, total);
            log("[Step " + (i + 1) + "/" + total + "] " + nome + " — executando...");

            try {
                step.prepare(ctx);
                step.execute(ctx);
                ctx.getDestinoConn().commit();

                MigracaoContext.StepStats s = ctx.getStats().get(nome);
                int insR = s != null ? s.inseridos : 0;
                int ignR = s != null ? s.ignorados : 0;
                int errR = s != null ? s.erros     : 0;
                log("[Step " + (i + 1) + "/" + total + "] " + nome
                    + " — OK. inseridos=" + insR + " ignorados=" + ignR + " erros=" + errR);

                if (errR > 0) {
                    @SuppressWarnings("unchecked")
                    List<String> amostras = (List<String>) ctx.get("amostraErros_" + nome);
                    if (amostras != null && !amostras.isEmpty()) {
                        log("[Step " + (i + 1) + "/" + total + "] " + nome
                            + " — Amostra dos primeiros " + amostras.size() + " erro(s):");
                        for (String em : amostras) log("    • " + em);
                    }
                }
                stepConcluido(nome, insR, ignR, errR, true);

            } catch (MigracaoException e) {
                log("[Step " + (i + 1) + "/" + total + "] " + nome + " — FALHOU: " + e.getMessage());
                try { ctx.getDestinoConn().rollback(); } catch (Exception rb) { /* ignora */ }
                step.rollback(ctx);
                stepConcluido(nome, 0, 0, 0, false);
                step.cleanup(ctx);
                throw new MigracaoException(NOME,
                    "Migração interrompida em '" + nome + "': " + e.getMessage(), e);
            } finally {
                step.cleanup(ctx);
            }
        }
        LOG.info("[BST] Todos os steps concluídos.");
        log("[BST] Todos os steps concluídos. Controle retorna ao MigracaoEngine.");
    }

    private List<MigracaoStep> buildSteps() {
        Set<String> sel  = ctx.getConfig().getTabelasSelecionadas();
        boolean     tudo = !ctx.getConfig().temSelecao();
        List<MigracaoStep> steps = new ArrayList<MigracaoStep>();

        boolean comProduto    = tudo || sel.contains("PRODUTO");
        boolean comFornecedor = tudo || sel.contains("FORNECEDORES");
        boolean comCliente    = tudo || sel.contains("CLIENTE");

        // Os lookups existem para o produto: sem ele, só entram se forem pedidos direto.
        if (comProduto || sel.contains("NCM"))          steps.add(new BstNcmStep());
        if (comProduto || sel.contains("CEST"))         steps.add(new BstCestStep());
        if (comProduto || sel.contains("UNIDADE"))      steps.add(new BstUnidadeStep());
        if (comProduto || sel.contains("CATEGORIA"))    steps.add(new BstCategoriaStep());
        if (comProduto || sel.contains("SUBCATEGORIA")) steps.add(new BstSubcategoriaStep());

        if (comFornecedor) steps.add(new BstFornecedorStep());
        if (comProduto)    steps.add(new BstProdutoStep());
        if (comCliente)    steps.add(new BstClienteStep());

        steps.add(new AjustePosMigracaoStep());
        steps.add(new AjusteGeralStep());
        if (comProduto || sel.contains("GRUPO_TRIBUTACAO")) steps.add(new GrupoTributacaoStep());

        return steps;
    }

    private boolean isCancelado() { return cancelCheck != null && cancelCheck.isCancelado(); }
    private void log(String msg) { if (listener != null) listener.onLog(msg); }
    private void stepInicio(String n, int a, int t) { if (listener != null) listener.onStepInicio(n, a, t); }
    private void stepConcluido(String n, int ins, int ign, int err, boolean ok) {
        if (listener != null) listener.onStepConcluido(n, ins, ign, err, ok);
    }
}

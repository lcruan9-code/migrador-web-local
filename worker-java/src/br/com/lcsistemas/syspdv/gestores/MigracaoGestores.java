package br.com.lcsistemas.syspdv.gestores;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.step.*;
import br.com.lcsistemas.syspdv.gestores.step.*;
import br.com.lcsistemas.syspdv.step.ajuste.*;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Estratégia de migração para GESTORES/BRAJAN — origem <b>PostgreSQL</b> (schema public),
 * destino lc_sistemas.
 *
 * <p>Peculiaridades: <b>não há contas a pagar</b> (sem PagarStep) e o sistema não
 * mapeia CST/CFOP (sem CstCfopStep). Cliente migra todas as pessoas; fornecedor
 * filtra {@code tipo='F'}. Cidade resolvida por nome+UF. GrupoTributacao por último.
 */
public class MigracaoGestores implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoGestores.class.getName());
    private static final String NOME = "MigracaoGestores";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final CancelCheck cancelCheck;

    public MigracaoGestores(MigracaoContext ctx,
                            MigracaoEngine.ProgressListener listener,
                            CancelCheck cancelCheck) {
        this.ctx = ctx; this.listener = listener; this.cancelCheck = cancelCheck;
    }

    @Override public String getNome() { return NOME; }

    @Override
    public void executar(Connection conn) throws Exception {
        List<MigracaoStep> steps = buildSteps();
        int total = steps.size();
        log("[Gestores] Iniciando " + total + " steps...");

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
                int ins = s != null ? s.inseridos : 0;
                int ign = s != null ? s.ignorados : 0;
                int err = s != null ? s.erros     : 0;
                log("[Step " + (i + 1) + "/" + total + "] " + nome
                    + " — OK. inseridos=" + ins + " ignorados=" + ign + " erros=" + err);

                if (err > 0) {
                    @SuppressWarnings("unchecked")
                    java.util.List<String> amostras = (java.util.List<String>) ctx.get("amostraErros_" + nome);
                    if (amostras != null && !amostras.isEmpty()) {
                        log("[Step " + (i + 1) + "/" + total + "] " + nome
                            + " — Amostra dos primeiros " + amostras.size() + " erro(s):");
                        for (String em : amostras) log("    • " + em);
                    }
                }
                stepConcluido(nome, ins, ign, err, true);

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
        log("[Gestores] Todos os steps concluídos. Controle retorna ao MigracaoEngine.");
    }

    private List<MigracaoStep> buildSteps() {
        Set<String> sel  = ctx.getConfig().getTabelasSelecionadas();
        boolean     tudo = !ctx.getConfig().temSelecao();
        List<MigracaoStep> steps = new ArrayList<>();

        boolean comProduto    = tudo || sel.contains("PRODUTO");
        boolean comFornecedor = tudo || sel.contains("FORNECEDORES");
        boolean comCliente    = tudo || sel.contains("CLIENTE");
        boolean comReceber    = tudo || sel.contains("RECEBER");
        // GESTORES NÃO tem contas a pagar — PAGAR é ignorado de propósito.

        if (comReceber) comCliente = true;

        if (comProduto || sel.contains("CATEGORIA"))    steps.add(new GestoresCategoriaStep());
        if (comProduto || sel.contains("SUBCATEGORIA")) steps.add(new GestoresSubcategoriaStep());
        if (comProduto || sel.contains("FABRICANTE"))   steps.add(new GestoresFabricanteStep());
        if (comProduto || sel.contains("UNIDADE"))      steps.add(new GestoresUnidadeStep());
        if (comProduto || sel.contains("NCM"))          steps.add(new GestoresNcmStep());
        if (comProduto || sel.contains("CEST"))         steps.add(new GestoresCestStep());
        if (comProduto)                                 steps.add(new GestoresProdutoStep());

        if (comCliente)                                 steps.add(new GestoresClienteStep());
        if (comFornecedor)                              steps.add(new GestoresFornecedorStep());
        if (comReceber)                                 steps.add(new GestoresReceberStep());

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

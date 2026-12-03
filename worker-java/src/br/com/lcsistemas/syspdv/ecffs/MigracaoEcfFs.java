package br.com.lcsistemas.syspdv.ecffs;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.step.*;
import br.com.lcsistemas.syspdv.ecffs.step.*;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Estratégia de migração <b>ECF FS</b> — origem MySQL via dump {@code .sql} (schema
 * {@code ecf-local}, restaurado em container 5.7), destino lc_sistemas.
 *
 * <p>O ECF FS é <b>frente de caixa</b>, não retaguarda: a base tem venda (cupom, movimento,
 * total_recebimento) e cadastro de produto, e mais nada. Varredura das 640 colunas das 37
 * tabelas em 03/12/2026: <b>não há cliente, fornecedor, estoque nem financeiro</b> — o
 * {@code comanda_cliente} (telefone de delivery) está vazio e nenhuma coluna guarda saldo de
 * produto. O escopo "sem financeiro" também foi confirmado pelo operador.
 *
 * <p>Por isso o adapter tem só a árvore do produto: UNIDADE → NCM → CEST → FABRICANTE →
 * CST (mapas) → PRODUTO, mais os ajustes compartilhados. Não existe {@code CategoriaStep}:
 * a tabela {@code grupo} da origem está vazia e {@code produto.grupo_produto_id} é 0 nas
 * 26.806 linhas.
 *
 * <p>Tributação pelo regime do portal (CONTRATO §5): SIMPLES → CST tabela 'B' (CSOSN),
 * NORMAL → tabela 'A'. Ver {@code EcfFsProdutoStep.resolverCstCfop}.
 */
public class MigracaoEcfFs implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoEcfFs.class.getName());
    private static final String NOME = "MigracaoEcfFs";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final CancelCheck cancelCheck;

    public MigracaoEcfFs(MigracaoContext ctx,
                         MigracaoEngine.ProgressListener listener,
                         CancelCheck cancelCheck) {
        this.ctx = ctx; this.listener = listener; this.cancelCheck = cancelCheck;
    }

    @Override public String getNome() { return NOME; }

    @Override
    public void executar(Connection conn) throws Exception {
        List<MigracaoStep> steps = buildSteps();
        int total = steps.size();
        log("[ECF FS] Iniciando " + total + " steps (ECF FS MySQL dump → lc_sistemas)...");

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
                    java.util.List<String> amostras = (java.util.List<String>) ctx.get("amostraErros_" + nome);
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
        log("[ECF FS] Todos os steps concluídos. Controle retorna ao MigracaoEngine.");
    }

    private List<MigracaoStep> buildSteps() {
        Set<String> sel  = ctx.getConfig().getTabelasSelecionadas();
        boolean     tudo = !ctx.getConfig().temSelecao();
        List<MigracaoStep> steps = new ArrayList<>();

        boolean comProduto = tudo || sel.contains("PRODUTO");

        if (comProduto || sel.contains("UNIDADE"))    steps.add(new EcfFsUnidadeStep());
        if (comProduto || sel.contains("NCM"))        steps.add(new EcfFsNcmStep());
        if (comProduto || sel.contains("CEST"))       steps.add(new EcfFsCestStep());
        if (comProduto || sel.contains("FABRICANTE")) steps.add(new EcfFsFabricanteStep());
        if (comProduto || sel.contains("CST"))        steps.add(new EcfFsCstCfopStep());
        if (comProduto)                               steps.add(new EcfFsProdutoStep());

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

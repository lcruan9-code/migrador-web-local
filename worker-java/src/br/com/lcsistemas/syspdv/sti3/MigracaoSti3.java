package br.com.lcsistemas.syspdv.sti3;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.step.*;
import br.com.lcsistemas.syspdv.sti3.step.*;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Estratégia de migração STI3 POWER STOCK — origem <b>MySQL</b> via dump {@code .sql}
 * (schema {@code sti3database}, restaurado em container 5.7), destino lc_sistemas.
 *
 * <p>Tabelas origem: estoque (variações) + produtos (produto), grupos→categoria,
 * marcas→fabricante, unidades_medidas→unidade, produtos.clasFiscal→ncm,
 * produtos.codigoCEST→cest, fornecedores (fornecedor), clientes (cliente),
 * cond_pagto+vendas (receber), cond_pagto_pagar+contas_pagar (pagar). FKs cross-DB do
 * .txt resolvidas em memória (mapas). Regime tributário via
 * {@code ctx.getConfig().getRegimeTributario()} (SIMPLES→CST tabela 'B'; NORMAL→'A');
 * GrupoTributacaoStep (compartilhado) por último.
 *
 * <p>Dependências: RECEBER→CLIENTE (vendas.codCli), PAGAR→FORNECEDOR (contas_pagar.codFor).
 * PRODUTO depende de CATEGORIA/FABRICANTE/UNIDADE/NCM/CEST/CST (mapas).
 */
public class MigracaoSti3 implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoSti3.class.getName());
    private static final String NOME = "MigracaoSti3";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final CancelCheck cancelCheck;

    public MigracaoSti3(MigracaoContext ctx,
                        MigracaoEngine.ProgressListener listener,
                        CancelCheck cancelCheck) {
        this.ctx = ctx; this.listener = listener; this.cancelCheck = cancelCheck;
    }

    @Override public String getNome() { return NOME; }

    @Override
    public void executar(Connection conn) throws Exception {
        List<MigracaoStep> steps = buildSteps();
        int total = steps.size();
        log("[STI3] Iniciando " + total + " steps (STI3 Power Stock MySQL dump → lc_sistemas)...");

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
        log("[STI3] Todos os steps concluídos. Controle retorna ao MigracaoEngine.");
    }

    private List<MigracaoStep> buildSteps() {
        Set<String> sel  = ctx.getConfig().getTabelasSelecionadas();
        boolean     tudo = !ctx.getConfig().temSelecao();
        List<MigracaoStep> steps = new ArrayList<>();

        boolean comProduto    = tudo || sel.contains("PRODUTO");
        boolean comFornecedor = tudo || sel.contains("FORNECEDORES");
        boolean comCliente    = tudo || sel.contains("CLIENTE");
        boolean comReceber    = tudo || sel.contains("RECEBER");
        boolean comPagar      = tudo || sel.contains("PAGAR");

        // Dependências: CLIENTE p/ RECEBER, FORNECEDOR p/ PAGAR
        if (comReceber) comCliente    = true;
        if (comPagar)   comFornecedor = true;

        // Cadastros/tributos derivados do produto (mapas para o ProdutoStep)
        if (comProduto || sel.contains("CATEGORIA"))  steps.add(new Sti3CategoriaStep());
        if (comProduto || sel.contains("FABRICANTE")) steps.add(new Sti3FabricanteStep());
        if (comProduto || sel.contains("UNIDADE"))    steps.add(new Sti3UnidadeStep());
        if (comProduto || sel.contains("NCM"))        steps.add(new Sti3NcmStep());
        if (comProduto || sel.contains("CEST"))       steps.add(new Sti3CestStep());
        if (comProduto || sel.contains("CST"))        steps.add(new Sti3CstCfopStep());
        if (comProduto)                               steps.add(new Sti3ProdutoStep());

        if (comFornecedor)                            steps.add(new Sti3FornecedorStep());
        if (comCliente)                               steps.add(new Sti3ClienteStep());
        if (comReceber)                               steps.add(new Sti3ReceberStep());
        if (comPagar)                                 steps.add(new Sti3PagarStep());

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

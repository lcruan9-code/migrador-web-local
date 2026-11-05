package br.com.lcsistemas.syspdv.supernet;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.step.*;
import br.com.lcsistemas.syspdv.step.ajuste.*;
import br.com.lcsistemas.syspdv.supernet.step.*;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * SUPERNET — origem <b>PostgreSQL</b> (schema {@code public}), destino lc_sistemas.
 *
 * <p>O banco de origem se chama {@code supernet} e o backup de referência veio de um servidor
 * <b>PostgreSQL 9.1.24</b> — bem antigo, e por isso o {@code GerenciadorPostgres} sobe a imagem
 * {@code postgres:9.1} para restaurar.
 *
 * <p><b>Duas empresas no mesmo banco.</b> Cada tabela aparece duas vezes, com prefixo:
 * {@code supernet_*} (627 tabelas) e {@code deposito_*} (486). Só o {@code supernet_} tem
 * cadastro — no {@code deposito_} não existem produtos, clientes nem fornecedores. Os steps leem
 * o prefixo {@code supernet_}.
 *
 * <p><b>Não há contas a pagar.</b> {@code supernet_fatforn} e {@code supernet_pagamtos}, que são
 * as tabelas de duplicata de fornecedor, estão vazias — bate com o que o catálogo do portal já
 * registrava para este sistema. Marcar PAGAR na tela não quebra nada: simplesmente não há step.
 *
 * <p><b>Ordem dos steps:</b> os de apoio primeiro (Unidade, Categoria, Ncm, Cest, Fabricante,
 * CstCfop), depois Fornecedor — que precisa vir antes do Produto, porque o produto liga por
 * {@code id_fornecedor} —, depois Produto, Cliente e o receber, que depende do mapa de clientes.
 * Os ajustes fecham, com o GrupoTributacao por último.
 */
public class MigracaoSupernet implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoSupernet.class.getName());
    private static final String NOME = "MigracaoSupernet";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final CancelCheck cancelCheck;

    public MigracaoSupernet(MigracaoContext ctx,
                            MigracaoEngine.ProgressListener listener,
                            CancelCheck cancelCheck) {
        this.ctx         = ctx;
        this.listener    = listener;
        this.cancelCheck = cancelCheck;
    }

    @Override public String getNome() { return NOME; }

    @Override
    public void executar(Connection conn) throws Exception {
        List<MigracaoStep> steps = buildSteps();
        int total = steps.size();
        log("[SUPERNET] Iniciando " + total + " steps...");

        for (int i = 0; i < total; i++) {
            if (isCancelado()) {
                throw new MigracaoException(NOME, "Cancelado no step " + (i + 1) + "/" + total);
            }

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
                    java.util.List<String> amostras =
                        (java.util.List<String>) ctx.get("amostraErros_" + nome);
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
        log("[SUPERNET] Todos os steps concluídos. Controle retorna ao MigracaoEngine.");
    }

    private List<MigracaoStep> buildSteps() {
        Set<String> sel  = ctx.getConfig().getTabelasSelecionadas();
        boolean     tudo = !ctx.getConfig().temSelecao();
        List<MigracaoStep> steps = new ArrayList<MigracaoStep>();

        boolean comProduto    = tudo || sel.contains("PRODUTO");
        boolean comFornecedor = tudo || sel.contains("FORNECEDORES");
        boolean comCliente    = tudo || sel.contains("CLIENTE");
        boolean comReceber    = tudo || sel.contains("RECEBER");

        // O produto liga por id_fornecedor; o título chega pelo código do cliente. Sem o
        // cadastro migrado não há em quem pendurar nem o produto nem a conta.
        if (comProduto) comFornecedor = true;
        if (comReceber) comCliente    = true;

        if (comProduto || sel.contains("UNIDADE"))    steps.add(new SupernetUnidadeStep());
        if (comProduto || sel.contains("CATEGORIA"))  steps.add(new SupernetCategoriaStep());
        if (comProduto || sel.contains("NCM"))        steps.add(new SupernetNcmStep());
        if (comProduto || sel.contains("CEST"))       steps.add(new SupernetCestStep());
        if (comProduto || sel.contains("FABRICANTE")) steps.add(new SupernetFabricanteStep());
        if (comProduto || sel.contains("CST"))        steps.add(new SupernetCstCfopStep());

        if (comFornecedor)                            steps.add(new SupernetFornecedorStep());
        if (comProduto)                               steps.add(new SupernetProdutoStep());
        if (comCliente)                               steps.add(new SupernetClienteStep());
        if (comReceber)                               steps.add(new SupernetReceberStep());

        // PAGAR não tem step: as tabelas de duplicata de fornecedor do SUPERNET estão vazias.
        if (!tudo && sel.contains("PAGAR")) {
            LOG.warning("[MigracaoSupernet] PAGAR foi marcado na tela, mas o SUPERNET nao tem"
                + " contas a pagar (supernet_fatforn e supernet_pagamtos vazias).");
        }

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

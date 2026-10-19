package br.com.lcsistemas.syspdv.atualsistemas;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.atualsistemas.step.AtCategoriaStep;
import br.com.lcsistemas.syspdv.atualsistemas.step.AtCestStep;
import br.com.lcsistemas.syspdv.atualsistemas.step.AtClienteStep;
import br.com.lcsistemas.syspdv.atualsistemas.step.AtFabricanteStep;
import br.com.lcsistemas.syspdv.atualsistemas.step.AtFornecedorStep;
import br.com.lcsistemas.syspdv.atualsistemas.step.AtNcmStep;
import br.com.lcsistemas.syspdv.atualsistemas.step.AtProdutoStep;
import br.com.lcsistemas.syspdv.atualsistemas.step.AtReceberStep;
import br.com.lcsistemas.syspdv.atualsistemas.step.AtUnidadeStep;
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
 * Estratégia de migração <b>ATUAL SISTEMAS / INTEGRA</b> — origem PostgreSQL
 * ({@code .tar} do {@code pg_dump}), destino lc_sistemas.
 *
 * <p>Base de referência (out/2026): PostgreSQL <b>13.4</b>, schema {@code public}, 211 tabelas,
 * backup de 124 MB. É uma ótica — a {@code cadrec} do sistema é receituário de lente, não
 * contas a receber.
 *
 * <p>Estrutura:
 * <ul>
 *   <li>{@code cadpro} (825) + {@code estsal} — cadastro e a parte da loja (preço, custo,
 *       comissão, estoque, promoção, tributação), ligados pela {@code matricula} e separados
 *       por filial</li>
 *   <li>{@code estgru} (7) &rarr; categoria e {@code formar} (21) &rarr; fabricante, as duas
 *       com tabela própria; unidade, NCM e CEST moram dentro do produto</li>
 *   <li>{@code tabicm} (15) — a regra de ICMS, apontada pelo {@code estsal.decreto}</li>
 *   <li>{@code cadfor} (126) e {@code cadcli} (76) — fornecedor e cliente, com o DDD em coluna
 *       separada do telefone</li>
 *   <li>{@code clidoc} (7) — contas a receber</li>
 * </ul>
 *
 * <p><b>Contas a pagar fica de fora.</b> A {@code fordoc} tem 3.052 parcelas, mas o sistema
 * nunca preenche a baixa: {@code dt_pagamento} é {@code 0001-01-01} nas 3.052 e
 * {@code vr_pago} é zero em todas. É o histórico inteiro desde 2021, R$ 12,1 milhões — migrar
 * isso encheria o contas a pagar do cliente com dívida que já foi quitada. Entra quando houver
 * um relatório do cliente para conferir o que está realmente em aberto.
 *
 * <p>Tudo que o script do setor faz NA ORIGEM (ALTER TABLE + UPDATE com JOIN para criar
 * id_unidade, id_cidade, estoque…) vira mapa em memória; o banco do cliente não é alterado.
 *
 * <p>Isolado em {@code br.com.lcsistemas.syspdv.atualsistemas}.
 */
public class MigracaoAtualSistemas implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoAtualSistemas.class.getName());
    private static final String NOME = "MigracaoAtualSistemas";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final CancelCheck cancelCheck;

    public MigracaoAtualSistemas(MigracaoContext ctx,
                             MigracaoEngine.ProgressListener listener,
                             CancelCheck cancelCheck) {
        this.ctx = ctx; this.listener = listener; this.cancelCheck = cancelCheck;
    }

    @Override public String getNome() { return NOME; }

    @Override
    public void executar(Connection conn) throws Exception {
        List<MigracaoStep> steps = buildSteps();
        int total = steps.size();
        log("[ATUAL] Iniciando " + total + " steps (ATUAL SISTEMAS / INTEGRA wshop → lc_sistemas)...");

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

                MigracaoContext.StepStats st = ctx.getStats().get(nome);
                int insR = st != null ? st.inseridos : 0;
                int ignR = st != null ? st.ignorados : 0;
                int errR = st != null ? st.erros     : 0;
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
        log("[ATUAL] Todos os steps concluídos. Controle retorna ao MigracaoEngine.");
    }

    private List<MigracaoStep> buildSteps() {
        Set<String> sel  = ctx.getConfig().getTabelasSelecionadas();
        boolean     tudo = !ctx.getConfig().temSelecao();
        List<MigracaoStep> steps = new ArrayList<MigracaoStep>();

        boolean comProduto    = tudo || sel.contains("PRODUTO");
        boolean comFornecedor = tudo || sel.contains("FORNECEDORES");
        boolean comCliente    = tudo || sel.contains("CLIENTE");
        boolean comReceber    = tudo || sel.contains("RECEBER");
        // O produto liga por id_fornecedor e o receber por cliente.
        if (comProduto) comFornecedor = true;
        if (comReceber) comCliente = true;

        if (comProduto || sel.contains("UNIDADE"))    steps.add(new AtUnidadeStep());
        if (comProduto || sel.contains("CATEGORIA"))  steps.add(new AtCategoriaStep());
        if (comProduto || sel.contains("FABRICANTE")) steps.add(new AtFabricanteStep());
        if (comProduto || sel.contains("NCM"))        steps.add(new AtNcmStep());
        if (comProduto || sel.contains("CEST"))       steps.add(new AtCestStep());
        if (comFornecedor)                            steps.add(new AtFornecedorStep());
        if (comProduto)                               steps.add(new AtProdutoStep());
        if (comCliente)                               steps.add(new AtClienteStep());
        if (comReceber)                               steps.add(new AtReceberStep());

        steps.add(new AjustePosMigracaoStep());
        steps.add(new AjusteGeralStep());
        if (comProduto || sel.contains("GRUPO_TRIBUTACAO")) steps.add(new GrupoTributacaoStep());

        return steps;
    }

    private boolean isCancelado() { return cancelCheck != null && cancelCheck.isCancelado(); }
    private void log(String msg) { LOG.info(msg); if (listener != null) listener.onLog(msg); }
    private void stepInicio(String n, int a, int t) { if (listener != null) listener.onStepInicio(n, a, t); }
    private void stepConcluido(String n, int ins, int ign, int err, boolean ok) {
        if (listener != null) listener.onStepConcluido(n, ins, ign, err, ok);
    }
}

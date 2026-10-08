package br.com.lcsistemas.syspdv.gestaoloja;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.gestaoloja.step.*;
import br.com.lcsistemas.syspdv.step.AjusteGeralStep;
import br.com.lcsistemas.syspdv.step.AjustePosMigracaoStep;
import br.com.lcsistemas.syspdv.step.GrupoTributacaoStep;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Estratégia de migração <b>GESTÃO LOJA / GC Sistemas</b> — origem PostgreSQL
 * ({@code .backup} do {@code pg_dump} custom), destino lc_sistemas.
 *
 * <p>O backup do banco de referência é PostgreSQL <b>9.6</b>, schema {@code public}, 217
 * tabelas. Toda coluna tem sufixo da tabela: {@code _cli}, {@code _prod}, {@code _car}.
 *
 * <p>Tabelas: {@code produto} (com estoque em {@code estoque} e tributação em
 * {@code regrafiscal}), os lookups em {@code unidade}, {@code secao}, {@code grupo} e
 * {@code marca}, {@code fornecedor}, {@code cliente} e o financeiro em {@code ctasrec}.
 *
 * <p>Tudo que o script do setor faz NA ORIGEM (ALTER TABLE + UPDATE com JOIN para criar
 * id_unidade, estoque, id_cidade…) vira mapa em memória; o banco do cliente não é alterado.
 *
 * <p><b>Contas a pagar ainda não entra.</b> A {@code ctaspag} existe e tem 58 títulos em
 * aberto no banco de referência, com a mesma estrutura do receber — falta só o relatório do
 * cliente para conferir os valores antes de migrar dinheiro.
 *
 * <p>Isolado em {@code br.com.lcsistemas.syspdv.gestaoloja}.
 */
public class MigracaoGestaoLoja implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoGestaoLoja.class.getName());
    private static final String NOME = "MigracaoGestaoLoja";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final CancelCheck cancelCheck;

    public MigracaoGestaoLoja(MigracaoContext ctx,
                              MigracaoEngine.ProgressListener listener,
                              CancelCheck cancelCheck) {
        this.ctx = ctx; this.listener = listener; this.cancelCheck = cancelCheck;
    }

    @Override public String getNome() { return NOME; }

    @Override
    public void executar(Connection conn) throws Exception {
        List<MigracaoStep> steps = buildSteps();
        int total = steps.size();
        log("[GC] Iniciando " + total + " steps (Gestão Loja / GC PostgreSQL → lc_sistemas)...");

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
        log("[GC] Todos os steps concluídos. Controle retorna ao MigracaoEngine.");
    }

    private List<MigracaoStep> buildSteps() {
        Set<String> sel  = ctx.getConfig().getTabelasSelecionadas();
        boolean     tudo = !ctx.getConfig().temSelecao();
        List<MigracaoStep> steps = new ArrayList<MigracaoStep>();

        boolean comProduto    = tudo || sel.contains("PRODUTO");
        boolean comFornecedor = tudo || sel.contains("FORNECEDORES");
        boolean comCliente    = tudo || sel.contains("CLIENTE");
        boolean comReceber    = tudo || sel.contains("RECEBER");
        // O produto liga por id_fornecedor e o receber por cliente: as dependências entram junto.
        if (comProduto) comFornecedor = true;
        if (comReceber) comCliente = true;

        if (comProduto || sel.contains("UNIDADE"))      steps.add(new GcUnidadeStep());
        if (comProduto || sel.contains("CATEGORIA"))    steps.add(new GcCategoriaStep());
        if (comProduto || sel.contains("FABRICANTE"))   steps.add(new GcMarcaStep());
        if (comProduto || sel.contains("NCM") || sel.contains("CEST")) steps.add(new GcFiscalStep());
        if (comFornecedor)                              steps.add(new GcFornecedorStep());
        if (comProduto)                                 steps.add(new GcProdutoStep());
        if (comCliente)                                 steps.add(new GcClienteStep());
        if (comReceber)                                 steps.add(new GcReceberStep());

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

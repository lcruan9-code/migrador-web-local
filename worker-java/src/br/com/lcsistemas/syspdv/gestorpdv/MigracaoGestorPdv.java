package br.com.lcsistemas.syspdv.gestorpdv;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.gestorpdv.step.*;
import br.com.lcsistemas.syspdv.step.AjusteGeralStep;
import br.com.lcsistemas.syspdv.step.AjustePosMigracaoStep;
import br.com.lcsistemas.syspdv.step.GrupoTributacaoStep;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Estrategia de migracao GESTOR PDV - origem <b>SQLite</b>, destino lc_sistemas.
 *
 * <p>O sistema e um app de PDV que guarda tudo num arquivo SQLite ({@code pdv.db}). O worker
 * abre o arquivo direto, em somente leitura (ver
 * {@code br.com.lcsistemas.syspdv.sqlite.ConexaoSqlite}) — sem servidor, sem restore.
 *
 * <p>Tabelas: {@code produtos} (com categoria e unidade em texto dentro do proprio cadastro),
 * {@code clientes} e {@code vendas}. O acompanha um {@code Databases.db}, que e' so' o indice
 * do app e vem vazio — o banco que interessa e' o {@code pdv.db}.
 *
 * <p><b>O contas a receber e' a venda fiado.</b> Nao existe tabela de titulo: o que o cliente
 * deve e' a venda com {@code is_credit_sale = 1} que ainda nao foi quitada. Ver
 * {@code GpReceberStep}.
 *
 * <p><b>Sem fornecedor e sem contas a pagar</b>: o sistema nao tem esses cadastros.
 *
 * <p>Isolado em {@code br.com.lcsistemas.syspdv.gestorpdv}.
 */
public class MigracaoGestorPdv implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoGestorPdv.class.getName());
    private static final String NOME = "MigracaoGestorPdv";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final CancelCheck cancelCheck;

    public MigracaoGestorPdv(MigracaoContext ctx,
                       MigracaoEngine.ProgressListener listener,
                       CancelCheck cancelCheck) {
        this.ctx = ctx; this.listener = listener; this.cancelCheck = cancelCheck;
    }

    @Override public String getNome() { return NOME; }

    @Override
    public void executar(Connection conn) throws Exception {
        List<MigracaoStep> steps = buildSteps();
        int total = steps.size();
        log("[GESTOR PDV] Iniciando " + total + " steps (ECO CENTAURO Firebird → lc_sistemas)...");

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
        log("[GESTOR PDV] Todos os steps concluídos. Controle retorna ao MigracaoEngine.");
    }

    private List<MigracaoStep> buildSteps() {
        Set<String> sel  = ctx.getConfig().getTabelasSelecionadas();
        boolean     tudo = !ctx.getConfig().temSelecao();
        List<MigracaoStep> steps = new ArrayList<MigracaoStep>();

        boolean comProduto    = tudo || sel.contains("PRODUTO");
        boolean comCliente    = tudo || sel.contains("CLIENTE");
        boolean comReceber    = tudo || sel.contains("RECEBER");

        // Dependência: CLIENTE p/ RECEBER (o título casa pelo id_cliente da origem)
        if (comReceber) comCliente = true;

        if (comProduto || sel.contains("CATEGORIA"))    steps.add(new GpCategoriaStep());
        if (comProduto || sel.contains("UNIDADE"))      steps.add(new GpUnidadeStep());
        if (comProduto)                                 steps.add(new GpProdutoStep());
        if (comCliente)                                 steps.add(new GpClienteStep());
        if (comReceber)                                 steps.add(new GpReceberStep());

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

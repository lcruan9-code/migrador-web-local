package br.com.lcsistemas.syspdv.plana;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.plana.step.*;
import br.com.lcsistemas.syspdv.step.AjusteGeralStep;
import br.com.lcsistemas.syspdv.step.AjustePosMigracaoStep;
import br.com.lcsistemas.syspdv.step.GrupoTributacaoStep;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Estratégia de migração <b>PLANA SISTEMAS (Morpheus)</b> — origem Firebird, destino lc_sistemas.
 *
 * <p>Tabelas: {@code ITEM} (produto, com unidade e grupo dentro), {@code GRUPO} (categoria),
 * {@code FORNECEDOR}, {@code CLIENTE}, {@code ESTOQUE} (saldo por loja), {@code TRIBUTACAO}
 * (de onde sai o CST) e o financeiro em {@code RECEBER} / {@code PAGAR}.
 *
 * <p>Duas diferenças em relação ao script do setor, por causa do que o banco do cliente mostrou:
 * o contas a receber <b>não filtra por loja</b> (os 62 títulos em aberto estão na loja 99, e o
 * filtro {@code loja = 1} do script traria zero) e o <b>contas a pagar passou a ser migrado</b>
 * (o script criava a ligação e parava).
 *
 * <p>Isolado em {@code br.com.lcsistemas.syspdv.plana}.
 */
public class MigracaoPlana implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoPlana.class.getName());
    private static final String NOME = "MigracaoPlana";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final CancelCheck cancelCheck;

    public MigracaoPlana(MigracaoContext ctx,
                       MigracaoEngine.ProgressListener listener,
                       CancelCheck cancelCheck) {
        this.ctx = ctx; this.listener = listener; this.cancelCheck = cancelCheck;
    }

    @Override public String getNome() { return NOME; }

    @Override
    public void executar(Connection conn) throws Exception {
        List<MigracaoStep> steps = buildSteps();
        int total = steps.size();
        log("[PLANA] Iniciando " + total + " steps (NexusDB -> lc_sistemas)...");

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
        log("[PLANA] Todos os steps concluídos. Controle retorna ao MigracaoEngine.");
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
        // o produto liga por id_fornecedor, o receber por cliente e o pagar por fornecedor
        if (comProduto || comPagar) comFornecedor = true;
        if (comReceber) comCliente = true;

        if (comFornecedor)                            steps.add(new PlanaFornecedorStep());
        if (comProduto || sel.contains("CATEGORIA"))  steps.add(new PlanaCategoriaStep());
        if (comProduto || sel.contains("UNIDADE"))    steps.add(new PlanaUnidadeStep());
        if (comProduto || sel.contains("NCM"))        steps.add(new PlanaNcmStep());
        if (comProduto || sel.contains("CEST"))       steps.add(new PlanaCestStep());
        if (comProduto)                               steps.add(new PlanaProdutoStep());
        if (comCliente)                               steps.add(new PlanaClienteStep());
        if (comReceber)                               steps.add(new PlanaReceberStep());
        if (comPagar)                                 steps.add(new PlanaPagarStep());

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

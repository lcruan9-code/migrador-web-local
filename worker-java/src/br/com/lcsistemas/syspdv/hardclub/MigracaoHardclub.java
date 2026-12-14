package br.com.lcsistemas.syspdv.hardclub;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.hardclub.step.*;
import br.com.lcsistemas.syspdv.step.AjusteGeralStep;
import br.com.lcsistemas.syspdv.step.AjustePosMigracaoStep;
import br.com.lcsistemas.syspdv.step.GrupoTributacaoStep;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * HARDCLUB AUTOMAÇÃO (farmácia; dump MySQL 5.5 do banco {@code cumbica}) → lc_sistemas.
 *
 * <p>PRODUTO (cadprod) + lookups, FORNECEDOR, CONVÊNIO (empconv) + CLIENTE (funcconv) +
 * vínculo, RECEBER (pdvconv em aberto, agrupado por documento) e PAGAR (duplicatas em
 * aberto). Isolado em {@code br.com.lcsistemas.syspdv.hardclub}.
 */
public class MigracaoHardclub implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoHardclub.class.getName());
    private static final String NOME = "MigracaoHardclub";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final CancelCheck cancelCheck;

    public MigracaoHardclub(MigracaoContext ctx,
                            MigracaoEngine.ProgressListener listener,
                            CancelCheck cancelCheck) {
        this.ctx = ctx; this.listener = listener; this.cancelCheck = cancelCheck;
    }

    @Override public String getNome() { return NOME; }

    @Override
    public void executar(Connection conn) throws Exception {
        List<MigracaoStep> steps = buildSteps();
        int total = steps.size();
        log("[HARDCLUB] Iniciando " + total + " steps (dump MySQL → lc_sistemas)...");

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

                MigracaoContext.StepStats st = ctx.getStats().get(nome);
                int ins = st != null ? st.inseridos : 0;
                int ign = st != null ? st.ignorados : 0;
                int err = st != null ? st.erros     : 0;
                log("[Step " + (i + 1) + "/" + total + "] " + nome
                    + " — OK. inseridos=" + ins + " ignorados=" + ign + " erros=" + err);
                logAmostras(i + 1, total, nome);
                stepConcluido(nome, ins, ign, err, true);
            } catch (MigracaoException e) {
                log("[Step " + (i + 1) + "/" + total + "] " + nome + " — FALHOU: "
                    + e.getMessage());
                try { ctx.getDestinoConn().rollback(); } catch (Exception rb) { /* ignora */ }
                step.rollback(ctx);
                stepConcluido(nome, 0, 0, 0, false);
                throw new MigracaoException(NOME,
                    "Migração interrompida em '" + nome + "': " + e.getMessage(), e);
            } finally {
                step.cleanup(ctx);
            }
        }
        log("[HARDCLUB] Todos os steps concluídos. Controle retorna ao MigracaoEngine.");
    }

    /** A amostra sai mesmo sem erro: o PagarStep usa ela para o aviso das baixas paradas. */
    private void logAmostras(int i, int total, String nome) {
        @SuppressWarnings("unchecked")
        List<String> amostras = (List<String>) ctx.get("amostraErros_" + nome);
        if (amostras == null || amostras.isEmpty()) return;
        log("[Step " + i + "/" + total + "] " + nome + " — " + amostras.size() + " aviso(s):");
        for (String em : amostras) log("    • " + em);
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
        // Receber depende do cliente (e do convênio da empresa); pagar, do fornecedor.
        if (comReceber) comCliente = true;
        if (comPagar)   comFornecedor = true;

        if (comProduto || sel.contains("CATEGORIA"))  steps.add(new HardclubCategoriaStep());
        if (comProduto || sel.contains("FABRICANTE")) steps.add(new HardclubFabricanteStep());
        if (comProduto || sel.contains("UNIDADE"))    steps.add(new HardclubUnidadeStep());
        if (comProduto || sel.contains("NCM"))        steps.add(new HardclubNcmStep());
        if (comFornecedor)                            steps.add(new HardclubFornecedorStep());
        if (comProduto)                               steps.add(new HardclubProdutoStep());
        if (comCliente) {
            steps.add(new HardclubConvenioStep());
            steps.add(new HardclubClienteStep());
            steps.add(new HardclubConvenioClienteStep());
        }
        if (comReceber)                               steps.add(new HardclubReceberStep());
        if (comPagar)                                 steps.add(new HardclubPagarStep());

        steps.add(new AjustePosMigracaoStep());
        steps.add(new AjusteGeralStep());
        if (comProduto || sel.contains("GRUPO_TRIBUTACAO")) steps.add(new GrupoTributacaoStep());
        return steps;
    }

    private boolean isCancelado() { return cancelCheck != null && cancelCheck.isCancelado(); }
    private void log(String msg) { LOG.info(msg); if (listener != null) listener.onLog(msg); }
    private void stepInicio(String n, int a, int t) {
        if (listener != null) listener.onStepInicio(n, a, t);
    }
    private void stepConcluido(String n, int ins, int ign, int err, boolean ok) {
        if (listener != null) listener.onStepConcluido(n, ins, ign, err, ok);
    }
}

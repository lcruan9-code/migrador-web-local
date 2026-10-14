package br.com.lcsistemas.syspdv.siac;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.siac.step.*;
import br.com.lcsistemas.syspdv.step.AjusteGeralStep;
import br.com.lcsistemas.syspdv.step.AjustePosMigracaoStep;
import br.com.lcsistemas.syspdv.step.GrupoTributacaoStep;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Estratégia de migração <b>SIAC</b> — origem <b>DBF</b> (FoxPro/dBase), destino lc_sistemas.
 *
 * <p>Primeiro sistema do worker em DBF: não há servidor nem driver, a pasta com os
 * {@code .DBF} é o banco e quem lê é o {@code br.com.lcsistemas.syspdv.dbf}. Na pasta de
 * referência são 164 tabelas, 103 delas vazias.
 *
 * <p>Tabelas que interessam: {@code SACMERC} (produto, com até 4 códigos de barras no mesmo
 * registro), {@code SACGRUPO} (categoria), {@code SACCLI} (cliente), {@code SACFORN}
 * (fornecedor), {@code SACDUPR} (contas a receber), {@code SACDUPP} (contas a pagar) e
 * {@code SACCID} (municípios por IBGE).
 *
 * <p><b>O dump de referência é de estrutura, não de dados.</b> A {@code SACCLI} tem um único
 * registro, que é o consumidor de balcão; a {@code SACFORN} está vazia; a {@code SACDUPP} está
 * toda baixada; e os 3.386 títulos abertos do a receber são todos do balcão. Produto e
 * categoria, sim, têm dado de verdade (1.532 e 38). O mapeamento do financeiro e do
 * fornecedor vem da estrutura das tabelas e ainda não foi conferido contra números de cliente.
 *
 * <p>Isolado em {@code br.com.lcsistemas.syspdv.siac}.
 */
public class MigracaoSiac implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoSiac.class.getName());
    private static final String NOME = "MigracaoSiac";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final CancelCheck cancelCheck;

    public MigracaoSiac(MigracaoContext ctx,
                        MigracaoEngine.ProgressListener listener,
                        CancelCheck cancelCheck) {
        this.ctx = ctx; this.listener = listener; this.cancelCheck = cancelCheck;
    }

    @Override public String getNome() { return NOME; }

    @Override
    public void executar(Connection conn) throws Exception {
        List<MigracaoStep> steps = buildSteps();
        int total = steps.size();
        log("[SIAC] Iniciando " + total + " steps (SIAC .DBF → lc_sistemas)...");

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
        log("[SIAC] Todos os steps concluídos. Controle retorna ao MigracaoEngine.");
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

        // O título só existe com o dono.
        if (comReceber) comCliente = true;
        if (comPagar)   comFornecedor = true;

        if (comProduto || sel.contains("UNIDADE"))   steps.add(new SiacUnidadeStep());
        if (comProduto || sel.contains("NCM"))       steps.add(new SiacNcmStep());
        if (comProduto || sel.contains("CEST"))      steps.add(new SiacCestStep());
        if (comProduto || sel.contains("CATEGORIA")) steps.add(new SiacCategoriaStep());
        if (comFornecedor)                           steps.add(new SiacFornecedorStep());
        if (comProduto)                              steps.add(new SiacProdutoStep());
        if (comCliente)                              steps.add(new SiacClienteStep());
        if (comReceber)                              steps.add(new SiacReceberStep());
        if (comPagar)                                steps.add(new SiacPagarStep());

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

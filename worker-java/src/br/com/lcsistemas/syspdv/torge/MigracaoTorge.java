package br.com.lcsistemas.syspdv.torge;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.step.AjusteGeralStep;
import br.com.lcsistemas.syspdv.step.AjustePosMigracaoStep;
import br.com.lcsistemas.syspdv.step.GrupoTributacaoStep;
import br.com.lcsistemas.syspdv.torge.step.*;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Estratégia de migração <b>TORGE</b> — origem SQLite <b>mais</b> os relatórios do sistema
 * online, tudo num ZIP só.
 *
 * <p>O TORGE é metade online, metade PDV local, e nenhuma metade tem o cadastro inteiro. O que
 * o operador envia é um ZIP com quatro arquivos que se completam:
 *
 * <table><caption>De onde vem cada coisa</caption>
 *   <tr><td>produto, cliente</td><td>{@code TorgeDB.db} (SQLite do PDV)</td></tr>
 *   <tr><td>preço de custo</td><td>{@code ListagemProdutos.csv} — o SQLite não tem</td></tr>
 *   <tr><td>contas a receber</td><td>{@code ContasReceber.csv} — o SQLite não tem</td></tr>
 *   <tr><td>fornecedor</td><td>relatório em {@code .pdf} — no SQLite não existe nem a tabela</td></tr>
 * </table>
 *
 * <p>Quem abre o banco é o caminho normal de SQLite do engine; os companheiros ficam na mesma
 * pasta e são achados pela {@link PastaTorge}. Relatório que não vier no ZIP faz o step
 * correspondente migrar zero com aviso no log — produto e cliente saem do mesmo jeito.
 *
 * <p><b>O que o TORGE não entrega de jeito nenhum:</b> categoria (o filtro do relatório mostra
 * que o dado existe no online, mas nada exportado o traz) e contas a pagar.
 *
 * <p>Isolado em {@code br.com.lcsistemas.syspdv.torge}.
 */
public class MigracaoTorge implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoTorge.class.getName());
    private static final String NOME = "MigracaoTorge";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final CancelCheck cancelCheck;

    public MigracaoTorge(MigracaoContext ctx,
                         MigracaoEngine.ProgressListener listener,
                         CancelCheck cancelCheck) {
        this.ctx = ctx; this.listener = listener; this.cancelCheck = cancelCheck;
    }

    @Override public String getNome() { return NOME; }

    @Override
    public void executar(Connection conn) throws Exception {
        List<MigracaoStep> steps = buildSteps();
        int total = steps.size();
        log("[TORGE] Iniciando " + total + " steps (SQLite + relatorios → lc_sistemas)...");

        PastaTorge pasta = PastaTorge.abrir(ctx.getConfig().getFbArquivo());
        ctx.put("pastaTorge", pasta);
        log("[TORGE] No ZIP: receber=" + sim(pasta.receber())
            + ", custo=" + sim(pasta.produtos())
            + ", fornecedores=" + sim(pasta.fornecedores()) + ".");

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
        log("[TORGE] Todos os steps concluídos. Controle retorna ao MigracaoEngine.");
    }

    private List<MigracaoStep> buildSteps() {
        Set<String> sel  = ctx.getConfig().getTabelasSelecionadas();
        boolean     tudo = !ctx.getConfig().temSelecao();
        List<MigracaoStep> steps = new ArrayList<MigracaoStep>();

        boolean comProduto    = tudo || sel.contains("PRODUTO");
        boolean comFornecedor = tudo || sel.contains("FORNECEDORES");
        boolean comCliente    = tudo || sel.contains("CLIENTE");
        boolean comReceber    = tudo || sel.contains("RECEBER");

        // O título só existe com o dono — e aqui o dono é achado pelo NOME.
        if (comReceber) comCliente = true;

        if (comProduto || sel.contains("UNIDADE")) steps.add(new TorgeUnidadeStep());
        if (comProduto || sel.contains("NCM"))     steps.add(new TorgeNcmStep());
        if (comProduto || sel.contains("CEST"))    steps.add(new TorgeCestStep());
        if (comFornecedor)                         steps.add(new TorgeFornecedorStep());
        if (comProduto)                            steps.add(new TorgeProdutoStep());
        if (comCliente)                            steps.add(new TorgeClienteStep());
        if (comReceber)                            steps.add(new TorgeReceberStep());

        steps.add(new AjustePosMigracaoStep());
        steps.add(new AjusteGeralStep());
        if (comProduto || sel.contains("GRUPO_TRIBUTACAO")) steps.add(new GrupoTributacaoStep());

        return steps;
    }

    private static String sim(java.io.File f) { return f == null ? "NAO" : f.getName(); }

    private boolean isCancelado() { return cancelCheck != null && cancelCheck.isCancelado(); }
    private void log(String msg) { LOG.info(msg); if (listener != null) listener.onLog(msg); }
    private void stepInicio(String n, int a, int t) { if (listener != null) listener.onStepInicio(n, a, t); }
    private void stepConcluido(String n, int ins, int ign, int err, boolean ok) {
        if (listener != null) listener.onStepConcluido(n, ins, ign, err, ok);
    }
}

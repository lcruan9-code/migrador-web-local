package br.com.lcsistemas.syspdv.neopdv;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.neopdv.step.*;
import br.com.lcsistemas.syspdv.step.AjusteGeralStep;
import br.com.lcsistemas.syspdv.step.AjustePosMigracaoStep;
import br.com.lcsistemas.syspdv.step.GrupoTributacaoStep;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Estratégia de migração <b>NEOPDV</b> — origem Firebird 2.5 (ODS 11.2), destino lc_sistemas.
 *
 * <p>Tabelas: {@code PRODUTO} (+ {@code PRODUTO_CODOPCIONAL} com os códigos de barras,
 * {@code GRADE}/{@code CORES} com as variações, {@code ESTOQUE}, {@code DEPARTAMENTO},
 * {@code NCM}), {@code FORNECEDOR}, {@code CLIENTE} (+ {@code MUNICIPIO} para o endereço por
 * IBGE) e {@code FLUXOCAIXA}, que é o livro-caixa e guarda receber e pagar na mesma tabela.
 *
 * <p>Três decisões que fogem do script do setor, todas por causa do que o banco mostra:
 * <ul>
 *   <li><b>um produto do LC por código de barras</b> — pedido do cliente, e o estoque fica só
 *       na primeira linha para não multiplicar o inventário ({@link NeoProdutoStep});</li>
 *   <li><b>categoria vem do DEPARTAMENTO</b>, não da SECAO, que é dado de exemplo de fábrica
 *       ({@link NeoCategoriaStep});</li>
 *   <li><b>telefone em campo próprio</b>, não só na observação.</li>
 * </ul>
 *
 * <p>Tributação pelo regime do portal: a origem não tem CST ({@link NeoProdutoStep}).
 *
 * <p>Isolado em {@code br.com.lcsistemas.syspdv.neopdv}.
 */
public class MigracaoNeopdv implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoNeopdv.class.getName());
    private static final String NOME = "MigracaoNeopdv";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final CancelCheck cancelCheck;

    public MigracaoNeopdv(MigracaoContext ctx,
                          MigracaoEngine.ProgressListener listener,
                          CancelCheck cancelCheck) {
        this.ctx = ctx; this.listener = listener; this.cancelCheck = cancelCheck;
    }

    @Override public String getNome() { return NOME; }

    @Override
    public void executar(Connection conn) throws Exception {
        List<MigracaoStep> steps = buildSteps();
        int total = steps.size();
        log("[NEOPDV] Iniciando " + total + " steps (NEOPDV Firebird → lc_sistemas)...");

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
        log("[NEOPDV] Todos os steps concluídos. Controle retorna ao MigracaoEngine.");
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

        // O produto liga em fornecedor; o título só existe com o dono.
        if (comProduto) comFornecedor = true;
        if (comReceber) comCliente = true;
        if (comPagar)   comFornecedor = true;

        if (comProduto || sel.contains("UNIDADE"))   steps.add(new NeoUnidadeStep());
        if (comProduto || sel.contains("NCM"))       steps.add(new NeoNcmStep());
        if (comProduto || sel.contains("CATEGORIA")) steps.add(new NeoCategoriaStep());
        if (comFornecedor)                           steps.add(new NeoFornecedorStep());
        if (comProduto)                              steps.add(new NeoProdutoStep());
        if (comCliente)                              steps.add(new NeoClienteStep());
        if (comReceber)                              steps.add(new NeoReceberStep());
        if (comPagar)                                steps.add(new NeoPagarStep());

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

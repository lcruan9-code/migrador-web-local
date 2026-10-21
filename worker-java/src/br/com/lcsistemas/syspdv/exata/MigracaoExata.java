package br.com.lcsistemas.syspdv.exata;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.exata.step.ExCategoriaStep;
import br.com.lcsistemas.syspdv.exata.step.ExCestStep;
import br.com.lcsistemas.syspdv.exata.step.ExClienteStep;
import br.com.lcsistemas.syspdv.exata.step.ExFornecedorStep;
import br.com.lcsistemas.syspdv.exata.step.ExNcmStep;
import br.com.lcsistemas.syspdv.exata.step.ExProdutoStep;
import br.com.lcsistemas.syspdv.exata.step.ExPagarStep;
import br.com.lcsistemas.syspdv.exata.step.ExReceberStep;
import br.com.lcsistemas.syspdv.exata.step.ExUnidadeStep;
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
 * Estratégia de migração <b>EXATA</b> &mdash; origem Firebird ({@code .fdb}), destino
 * lc_sistemas.
 *
 * <p>Base de referência (out/2026): Firebird <b>ODS 12</b> (engine 3.0), 44,7 MB. Fábrica de
 * água de coco: catálogo curto, volume alto.
 *
 * <p>Estrutura:
 * <ul>
 *   <li>{@code PRODUTO} (34) &mdash; cadastro, preço, tributação e estoque na mesma linha</li>
 *   <li>{@code GRUPO} (3) &rarr; categoria; unidade, NCM e CEST moram dentro do produto</li>
 *   <li>{@code PESSOA} (1.646) &mdash; <b>cliente e fornecedor na mesma tabela</b>, separados
 *       pelas colunas de papel {@code CLI} e {@code FORN}: 1.002 clientes e 647 fornecedores,
 *       com 3 cadastros que são as duas coisas e entram nos dois</li>
 *   <li>{@code CRECEBER} (837, 180 em aberto) e {@code CPAGAR} (1.327, 383 em aberto)</li>
 * </ul>
 *
 * <p>Tudo que o script do setor faz NA ORIGEM (ALTER TABLE + UPDATE com JOIN para criar
 * id_categoria, id_unidade, id_cst, id_cidade…) vira mapa em memória; o banco do cliente não é
 * alterado.
 *
 * <p>Isolado em {@code br.com.lcsistemas.syspdv.exata}.
 */
public class MigracaoExata implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoExata.class.getName());
    private static final String NOME = "MigracaoExata";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final CancelCheck cancelCheck;

    public MigracaoExata(MigracaoContext ctx,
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
        log("[TEK] Todos os steps concluídos. Controle retorna ao MigracaoEngine.");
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
        // O produto liga por id_fornecedor, o receber por cliente e o pagar por fornecedor.
        if (comProduto) comFornecedor = true;
        if (comReceber) comCliente = true;
        if (comPagar)   comFornecedor = true;

        if (comProduto || sel.contains("UNIDADE"))    steps.add(new ExUnidadeStep());
        if (comProduto || sel.contains("CATEGORIA"))  steps.add(new ExCategoriaStep());
        if (comProduto || sel.contains("NCM"))        steps.add(new ExNcmStep());
        if (comProduto || sel.contains("CEST"))       steps.add(new ExCestStep());
        if (comFornecedor)                            steps.add(new ExFornecedorStep());
        if (comProduto)                               steps.add(new ExProdutoStep());
        if (comCliente)                               steps.add(new ExClienteStep());
        if (comReceber)                               steps.add(new ExReceberStep());
        if (comPagar)                                 steps.add(new ExPagarStep());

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

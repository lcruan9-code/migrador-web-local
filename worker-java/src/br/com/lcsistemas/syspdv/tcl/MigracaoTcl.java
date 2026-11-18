package br.com.lcsistemas.syspdv.tcl;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.step.*;
import br.com.lcsistemas.syspdv.tcl.step.*;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Estratégia de migração <b>TCL ERP</b> — origem MySQL via dump {@code .sql} (schema
 * {@code tclerp}, dump SQLyog de MySQL 5.1 restaurado em container 5.7), destino lc_sistemas.
 *
 * <p>Cadastro: {@code unidade_produto} → unidade; {@code produto_categoria} → categoria;
 * {@code produto_marca} → fabricante; {@code ncm} (só o que o produto usa) → ncm;
 * {@code produto.CODIGO_CEST} → cest; {@code fornecedor}+{@code pessoa} → fornecedor;
 * {@code cliente}+{@code pessoa} → cliente; {@code produto} + preço + estoque → produto.
 * Financeiro: {@code fin_parcela_receber} → receber (só com saldo) e
 * {@code fin_parcela_pagar} → pagar.
 *
 * <p><b>Ligações por ID, nunca por nome.</b> O script do setor liga título a cliente e a
 * fornecedor por {@code nome}; medido na base real há 2 nomes de fornecedor repetidos, e
 * {@code fin_lancamento_pagar.ID_FORNECEDOR} é {@code fornecedor.ID} (não {@code pessoa.ID}),
 * o que sozinho desviaria 3.031 dos 4.150 lançamentos. Ver {@link TclPagarStep}.
 *
 * <p><b>Tributação</b> lida das tabelas {@code tribut_*} da origem, ramificando por regime do
 * portal (CSOSN para SIMPLES, CST para NORMAL) — ver {@link TclTributacao}.
 *
 * <p>Dependências: RECEBER→CLIENTE, PAGAR→FORNECEDOR, PRODUTO→(unidade, categoria,
 * fabricante, ncm, cest, cst, fornecedor).
 */
public class MigracaoTcl implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoTcl.class.getName());
    private static final String NOME = "MigracaoTcl";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final CancelCheck cancelCheck;

    public MigracaoTcl(MigracaoContext ctx, MigracaoEngine.ProgressListener listener,
                       CancelCheck cancelCheck) {
        this.ctx = ctx; this.listener = listener; this.cancelCheck = cancelCheck;
    }

    @Override public String getNome() { return NOME; }

    @Override
    public void executar(Connection conn) throws Exception {
        List<MigracaoStep> steps = buildSteps();
        int total = steps.size();
        log("[TCL] Iniciando " + total + " steps (TCL ERP MySQL dump → lc_sistemas)...");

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
                    List<String> amostras = (List<String>) ctx.get("amostraErros_" + nome);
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
        log("[TCL] Todos os steps concluídos. Controle retorna ao MigracaoEngine.");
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

        // O título precisa da contraparte, e o produto precisa do fornecedor da última compra.
        if (comReceber) comCliente    = true;
        if (comPagar)   comFornecedor = true;
        if (comProduto) comFornecedor = true;

        if (comProduto || sel.contains("UNIDADE"))    steps.add(new TclUnidadeStep());
        if (comProduto || sel.contains("CATEGORIA"))  steps.add(new TclCategoriaStep());
        if (comProduto || sel.contains("FABRICANTE")) steps.add(new TclFabricanteStep());
        if (comProduto || sel.contains("NCM"))        steps.add(new TclNcmStep());
        if (comProduto || sel.contains("CEST"))       steps.add(new TclCestStep());
        if (comProduto || sel.contains("CST"))        steps.add(new TclCstCfopStep());

        if (comFornecedor)                            steps.add(new TclFornecedorStep());
        if (comProduto)                               steps.add(new TclProdutoStep());
        if (comCliente)                               steps.add(new TclClienteStep());
        if (comReceber)                               steps.add(new TclReceberStep());
        if (comPagar)                                 steps.add(new TclPagarStep());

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

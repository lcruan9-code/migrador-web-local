package br.com.lcsistemas.syspdv.ssrestro;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.ssrestro.step.*;
import br.com.lcsistemas.syspdv.step.AjusteGeralStep;
import br.com.lcsistemas.syspdv.step.AjustePosMigracaoStep;
import br.com.lcsistemas.syspdv.step.GrupoTributacaoStep;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Estratégia de migração SS RESTRO — origem <b>SQL Server</b> (.bak, schema dbo), destino
 * {@code lc_sistemas}.
 *
 * <p>É o sistema de um <b>restaurante</b>: o grosso do banco é movimento de salão (99.646
 * pedidos e 123.815 itens na base de referência) e nada disso é migrado — migra-se cadastro e
 * financeiro em aberto, como em todo sistema da casa.
 *
 * <p>Tabelas de origem: {@code Produtos} → produto (com o saldo do último inventário de
 * {@code Produtos_Inventários}), {@code Categorias} → categoria, {@code Setores} →
 * subcategoria, {@code Produtos.UNA} → unidade, {@code Clientes} → cliente,
 * {@code Fornecedores} → fornecedor, e {@code Contas} ⋈ {@code Lançamentos} ⋈
 * {@code Históricos} → receber <i>e</i> pagar, separados pela natureza do histórico.
 *
 * <p><b>Sem NcmStep, CestStep e FabricanteStep de propósito:</b> esta origem não tem NCM, CEST,
 * CST, CSOSN nem cadastro de marca em nenhuma das 109 tabelas. Ver
 * {@link SsrestroProdutoStep}.
 *
 * <p>Isolado em {@code br.com.lcsistemas.syspdv.ssrestro} — só o {@code StepBase} e os steps
 * compartilhados de fechamento são reaproveitados (contrato, seção 6).
 */
public class MigracaoSsrestro implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoSsrestro.class.getName());
    private static final String NOME = "MigracaoSsrestro";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final CancelCheck cancelCheck;

    public MigracaoSsrestro(MigracaoContext ctx,
                            MigracaoEngine.ProgressListener listener,
                            CancelCheck cancelCheck) {
        this.ctx = ctx; this.listener = listener; this.cancelCheck = cancelCheck;
    }

    @Override public String getNome() { return NOME; }

    @Override
    public void executar(Connection conn) throws Exception {
        List<MigracaoStep> steps = buildSteps();
        int total = steps.size();
        log("[SS RESTRO] Iniciando " + total + " steps (SS RESTRO SQL Server -> lc_sistemas)...");

        for (int i = 0; i < total; i++) {
            if (isCancelado()) throw new MigracaoException(NOME, "Cancelado no step " + (i + 1) + "/" + total);

            MigracaoStep step = steps.get(i);
            String nome = step.getNome();
            stepInicio(nome, i + 1, total);
            log("[Step " + (i + 1) + "/" + total + "] " + nome + " - executando...");

            try {
                step.prepare(ctx);
                step.execute(ctx);
                ctx.getDestinoConn().commit();

                MigracaoContext.StepStats st = ctx.getStats().get(nome);
                int insR = st != null ? st.inseridos : 0;
                int ignR = st != null ? st.ignorados : 0;
                int errR = st != null ? st.erros     : 0;
                log("[Step " + (i + 1) + "/" + total + "] " + nome
                    + " - OK. inseridos=" + insR + " ignorados=" + ignR + " erros=" + errR);

                if (errR > 0) {
                    @SuppressWarnings("unchecked")
                    List<String> amostras = (List<String>) ctx.get("amostraErros_" + nome);
                    if (amostras != null && !amostras.isEmpty()) {
                        log("[Step " + (i + 1) + "/" + total + "] " + nome
                            + " - Amostra dos primeiros " + amostras.size() + " erro(s):");
                        for (String em : amostras) log("    - " + em);
                    }
                }
                stepConcluido(nome, insR, ignR, errR, true);

            } catch (MigracaoException e) {
                log("[Step " + (i + 1) + "/" + total + "] " + nome + " - FALHOU: " + e.getMessage());
                try { ctx.getDestinoConn().rollback(); } catch (Exception rb) { /* ignora */ }
                step.rollback(ctx);
                stepConcluido(nome, 0, 0, 0, false);
                step.cleanup(ctx);
                throw new MigracaoException(NOME,
                    "Migracao interrompida em '" + nome + "': " + e.getMessage(), e);
            } finally {
                step.cleanup(ctx);
            }
        }
        log("[SS RESTRO] Todos os steps concluidos. Controle retorna ao MigracaoEngine.");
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

        // Dependencias: CLIENTE p/ RECEBER, FORNECEDOR p/ PAGAR. O titulo so' entra se a
        // contraparte dele estiver no destino.
        if (comReceber) comCliente    = true;
        if (comPagar)   comFornecedor = true;

        if (comProduto || sel.contains("CATEGORIA"))    steps.add(new SsrestroCategoriaStep());
        if (comProduto || sel.contains("SUBCATEGORIA")) steps.add(new SsrestroSubcategoriaStep());
        if (comProduto || sel.contains("UNIDADE"))      steps.add(new SsrestroUnidadeStep());
        if (comFornecedor)                              steps.add(new SsrestroFornecedorStep());
        if (comProduto)                                 steps.add(new SsrestroProdutoStep());
        if (comCliente)                                 steps.add(new SsrestroClienteStep());
        if (comReceber)                                 steps.add(new SsrestroReceberStep());
        if (comPagar)                                   steps.add(new SsrestroPagarStep());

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

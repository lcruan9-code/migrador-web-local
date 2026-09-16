package br.com.lcsistemas.syspdv.whitelabel;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.whitelabel.step.WlCategoriaStep;
import br.com.lcsistemas.syspdv.whitelabel.step.WlCestStep;
import br.com.lcsistemas.syspdv.whitelabel.step.WlClienteStep;
import br.com.lcsistemas.syspdv.whitelabel.step.WlFabricanteStep;
import br.com.lcsistemas.syspdv.whitelabel.step.WlFornecedorStep;
import br.com.lcsistemas.syspdv.whitelabel.step.WlNcmStep;
import br.com.lcsistemas.syspdv.whitelabel.step.WlPagarStep;
import br.com.lcsistemas.syspdv.whitelabel.step.WlProdutoStep;
import br.com.lcsistemas.syspdv.whitelabel.step.WlReceberStep;
import br.com.lcsistemas.syspdv.whitelabel.step.WlSubcategoriaStep;
import br.com.lcsistemas.syspdv.whitelabel.step.WlUnidadeStep;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Estratégia única das marcas white-label do padrão DESTAK/INFORTEC ({@code cXXXXXX}).
 *
 * <p>Uma implementação serve as 29 marcas registradas em {@link MarcaWhitelabel} porque a
 * numeração das tabelas é a mesma em todas — o que muda é o que cada base tem, e isso é
 * descoberto por {@link EsquemaWhitelabel} logo no início, antes de qualquer step rodar.
 *
 * <p><b>Por que sondar antes e não durante.</b> O primeiro step que tentasse ler uma tabela
 * ausente derrubaria a migração inteira depois de já ter restaurado o backup e rodado metade do
 * pipeline. Sondando antes, o log do job abre dizendo o que essa base tem, e cada step ausente
 * é pulado com a razão escrita — o operador descobre em segundos, não no fim.
 *
 * <p>Ordem: Categoria · Subcategoria · Fabricante · Ncm · Cest · Unidade · Fornecedor · Produto ·
 * Cliente · Receber · Pagar, seguida do pós-processamento compartilhado do worker.
 */
public class MigracaoWhitelabel implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoWhitelabel.class.getName());

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final AdaptadorMigracao.CancelCheck cancelCheck;
    private final String chaveMarca;
    private final String nomeMarca;

    public MigracaoWhitelabel(MigracaoContext ctx,
                              MigracaoEngine.ProgressListener listener,
                              AdaptadorMigracao.CancelCheck cancelCheck,
                              String chaveMarca) {
        this.ctx         = ctx;
        this.listener    = listener;
        this.cancelCheck = cancelCheck;
        this.chaveMarca  = chaveMarca;
        this.nomeMarca   = MarcaWhitelabel.nome(chaveMarca);
    }

    @Override public String getNome() { return "MigracaoWhitelabel(" + chaveMarca + ")"; }

    @Override
    public void executar(Connection conn) throws Exception {
        EsquemaWhitelabel esquema = EsquemaWhitelabel.sondar(ctx.getOrigemConn(), nomeMarca);
        ctx.put(EsquemaWhitelabel.CHAVE, esquema);
        log("[Whitelabel] " + esquema.descricao());

        List<MigracaoStep> steps = buildSteps();
        int total = steps.size();
        log("[Whitelabel] " + nomeMarca + " — iniciando " + total + " steps.");

        for (int i = 0; i < total; i++) {
            if (isCancelado()) throw new MigracaoException(getNome(), "Cancelado no step " + (i + 1) + "/" + total);

            MigracaoStep step = steps.get(i);
            String nome = step.getNome();
            stepInicio(nome, i + 1, total);
            log("[Step " + (i + 1) + "/" + total + "] " + nome + " — preparando...");

            try {
                step.prepare(ctx);
                log("[Step " + (i + 1) + "/" + total + "] " + nome + " — executando...");
                step.execute(ctx);
                ctx.getDestinoConn().commit();

                MigracaoContext.StepStats s = ctx.getStats().get(nome);
                int ins = s != null ? s.inseridos : 0;
                int ign = s != null ? s.ignorados : 0;
                int errs = s != null ? s.erros : 0;
                log("[Step " + (i + 1) + "/" + total + "] " + nome + " — OK. ins=" + ins + " ign=" + ign + " err=" + errs);

                if (errs > 0) {
                    @SuppressWarnings("unchecked")
                    List<String> amostras = (List<String>) ctx.get("amostraErros_" + nome);
                    if (amostras != null && !amostras.isEmpty()) {
                        log("[Step " + (i + 1) + "/" + total + "] " + nome
                            + " — Amostra dos primeiros " + amostras.size() + " erro(s):");
                        for (String em : amostras) log("    • " + em);
                    }
                }
                stepConcluido(nome, ins, ign, errs, true);

            } catch (MigracaoException e) {
                log("[Step " + (i + 1) + "/" + total + "] " + nome + " — FALHOU: " + e.getMessage());
                try { ctx.getDestinoConn().rollback(); } catch (Exception rb) {}
                step.rollback(ctx);
                MigracaoContext.StepStats s = ctx.getStats().get(nome);
                int ins = s != null ? s.inseridos : 0;
                int ign = s != null ? s.ignorados : 0;
                int errs = s != null ? s.erros : 0;
                stepConcluido(nome, ins, ign, errs, false);
                step.cleanup(ctx);
                throw new MigracaoException(getNome(), "Migração interrompida em '" + nome + "': " + e.getMessage(), e);
            } finally {
                step.cleanup(ctx);
            }
        }
        log("[Whitelabel] " + nomeMarca + " — todos os steps concluídos.");
    }

    private List<MigracaoStep> buildSteps() {
        Set<String> sel  = ctx.getConfig().getTabelasSelecionadas();
        boolean     tudo = !ctx.getConfig().temSelecao();
        List<MigracaoStep> steps = new ArrayList<MigracaoStep>();

        boolean comProduto    = tudo || sel.contains("PRODUTO");
        boolean comFornecedor = tudo || sel.contains("FORNECEDORES") || sel.contains("FORNECEDOR");
        boolean comCliente    = tudo || sel.contains("CLIENTE");
        boolean comReceber    = tudo || sel.contains("RECEBER");
        boolean comPagar      = tudo || sel.contains("PAGAR");

        // Dependências reais: título precisa de quem paga, produto precisa dos cadastros.
        if (comReceber) comCliente    = true;
        if (comPagar)   comFornecedor = true;

        if (comProduto) {
            steps.add(new WlCategoriaStep());
            steps.add(new WlSubcategoriaStep());
            steps.add(new WlFabricanteStep());
            steps.add(new WlNcmStep());
            steps.add(new WlCestStep());
            steps.add(new WlUnidadeStep());
        }
        if (comFornecedor || comProduto) steps.add(new WlFornecedorStep());
        if (comProduto)                  steps.add(new WlProdutoStep());
        if (comCliente)                  steps.add(new WlClienteStep());
        if (comReceber)                  steps.add(new WlReceberStep());
        if (comPagar)                    steps.add(new WlPagarStep());

        // Pós-processamento compartilhado: corrige nulos e popula as tabelas de tributação
        // novas (cclasstrib*) ANTES do grupo de tributação, que depende delas.
        steps.add(new br.com.lcsistemas.syspdv.step.AjustePosMigracaoStep());
        steps.add(new br.com.lcsistemas.syspdv.step.AjusteGeralStep());
        if (comProduto || sel.contains("GRUPO_TRIBUTACAO"))
            steps.add(new br.com.lcsistemas.syspdv.step.GrupoTributacaoStep());

        return steps;
    }

    private boolean isCancelado() { return cancelCheck != null && cancelCheck.isCancelado(); }
    private void log(String msg) { LOG.info(msg); if (listener != null) listener.onLog(msg); }
    private void stepInicio(String nome, int atual, int total) {
        if (listener != null) listener.onStepInicio(nome, atual, total);
    }
    private void stepConcluido(String n, int ins, int ign, int err, boolean ok) {
        if (listener != null) listener.onStepConcluido(n, ins, ign, err, ok);
    }
}

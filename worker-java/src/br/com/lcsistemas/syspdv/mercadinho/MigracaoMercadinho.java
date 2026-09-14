package br.com.lcsistemas.syspdv.mercadinho;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.mercadinho.step.MercadinhoCadastrosStep;
import br.com.lcsistemas.syspdv.mercadinho.step.MercadinhoProdutoStep;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Estratégia de migração MERCADINHO — origem <b>Firebird 2.5</b>, destino {@code lc_sistemas}.
 *
 * <p>Sistema ISOLADO: pacote próprio {@code br.com.lcsistemas.syspdv.mercadinho} e steps próprios;
 * só o framework compartilhado é reutilizado ({@code StepBase}, {@code AjustePosMigracaoStep},
 * {@code AjusteGeralStep}, {@code GrupoTributacaoStep}).
 *
 * <p><b>Fonte de verdade:</b> {@code Script\MERCADINHO\1 - SCRIPT.txt}, conferido contra o schema
 * real da origem. O script é curto e insere <b>três coisas</b>:
 * <ol>
 *   <li>{@code categoria} ← {@code GRUPO.DESCRICAO} (distintos, fora 'Diversos'/'Geral'/'Padrao');</li>
 *   <li>{@code unidade} ← {@code PRODUTO.UNIDADE} (só as que ainda não existem entre as 36 fixas);</li>
 *   <li>{@code produto} ← {@code PRODUTO}, com {@code TRIM(DESCRICAO) &lt;&gt; ''}.</li>
 * </ol>
 * E chama {@code NOVOGRUPOTRIB2}, que aqui é o {@code GrupoTributacaoStep} compartilhado — com a
 * <b>UF vinda da configuração do job</b>, nunca a 'PE' fixa do arquivo.
 *
 * <p><b>O que termina em zero, e é o correto:</b> {@code ncm}, {@code cest}, {@code fabricante},
 * {@code cliente}, {@code fornecedor}, {@code receber} e {@code pagar}. O script só faz
 * {@code delete}/{@code alter} nessas tabelas — não há {@code INSERT} para nenhuma delas, e por
 * isso este pacote não tem steps correspondentes. Inventar um seria inventar dado.
 *
 * <p><b>Ordem:</b> Categoria · Unidade · Produto · AjustePos · AjusteGeral · GrupoTributacao. Os
 * dois cadastros vêm antes do produto porque é deles que saem os mapas de FK
 * ({@code id_categoria}, {@code id_unidade} e o {@code id_unidadeatacado2} do preço de atacado).
 */
public class MigracaoMercadinho implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoMercadinho.class.getName());
    private static final String NOME = "MigracaoMercadinho";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final AdaptadorMigracao.CancelCheck cancelCheck;

    public MigracaoMercadinho(MigracaoContext ctx,
                              MigracaoEngine.ProgressListener listener,
                              AdaptadorMigracao.CancelCheck cancelCheck) {
        this.ctx = ctx;
        this.listener = listener;
        this.cancelCheck = cancelCheck;
    }

    @Override public String getNome() { return NOME; }

    @Override
    public void executar(Connection conn) throws Exception {
        List<MigracaoStep> steps = buildSteps();
        int total = steps.size();
        log("[MERCADINHO] Iniciando " + total + " steps (MERCADINHO Firebird → lc_sistemas)...");

        for (int i = 0; i < total; i++) {
            if (isCancelado()) throw new MigracaoException(NOME, "Cancelado no step " + (i + 1) + "/" + total);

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
                int err = s != null ? s.erros     : 0;
                log("[Step " + (i + 1) + "/" + total + "] " + nome
                    + " — OK. inseridos=" + ins + " ignorados=" + ign + " erros=" + err);

                if (err > 0) {
                    Object a = ctx.get("amostraErros_" + nome);
                    if (a instanceof List) {
                        @SuppressWarnings("unchecked") List<String> amostras = (List<String>) a;
                        if (!amostras.isEmpty()) {
                            log("[Step " + (i + 1) + "/" + total + "] " + nome
                                + " — Amostra dos primeiros " + amostras.size() + " erro(s):");
                            for (String em : amostras) log("    • " + em);
                        }
                    }
                }
                stepConcluido(nome, ins, ign, err, true);

            } catch (MigracaoException e) {
                log("[Step " + (i + 1) + "/" + total + "] " + nome + " — FALHOU: " + e.getMessage());
                try { ctx.getDestinoConn().rollback(); } catch (Exception rb) { /* ignora */ }
                step.rollback(ctx);
                MigracaoContext.StepStats s = ctx.getStats().get(nome);
                int ins = s != null ? s.inseridos : 0;
                int ign = s != null ? s.ignorados : 0;
                int err = s != null ? s.erros     : 0;
                stepConcluido(nome, ins, ign, err, false);
                step.cleanup(ctx);
                throw new MigracaoException(NOME,
                    "Migração interrompida em '" + nome + "': " + e.getMessage(), e);
            }
            step.cleanup(ctx);
        }
        log("[MERCADINHO] Todos os steps concluídos. Controle retorna ao MigracaoEngine.");
    }

    private List<MigracaoStep> buildSteps() {
        Set<String> sel  = ctx.getConfig().getTabelasSelecionadas();
        boolean     tudo = !ctx.getConfig().temSelecao();
        List<MigracaoStep> steps = new ArrayList<MigracaoStep>();

        boolean comProduto = tudo || sel.contains("PRODUTO");

        // Categoria e unidade só existem para servir o produto — não há tela própria para elas
        // nesta origem, e o script as insere no mesmo fôlego.
        if (comProduto || sel.contains("CATEGORIA")) steps.add(new MercadinhoCadastrosStep.Categoria());
        if (comProduto || sel.contains("UNIDADE"))   steps.add(new MercadinhoCadastrosStep.Unidade());
        if (comProduto)                              steps.add(new MercadinhoProdutoStep());

        // Pós-processamento genérico do framework (estoque, defaults e tributação do gabarito).
        steps.add(new br.com.lcsistemas.syspdv.step.AjustePosMigracaoStep());
        steps.add(new br.com.lcsistemas.syspdv.step.AjusteGeralStep());

        // Equivale ao CALL mysql.NOVOGRUPOTRIB2('PE') do script — com a UF da configuração do job.
        if (comProduto || sel.contains("GRUPO_TRIBUTACAO"))
            steps.add(new br.com.lcsistemas.syspdv.step.GrupoTributacaoStep());

        return steps;
    }

    private boolean isCancelado() { return cancelCheck != null && cancelCheck.isCancelado(); }
    private void log(String msg) { LOG.info(msg); if (listener != null) listener.onLog(msg); }
    private void stepInicio(String n, int a, int t) { if (listener != null) listener.onStepInicio(n, a, t); }
    private void stepConcluido(String n, int ins, int ign, int err, boolean ok) {
        if (listener != null) listener.onStepConcluido(n, ins, ign, err, ok);
    }
}

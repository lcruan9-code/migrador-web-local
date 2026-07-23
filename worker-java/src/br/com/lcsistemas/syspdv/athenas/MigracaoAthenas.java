package br.com.lcsistemas.syspdv.athenas;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.athenas.step.*;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Estratégia de migração ATHENAS - WHITELABEL (Firebird 2.5 / ODS 11.2 → lc_sistemas).
 * Sistema ISOLADO: pacote próprio {@code br.com.lcsistemas.syspdv.athenas} e steps próprios
 * (nenhum step de negócio de outro sistema é reutilizado; só o framework — StepBase,
 * AjustePosMigracaoStep, AjusteGeralStep).
 *
 * <p>Origem somente-leitura: FKs resolvidas em memória por mapa (igual ao modelo GFIL).
 * Mapeamentos seguem o script legado MySQL (fonte de verdade), conferidos em banco_novo.sql.
 *
 * <p>Tabelas origem: C000025 (PRODUTO), C000017 (GRUPO), C000018 (SUBGRUPO), C000009
 * (FORNECEDOR), C000007 (CLIENTE), C000049 (RECEBER), C000046 (PAGAR), C000100 (ESTOQUE).
 *
 * <p>Ordem: Categoria · Subcategoria · Ncm · Unidade · Fornecedor · Produto · Cliente ·
 * Receber · Pagar · AjustePosMigracao · AjusteGeral · GrupoTributacao.
 */
public class MigracaoAthenas implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoAthenas.class.getName());
    private static final String NOME = "MigracaoAthenas";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final AdaptadorMigracao.CancelCheck cancelCheck;

    public MigracaoAthenas(MigracaoContext ctx,
                           MigracaoEngine.ProgressListener listener,
                           AdaptadorMigracao.CancelCheck cancelCheck) {
        this.ctx         = ctx;
        this.listener    = listener;
        this.cancelCheck = cancelCheck;
    }

    @Override public String getNome() { return NOME; }

    @Override
    public void executar(Connection conn) throws Exception {
        List<MigracaoStep> steps = buildSteps();
        int total = steps.size();
        log("[ATHENAS] Iniciando " + total + " steps (ATHENAS Firebird 2.5 → MySQL)...");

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
                int ins = s != null ? s.inseridos : 0, ign = s != null ? s.ignorados : 0, errs = s != null ? s.erros : 0;
                log("[Step " + (i + 1) + "/" + total + "] " + nome + " — OK. ins=" + ins + " ign=" + ign + " err=" + errs);

                if (errs > 0) {
                    @SuppressWarnings("unchecked")
                    java.util.List<String> amostras = (java.util.List<String>) ctx.get("amostraErros_" + nome);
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
                int ins = s != null ? s.inseridos : 0, ign = s != null ? s.ignorados : 0, errs = s != null ? s.erros : 0;
                stepConcluido(nome, ins, ign, errs, false);
                step.cleanup(ctx);
                throw new MigracaoException(NOME, "Migração interrompida em '" + nome + "': " + e.getMessage(), e);
            } finally {
                step.cleanup(ctx);
            }
        }
        log("[ATHENAS] Todos os steps concluídos.");
    }

    private List<MigracaoStep> buildSteps() {
        Set<String> sel  = ctx.getConfig().getTabelasSelecionadas();
        boolean     tudo = !ctx.getConfig().temSelecao();
        List<MigracaoStep> steps = new ArrayList<>();

        boolean comProduto    = tudo || sel.contains("PRODUTO");
        boolean comFornecedor = tudo || sel.contains("FORNECEDORES") || sel.contains("FORNECEDOR");
        boolean comCliente    = tudo || sel.contains("CLIENTE");
        boolean comReceber    = tudo || sel.contains("RECEBER");
        boolean comPagar      = tudo || sel.contains("PAGAR");

        // Dependências: RECEBER→CLIENTE, PAGAR→FORNECEDOR,
        // PRODUTO→(Categoria,Subcategoria,Ncm,Unidade,Fornecedor)
        if (comReceber) comCliente    = true;
        if (comPagar)   comFornecedor = true;

        if (comProduto) {
            steps.add(new AthenasCategoriaStep());
            steps.add(new AthenasSubcategoriaStep());
            steps.add(new AthenasNcmStep());
            steps.add(new AthenasUnidadeStep());
        }
        if (comFornecedor || comProduto) steps.add(new AthenasFornecedorStep());
        if (comProduto)                  steps.add(new AthenasProdutoStep());
        if (comCliente)                  steps.add(new AthenasClienteStep());
        if (comReceber)                  steps.add(new AthenasReceberStep());
        if (comPagar)                    steps.add(new AthenasPagarStep());

        // Pós-processamento genérico (framework): corrige nulos, popula estoque e as novas
        // tabelas de tributação (cclasstrib*) + pode_saneamento_fiscal ANTES da tributação.
        steps.add(new br.com.lcsistemas.syspdv.step.AjustePosMigracaoStep());
        steps.add(new br.com.lcsistemas.syspdv.step.AjusteGeralStep());
        // Grupo de tributação = step COMPARTILHADO (porte oficial da NOVOGRUPOTRIB2, mantido
        // central e atualizado para a estrutura nova). É o que os sistemas atuais usam
        // (arpa/salepro/conectpdv); o script ATHENAS faz exatamente CALL NOVOGRUPOTRIB2('RS').
        if (comProduto || sel.contains("GRUPO_TRIBUTACAO"))
            steps.add(new br.com.lcsistemas.syspdv.step.GrupoTributacaoStep());

        return steps;
    }

    private boolean isCancelado() { return cancelCheck != null && cancelCheck.isCancelado(); }
    private void log(String msg) { LOG.info(msg); if (listener != null) listener.onLog(msg); }
    private void stepInicio(String nome, int atual, int total) { if (listener != null) listener.onStepInicio(nome, atual, total); }
    private void stepConcluido(String n, int ins, int ign, int err, boolean ok) { if (listener != null) listener.onStepConcluido(n, ins, ign, err, ok); }
}

package br.com.lcsistemas.syspdv.galago;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.galago.step.*;

import java.sql.Connection;
import java.util.Arrays;
import java.util.List;
import java.util.logging.Logger;

/**
 * Estratégia de migração GALAGO (Firebird 2.5, ODS 11.2, dialeto 3 — confirmado via
 * {@code SHOW VERSION} no SIACO.FDB) → lc_sistemas. Sistema ISOLADO: pacote próprio
 * {@code br.com.lcsistemas.syspdv.galago} e steps próprios; só o framework compartilhado é
 * reutilizado (StepBase, AjustePosMigracaoStep, AjusteGeralStep, GrupoTributacaoStep).
 * Mapeamentos conforme o .txt "2 - SCRIPT NOVO.txt" (fonte de verdade), conferidos contra o
 * schema real da origem (RDB$RELATION_FIELDS) e o {@code banco_novo.sql} do destino.
 *
 * <p><b>Desvio de schema confirmado</b>: a tabela {@code PRINCIPIO_ATIVO} citada no .txt não
 * existe no SIACO.FDB — ver javadoc de {@link GalagoProdutoStep} para o fallback adaptativo.
 *
 * <p>Ordem: Unidade · Categoria · Subcategoria · Fabricante · Ncm · Cest · Fornecedor · Produto ·
 * Cliente · Receber · Pagar · AjustePos · AjusteGeral · GrupoTributacao (NOVOGRUPOTRIB2).
 */
public class MigracaoGalago implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoGalago.class.getName());
    private static final String NOME = "MigracaoGalago";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final AdaptadorMigracao.CancelCheck cancelCheck;

    public MigracaoGalago(MigracaoContext ctx,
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
        log("[GALAGO] Iniciando " + total + " steps (GALAGO Firebird 2.5 → lc_sistemas)...");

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
                    Object a = ctx.get("amostraErros_" + nome);
                    if (a instanceof List) {
                        @SuppressWarnings("unchecked") List<String> amostras = (List<String>) a;
                        if (!amostras.isEmpty()) {
                            log("[Step " + (i + 1) + "/" + total + "] " + nome + " — Amostra dos primeiros " + amostras.size() + " erro(s):");
                            for (String em : amostras) log("    • " + em);
                        }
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
        log("[GALAGO] Todos os steps concluídos.");
    }

    private List<MigracaoStep> buildSteps() {
        return Arrays.<MigracaoStep>asList(
            new GalagoUnidadeStep(),
            new GalagoCategoriaStep(),
            new GalagoSubcategoriaStep(),
            new GalagoFabricanteStep(),
            new GalagoNcmStep(),
            new GalagoCestStep(),
            new GalagoFornecedorStep(),
            new GalagoProdutoStep(),
            new GalagoClienteStep(),
            new GalagoReceberStep(),
            new GalagoPagarStep(),
            // Pós-processamento genérico (framework): corrige nulos e popula estoque ANTES do
            // grupo de tributação; AjusteGeralStep preenche cclasstrib*/pode_saneamento_fiscal.
            new br.com.lcsistemas.syspdv.step.AjustePosMigracaoStep(),
            new br.com.lcsistemas.syspdv.step.AjusteGeralStep(),
            // Espelha "CALL mysql.NOVOGRUPOTRIB2('PA')" do .txt — a UF vem de
            // ctx.getConfig().getClienteUf(), com fallback 'PA' já embutido no step compartilhado.
            new br.com.lcsistemas.syspdv.step.GrupoTributacaoStep()
        );
    }

    private boolean isCancelado() { return cancelCheck != null && cancelCheck.isCancelado(); }
    private void log(String msg) { LOG.info(msg); if (listener != null) listener.onLog(msg); }
    private void stepInicio(String nome, int atual, int total) { if (listener != null) listener.onStepInicio(nome, atual, total); }
    private void stepConcluido(String n, int ins, int ign, int err, boolean ok) { if (listener != null) listener.onStepConcluido(n, ins, ign, err, ok); }
}

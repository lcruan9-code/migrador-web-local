package br.com.lcsistemas.syspdv.yzidro;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.step.*;
import br.com.lcsistemas.syspdv.yzidro.step.*;

import java.sql.Connection;
import java.util.Arrays;
import java.util.List;
import java.util.logging.Logger;

/**
 * Estratégia de migração YZIDRO (PostgreSQL 13, schema public) → lc_sistemas.
 *
 * Origem restaurada em container Docker (postgres:13). PECULIARIDADE: a tributação
 * (classificacao_fiscal) é filtrada pelo es_codigo do ESTADO da empresa, resolvido a
 * partir da UF selecionada na tela (YzidroEstadoStep). CST só ramo SIMPLES; CEST por NCM;
 * estoque por estoque_empresa_saldo (emp_codigo=1).
 *
 * Ordem dos steps:
 *   1. EstadoStep (peculiaridade)  2. UnidadeStep  3. CategoriaStep  4. SubcategoriaStep
 *   5. FabricanteStep  6. NcmStep  7. CstCfopStep  8. ProdutoStep
 *   9. ClienteStep  10. FornecedorStep  11. PagarStep  12. ReceberStep
 *   13. AjustePosMigracaoStep  14. AjusteGeralStep  15. GrupoTributacaoStep
 */
public class MigracaoYzidro implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoYzidro.class.getName());
    private static final String NOME = "MigracaoYzidro";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final AdaptadorMigracao.CancelCheck cancelCheck;

    public MigracaoYzidro(MigracaoContext ctx,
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
        log("[YZIDRO] Iniciando " + total + " steps (YZIDRO Postgres → MySQL)...");

        for (int i = 0; i < total; i++) {
            if (isCancelado()) throw new MigracaoException(NOME, "Cancelado no step " + (i+1) + "/" + total);

            MigracaoStep step = steps.get(i);
            String nome = step.getNome();
            stepInicio(nome, i+1, total);
            log("[Step " + (i+1) + "/" + total + "] " + nome + " — preparando...");

            try {
                step.prepare(ctx);
                log("[Step " + (i+1) + "/" + total + "] " + nome + " — executando...");
                step.execute(ctx);
                ctx.getDestinoConn().commit();

                MigracaoContext.StepStats s = ctx.getStats().get(nome);
                int ins = s != null ? s.inseridos : 0, ign = s != null ? s.ignorados : 0, errs = s != null ? s.erros : 0;
                log("[Step " + (i+1) + "/" + total + "] " + nome + " — OK. ins=" + ins + " ign=" + ign + " err=" + errs);
                stepConcluido(nome, ins, ign, errs, true);

            } catch (MigracaoException e) {
                log("[Step " + (i+1) + "/" + total + "] " + nome + " — FALHOU: " + e.getMessage());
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
        log("[YZIDRO] Todos os steps concluídos.");
    }

    private List<MigracaoStep> buildSteps() {
        return Arrays.<MigracaoStep>asList(
            new YzidroEstadoStep(),
            new YzidroUnidadeStep(),
            new YzidroCategoriaStep(),
            new YzidroSubcategoriaStep(),
            new YzidroFabricanteStep(),
            new YzidroNcmStep(),
            new YzidroCstCfopStep(),
            new YzidroProdutoStep(),
            new YzidroClienteStep(),
            new YzidroFornecedorStep(),
            new YzidroPagarStep(),
            new YzidroReceberStep(),
            new AjustePosMigracaoStep(),
            new AjusteGeralStep(),
            new GrupoTributacaoStep()
        );
    }

    private boolean isCancelado() { return cancelCheck != null && cancelCheck.isCancelado(); }
    private void log(String msg) { LOG.info(msg); if (listener != null) listener.onLog(msg); }
    private void stepInicio(String nome, int atual, int total) { if (listener != null) listener.onStepInicio(nome, atual, total); }
    private void stepConcluido(String n, int ins, int ign, int err, boolean ok) { if (listener != null) listener.onStepConcluido(n, ins, ign, err, ok); }
}

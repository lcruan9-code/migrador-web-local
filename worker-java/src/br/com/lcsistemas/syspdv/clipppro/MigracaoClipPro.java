package br.com.lcsistemas.syspdv.clipppro;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.step.*;
import br.com.lcsistemas.syspdv.clipppro.step.*;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

/**
 * Estratégia de migração CLIP PRO / CLIPP STORE (Firebird) → lc_sistemas (MySQL/SQL dump).
 *
 * <p><b>Sistema separado do {@code clipp} legado</b> — colunas e regras diferentes
 * (produto via ponte TB_EST_IDENTIFICADOR; contas a receber/pagar; lotes).
 *
 * Tabelas origem: TB_ESTOQUE, TB_EST_IDENTIFICADOR, TB_EST_PRODUTO, TB_UNI_MEDIDA,
 *   TB_EST_GRUPO, TB_EST_SUBGRUPO, TB_FORNECEDOR, TB_CLIENTE, TB_CLI_PF, TB_CLI_PJ,
 *   TB_CONTA_RECEBER, TB_CTAREC_BAIXA, TB_CONTA_PAGAR, TB_CTAPAG_BAIXA, TB_LOTE.
 *
 * Ordem dos steps:
 *   1. UnidadeStep  2. NcmStep  3. CstCfopStep  4. CestStep
 *   5. CategoriaStep  6. SubcategoriaStep  7. FornecedorStep
 *   8. ProdutoStep  9. ClienteStep  10. ReceberStep  11. PagarStep  12. LoteStep
 *   13. AjustePosMigracaoStep  14. AjusteGeralStep  15. GrupoTributacaoStep
 */
public class MigracaoClipPro implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoClipPro.class.getName());
    private static final String NOME = "MigracaoClipPro";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final AdaptadorMigracao.CancelCheck cancelCheck;

    public MigracaoClipPro(MigracaoContext ctx,
                           MigracaoEngine.ProgressListener listener,
                           AdaptadorMigracao.CancelCheck cancelCheck) {
        this.ctx         = ctx;
        this.listener    = listener;
        this.cancelCheck = cancelCheck;
    }

    @Override public String getNome() { return NOME; }

    @Override
    public void executar(Connection conn) throws Exception {
        List<MigracaoStep> steps = buildSteps(ctx.getOrigemConn());
        int total = steps.size();
        log("[CLIP PRO] Iniciando " + total + " steps (Clip Pro Firebird → MySQL)...");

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
        log("[CLIP PRO] Todos os steps concluídos.");
    }

    /**
     * Monta a lista de steps a partir do que ESTA base tem.
     *
     * <p><b>Por que conferir antes.</b> O Clip Pro mudou de schema entre versões e nem toda base
     * tem todas as tabelas. Em 17/09/2026 o job 7d97962f morreu no SubcategoriaStep com
     * "Table unknown; TB_EST_SUBGRUPO" — depois de já ter subido o Firebird, feito o bootstrap
     * das 235 tabelas do destino e rodado cinco steps. Aquela base simplesmente não tem
     * subgrupo: não é defeito do arquivo nem do mapeamento, é uma versão mais enxuta do sistema.
     *
     * <p>Módulo que a base não tem é step que não entra, com a razão escrita no log. O que NÃO
     * é opcional é o produto: {@code TB_EST_PRODUTO} ausente significa que aquele arquivo não é
     * uma base Clip Pro, e aí falhar alto é a resposta certa — por isso Ncm, Cest e Produto não
     * levam guarda.
     *
     * <p>Pular um step é seguro porque os seguintes já tratam mapa ausente: Produto, Receber e
     * Pagar testam null em tudo que leem do contexto antes de usar.
     */
    private List<MigracaoStep> buildSteps(Connection fb) {
        List<MigracaoStep> steps = new ArrayList<MigracaoStep>();

        // Núcleo: sem TB_EST_PRODUTO não há migração, e o erro precisa aparecer.
        seTiver(steps, fb, new ClipProUnidadeStep(),      "TB_UNI_MEDIDA");
        steps.add(new ClipProNcmStep());
        steps.add(new ClipProCstCfopStep());              // só lê o destino
        steps.add(new ClipProCestStep());
        // Módulos: a base pode não ter.
        seTiver(steps, fb, new ClipProCategoriaStep(),    "TB_EST_GRUPO");
        seTiver(steps, fb, new ClipProSubcategoriaStep(), "TB_EST_SUBGRUPO");
        seTiver(steps, fb, new ClipProFornecedorStep(),   "TB_FORNECEDOR");
        steps.add(new ClipProProdutoStep());
        seTiver(steps, fb, new ClipProClienteStep(),      "TB_CLIENTE");
        seTiver(steps, fb, new ClipProReceberStep(),      "TB_CONTA_RECEBER");
        seTiver(steps, fb, new ClipProPagarStep(),        "TB_CONTA_PAGAR");
        seTiver(steps, fb, new ClipProLoteStep(),         "TB_LOTE");

        steps.add(new AjustePosMigracaoStep());
        steps.add(new AjusteGeralStep());
        steps.add(new GrupoTributacaoStep());
        return steps;
    }

    /** Entra na lista só se a tabela existir; senão registra por que ficou de fora. */
    private void seTiver(List<MigracaoStep> steps, Connection fb, MigracaoStep step, String tabela) {
        if (StepBase.existeTabela(fb, tabela)) { steps.add(step); return; }
        log("[CLIP PRO] " + step.getNome() + " ficou de fora: esta base nao tem a tabela "
            + tabela + " — e' uma versao do Clip Pro sem esse modulo, nao um defeito do arquivo.");
    }

    private boolean isCancelado() { return cancelCheck != null && cancelCheck.isCancelado(); }
    private void log(String msg) { LOG.info(msg); if (listener != null) listener.onLog(msg); }
    private void stepInicio(String nome, int atual, int total) { if (listener != null) listener.onStepInicio(nome, atual, total); }
    private void stepConcluido(String n, int ins, int ign, int err, boolean ok) { if (listener != null) listener.onStepConcluido(n, ins, ign, err, ok); }
}

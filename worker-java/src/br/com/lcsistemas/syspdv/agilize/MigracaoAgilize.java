package br.com.lcsistemas.syspdv.agilize;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.step.*;
import br.com.lcsistemas.syspdv.agilize.step.*;

import java.sql.Connection;
import java.util.Arrays;
import java.util.List;
import java.util.logging.Logger;

/**
 * Estratégia de migração AGILIZE SISTEMAS (Firebird 4.0, ODS 13) → lc_sistemas.
 *
 * Tabelas origem: PRODUTO, GRUPO (categoria), MARCA (fabricante), PESSOA (cliente+fornecedor),
 *   CRECEBER, CPAGAR.
 *
 * <p>POR QUE ESTE PACOTE É IRMÃO DO PRODO. O setor entregou junto com a base um arquivo
 * chamado "2 - ESTRUTURA DO BANCO É O MESMO PRODO.txt", e a medição confirmou:
 * <b>as 95 colunas que os 11 steps do PRODO leem existem no AGILIZE com o mesmo nome</b>
 * (02/12/2026, base BANCO.FDB de 47,8 MB). Os steps nasceram cópia dos do PRODO.
 *
 * <p>Mesmo assim o AGILIZE tem pacote próprio, e não um "case" apontando para o
 * {@code MigracaoProdo}: a regra da casa é um pacote por sistema, para que um ajuste aqui
 * nunca mude o PRODO de um cliente que já está rodando. A primeira divergência real já
 * apareceu no {@code AgilizeProdutoStep} (PREFIXO_BALANCA, que o PRODO ignora).
 *
 * <p>Prova real contra a base do cliente (02/12/2026, Firebird 4.0.6 em porta própria,
 * destino H2 em modo MySQL com o banco_novo.sql), nos DOIS regimes:
 * <pre>
 *   produto 362 | cliente 3 | fornecedor 0 | categoria 6 | fabricante 51
 *   ajusteestoque 326 | estoque 326 | estoquesaldo 326 | receber 0 | pagar 0
 *   SIMPLES → CST id 15 (CSOSN 102, tabela B) nos 362
 *   NORMAL  → CST id 1 (CST 00, tabela A) em 2 e id 6 (CST 41) em 360
 * </pre>
 * Os zeros são da base, não do migrador: PESSOA tem 4 linhas e nenhuma com FORN='S'
 * (a 4ª é CONSUMIDOR FINAL, que não se migra); CRECEBER tem 3 linhas e as 3 com
 * SITUACAO='T' (baixadas); CPAGAR está vazia.
 *
 * <p>Ordem dos steps:
 *   1. CategoriaStep  2. UnidadeStep  3. CstCfopStep  4. NcmStep  5. CestStep  6. FabricanteStep
 *   7. FornecedorStep  8. ClienteStep  9. ProdutoStep  10. ReceberStep  11. PagarStep
 *   12. AjustePosMigracaoStep  13. AjusteGeralStep  14. GrupoTributacaoStep
 */
public class MigracaoAgilize implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoAgilize.class.getName());
    private static final String NOME = "MigracaoAgilize";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final AdaptadorMigracao.CancelCheck cancelCheck;

    public MigracaoAgilize(MigracaoContext ctx,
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
        log("[AGILIZE] Iniciando " + total + " steps (AGILIZE SISTEMAS Firebird → MySQL)...");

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
        log("[AGILIZE] Todos os steps concluídos.");
    }

    private List<MigracaoStep> buildSteps() {
        return Arrays.<MigracaoStep>asList(
            new AgilizeCategoriaStep(),
            new AgilizeUnidadeStep(),
            new AgilizeCstCfopStep(),
            new AgilizeNcmStep(),
            new AgilizeCestStep(),
            new AgilizeFabricanteStep(),
            new AgilizeFornecedorStep(),
            new AgilizeClienteStep(),
            new AgilizeProdutoStep(),
            new AgilizeReceberStep(),
            new AgilizePagarStep(),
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

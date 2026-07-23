package br.com.lcsistemas.syspdv.sief;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.sief.step.*;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Estratégia de migração SIEF (Firebird 3.0, ODS 12) → lc_sistemas. Sistema ISOLADO:
 * pacote próprio {@code br.com.lcsistemas.syspdv.sief} e steps próprios (nenhum step de
 * negócio de outro sistema é reutilizado; só o framework — StepBase, AjustePosMigracaoStep,
 * AjusteGeralStep, GrupoTributacaoStep. O resolver de cidade é próprio: SiefCidadeResolver).
 *
 * <p>Origem: SIEF.FDB (ODS 12 / FB3) — engine FB3 já instalado pelo Supervisor; conecta via
 * Jaybird normalmente. Mapeamentos seguem o SCRIPT.txt (fonte de verdade), conferidos contra
 * banco_novo.sql.
 *
 * <p>SEM ReceberStep/PagarStep — o usuário pediu para NÃO migrar contas.
 *
 * <p>Ordem: Ncm · Unidade · Categoria · Subcategoria · Fornecedor · Produto · Cliente ·
 *        AjustePosMigracao · AjusteGeral · GrupoTributacao (NOVOGRUPOTRIB2, UF da tela — ex. 'AP').
 */
public class MigracaoSief implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoSief.class.getName());
    private static final String NOME = "MigracaoSief";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final AdaptadorMigracao.CancelCheck cancelCheck;

    public MigracaoSief(MigracaoContext ctx,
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
        log("[SIEF] Iniciando " + total + " steps (SIEF Firebird → MySQL)...");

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

                // Exibe amostra dos primeiros 5 erros no log do portal
                if (errs > 0) {
                    @SuppressWarnings("unchecked")
                    List<String> amostras = (List<String>) ctx.get("amostraErros_" + nome);
                    if (amostras != null && !amostras.isEmpty()) {
                        log("[Step " + (i+1) + "/" + total + "] " + nome
                            + " — Amostra dos primeiros " + amostras.size() + " erro(s):");
                        for (String em : amostras) log("    • " + em);
                    }
                }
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
        log("[SIEF] Todos os steps concluídos.");
    }

    private List<MigracaoStep> buildSteps() {
        Set<String> sel  = ctx.getConfig().getTabelasSelecionadas();
        boolean     tudo = !ctx.getConfig().temSelecao();
        List<MigracaoStep> steps = new ArrayList<>();

        boolean comProduto    = tudo || sel.contains("PRODUTO");
        boolean comFornecedor = tudo || sel.contains("FORNECEDORES");
        boolean comCliente    = tudo || sel.contains("CLIENTE");

        // Fornecedor é dependência de Produto (resolve id_fornecedor por CNPJ).
        if (comProduto) comFornecedor = true;

        // Tabelas de apoio do produto (Ncm/Unidade/Categoria/Subcategoria)
        if (comProduto || sel.contains("NCM"))          steps.add(new SiefNcmStep());
        if (comProduto || sel.contains("UNIDADE"))      steps.add(new SiefUnidadeStep());
        if (comProduto || sel.contains("CATEGORIA"))    steps.add(new SiefCategoriaStep());
        if (comProduto || sel.contains("SUBCATEGORIA")) steps.add(new SiefSubcategoriaStep());

        if (comFornecedor) steps.add(new SiefFornecedorStep());
        if (comProduto)    steps.add(new SiefProdutoStep());
        if (comCliente)    steps.add(new SiefClienteStep());

        // Pós-processamento genérico (framework): corrige nulos em produto/cliente/fornecedor
        // e popula estoque — necessário ANTES do grupo de tributação.
        steps.add(new br.com.lcsistemas.syspdv.step.AjustePosMigracaoStep());
        steps.add(new br.com.lcsistemas.syspdv.step.AjusteGeralStep());

        if (comProduto || sel.contains("GRUPO_TRIBUTACAO"))
            steps.add(new br.com.lcsistemas.syspdv.step.GrupoTributacaoStep());

        return steps;
    }

    private boolean isCancelado() { return cancelCheck != null && cancelCheck.isCancelado(); }
    private void log(String msg) { LOG.info(msg); if (listener != null) listener.onLog(msg); }
    private void stepInicio(String nome, int atual, int total) { if (listener != null) listener.onStepInicio(nome, atual, total); }
    private void stepConcluido(String n, int ins, int ign, int err, boolean ok) { if (listener != null) listener.onStepConcluido(n, ins, ign, err, ok); }
}

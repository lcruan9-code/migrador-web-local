package br.com.lcsistemas.host_hotline.adaptador;

import br.com.lcsistemas.host_hotline.core.MigracaoContext;
import br.com.lcsistemas.host_hotline.core.MigracaoException;
import br.com.lcsistemas.host_hotline.core.MigracaoStep;
import br.com.lcsistemas.host_hotline.step.*;
import br.com.lcsistemas.host_hotline.step.ajuste.*;
import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Estrategia de migracao HOST-HOTLINE — Firebird host (origem) -> H2/MySQL lc_sistemas (destino).
 *
 * Recebe syspdv.core.MigracaoContext da FabricaMigracao (que ja abriu a conexao Firebird
 * e a conexao H2/MySQL) e faz ponte para host_hotline.core.MigracaoContext — reutilizando
 * as conexoes sem abri-las de novo.
 *
 * Ordem dos steps:
 *   1. Ncm -> 2. Cest -> 3. Categoria -> 4. Fabricante -> 5. Unidade
 *   -> 6. CstCfop -> 7. Subcategoria -> 8. Fornecedor -> 9. Produto
 *   -> 10. Cliente -> 11. Receber -> 12. Pagar
 *   -> 13..19. Ajuste steps -> 20. GrupoTributacao
 */
public class MigracaoHostHotline implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoHostHotline.class.getName());
    private static final String NOME = "MigracaoHostHotline";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final AdaptadorMigracao.CancelCheck cancelCheck;

    public MigracaoHostHotline(br.com.lcsistemas.syspdv.core.MigracaoContext syspdvCtx,
                               MigracaoEngine.ProgressListener listener,
                               AdaptadorMigracao.CancelCheck cancelCheck) {
        // Ponte: cria host_hotline.core.MigracaoContext reutilizando as conexoes
        // ja abertas pelo MigracaoEngine (Firebird como origem, H2/MySQL como destino).
        br.com.lcsistemas.host_hotline.config.MigracaoConfig hhCfg =
            new br.com.lcsistemas.host_hotline.config.MigracaoConfig();
        br.com.lcsistemas.syspdv.config.MigracaoConfig src = syspdvCtx.getConfig();
        hhCfg.setCidadeDefaultId(src.getCidadeDefaultId());
        hhCfg.setEstadoDefaultId(src.getEstadoDefaultId());
        hhCfg.setClienteUf(src.getClienteUf());
        hhCfg.setEmpresaId(src.getEmpresaId());
        hhCfg.setRegimeTributario(src.getRegimeTributario()); // regime do portal (SIMPLES/NORMAL) -> tributacao do ProdutoStep
        hhCfg.setTabelasSelecionadas(src.getTabelasSelecionadas());

        this.ctx = new MigracaoContext(hhCfg);
        this.ctx.setOrigemConn(syspdvCtx.getOrigemConn());   // Firebird
        this.ctx.setDestinoConn(syspdvCtx.getDestinoConn()); // H2/MySQL
        this.listener    = listener;
        this.cancelCheck = cancelCheck;
    }

    @Override
    public String getNome() { return NOME; }

    @Override
    public void executar(Connection conn) throws Exception {

        List<MigracaoStep> steps = buildSteps();
        int total = steps.size();
        log("[HOST-HOTLINE] Iniciando " + total + " steps (Firebird -> lc_sistemas)...");

        for (int i = 0; i < total; i++) {
            if (isCancelado()) {
                throw new MigracaoException(NOME, "Cancelado no step " + (i + 1) + "/" + total);
            }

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
                    "Migracao interrompida em '" + nome + "': " + e.getMessage(), e);

            } finally {
                step.cleanup(ctx);
            }
        }

        log("[HOST-HOTLINE] Todos os steps concluidos.");
    }

    private List<MigracaoStep> buildSteps() {
        Set<String> sel  = ctx.getConfig().getTabelasSelecionadas();
        boolean     tudo = !ctx.getConfig().temSelecao();

        if (tudo) {
            log("[HOST-HOTLINE] Executando todos os steps.");
        } else {
            log("[HOST-HOTLINE] Tabelas selecionadas: " + sel);
        }

        List<MigracaoStep> steps = new ArrayList<>();

        if (tudo || sel.contains("NCM"))            steps.add(new NcmStep());
        if (tudo || sel.contains("CEST"))           steps.add(new CestStep());
        if (tudo || sel.contains("CATEGORIA"))      steps.add(new CategoriaStep());
        if (tudo || sel.contains("FABRICANTE"))     steps.add(new FabricanteStep());
        if (tudo || sel.contains("UNIDADE"))        steps.add(new UnidadeStep());
        if (tudo || sel.contains("CST"))            steps.add(new CstCfopStep());
        if (tudo || sel.contains("SUBCATEGORIA"))   steps.add(new SubcategoriaStep());
        if (tudo || sel.contains("FORNECEDORES"))   steps.add(new FornecedorStep());
        if (tudo || sel.contains("PRODUTO"))        steps.add(new ProdutoStep());
        if (tudo || sel.contains("CLIENTE"))        steps.add(new ClienteStep());
        if (tudo || sel.contains("RECEBER"))        steps.add(new ReceberStep());
        if (tudo || sel.contains("PAGAR"))          steps.add(new PagarStep());

        steps.add(new AjustePosMigracaoStep());
        steps.add(new AjusteFornecedorStep());
        steps.add(new AjusteProdutoStep());
        steps.add(new AjusteCategoriaStep());
        steps.add(new AjusteUnidadeStep());
        steps.add(new AjusteClienteStep());
        steps.add(new AjusteEstoqueStep());

        if (tudo || sel.contains("GRUPO_TRIBUTACAO")) steps.add(new GrupoTributacaoStep());

        log("[HOST-HOTLINE] Steps a executar (" + steps.size() + "): "
            + steps.stream().map(MigracaoStep::getNome)
                   .collect(java.util.stream.Collectors.joining(", ")));

        return steps;
    }

    private boolean isCancelado() {
        return cancelCheck != null && cancelCheck.isCancelado();
    }

    private void log(String msg) {
        LOG.info(msg);
        if (listener != null) listener.onLog(msg);
    }

    private void stepInicio(String nome, int atual, int total) {
        if (listener != null) listener.onStepInicio(nome, atual, total);
    }

    private void stepConcluido(String nome, int ins, int ign, int err, boolean ok) {
        if (listener != null) listener.onStepConcluido(nome, ins, ign, err, ok);
    }
}

package br.com.lcsistemas.syspdv.supermarket;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.step.*;
import br.com.lcsistemas.syspdv.supermarket.step.*;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Estratégia de migração SUPERMARKET (Sam System Informática) — origem <b>MySQL</b> via
 * dump {@code .sql} (schema {@code supermarketdb}, restaurado em container 5.7 pelo
 * {@code GerenciadorMysqlDump}), destino lc_sistemas.
 *
 * <p>Origem = Access 97 exportado para dump MySQL de staging (mercadorias/mercadorias2/
 * clientes/clientes2/fornecedores). Regime SIMPLES NACIONAL (CST tabela B). Escopo:
 * PRODUTO (mercadorias⋈mercadorias2) / FORNECEDOR / CLIENTE (clientes⋈clientes2) +
 * lookups (Categoria por depart, Unidade por tipoun). SEM NCM/CEST (inexistentes na origem)
 * e SEM contas a receber/pagar (fora do escopo).
 *
 * <p>Dependências: PRODUTO → FORNECEDOR (mercadorias.codforn → mapa). Isolado em
 * br.com.lcsistemas.syspdv.supermarket (steps compartilhados apenas de leitura).
 */
public class MigracaoSupermarket implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoSupermarket.class.getName());
    private static final String NOME = "MigracaoSupermarket";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final CancelCheck cancelCheck;

    public MigracaoSupermarket(MigracaoContext ctx,
                               MigracaoEngine.ProgressListener listener,
                               CancelCheck cancelCheck) {
        this.ctx = ctx; this.listener = listener; this.cancelCheck = cancelCheck;
    }

    @Override public String getNome() { return NOME; }

    @Override
    public void executar(Connection conn) throws Exception {
        List<MigracaoStep> steps = buildSteps();
        int total = steps.size();
        log("[SUPERMARKET] Iniciando " + total + " steps (Supermarket/Sam MySQL dump → lc_sistemas)...");

        for (int i = 0; i < total; i++) {
            if (isCancelado()) throw new MigracaoException(NOME, "Cancelado no step " + (i + 1) + "/" + total);

            MigracaoStep step = steps.get(i);
            String nome = step.getNome();
            stepInicio(nome, i + 1, total);
            log("[Step " + (i + 1) + "/" + total + "] " + nome + " — executando...");

            try {
                step.prepare(ctx);
                step.execute(ctx);
                ctx.getDestinoConn().commit();

                MigracaoContext.StepStats s = ctx.getStats().get(nome);
                int insR = s != null ? s.inseridos : 0;
                int ignR = s != null ? s.ignorados : 0;
                int errR = s != null ? s.erros     : 0;
                log("[Step " + (i + 1) + "/" + total + "] " + nome
                    + " — OK. inseridos=" + insR + " ignorados=" + ignR + " erros=" + errR);

                if (errR > 0) {
                    @SuppressWarnings("unchecked")
                    java.util.List<String> amostras = (java.util.List<String>) ctx.get("amostraErros_" + nome);
                    if (amostras != null && !amostras.isEmpty()) {
                        log("[Step " + (i + 1) + "/" + total + "] " + nome
                            + " — Amostra dos primeiros " + amostras.size() + " erro(s):");
                        for (String em : amostras) log("    • " + em);
                    }
                }
                stepConcluido(nome, insR, ignR, errR, true);

            } catch (MigracaoException e) {
                log("[Step " + (i + 1) + "/" + total + "] " + nome + " — FALHOU: " + e.getMessage());
                try { ctx.getDestinoConn().rollback(); } catch (Exception rb) { /* ignora */ }
                step.rollback(ctx);
                stepConcluido(nome, 0, 0, 0, false);
                step.cleanup(ctx);
                throw new MigracaoException(NOME,
                    "Migração interrompida em '" + nome + "': " + e.getMessage(), e);
            } finally {
                step.cleanup(ctx);
            }
        }
        log("[SUPERMARKET] Todos os steps concluídos. Controle retorna ao MigracaoEngine.");
    }

    private List<MigracaoStep> buildSteps() {
        Set<String> sel  = ctx.getConfig().getTabelasSelecionadas();
        boolean     tudo = !ctx.getConfig().temSelecao();
        List<MigracaoStep> steps = new ArrayList<>();

        boolean comProduto    = tudo || sel.contains("PRODUTO");
        boolean comFornecedor = tudo || sel.contains("FORNECEDORES");
        boolean comCliente    = tudo || sel.contains("CLIENTE");

        // Dependência: PRODUTO precisa do mapa de FORNECEDOR (mercadorias.codforn)
        if (comProduto) comFornecedor = true;

        // Cadastros/tributos derivados do produto (mapas para o ProdutoStep)
        if (comProduto || sel.contains("CATEGORIA")) steps.add(new SupermarketCategoriaStep());
        if (comProduto || sel.contains("UNIDADE"))   steps.add(new SupermarketUnidadeStep());
        if (comProduto || sel.contains("CST"))       steps.add(new SupermarketCstCfopStep());

        if (comFornecedor)                           steps.add(new SupermarketFornecedorStep());
        if (comProduto)                              steps.add(new SupermarketProdutoStep());
        if (comCliente)                              steps.add(new SupermarketClienteStep());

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

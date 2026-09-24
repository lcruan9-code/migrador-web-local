package br.com.lcsistemas.syspdv.ecocentauro;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.ecocentauro.step.*;
import br.com.lcsistemas.syspdv.step.AjusteGeralStep;
import br.com.lcsistemas.syspdv.step.AjustePosMigracaoStep;
import br.com.lcsistemas.syspdv.step.GrupoTributacaoStep;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Estratégia de migração ECO CENTAURO — origem <b>Firebird</b>, destino lc_sistemas.
 *
 * <p>O sistema entrega o banco com a extensão <b>.ECO</b>, mas o arquivo é um Firebird comum:
 * o worker aceita a extensão e abre como qualquer .FDB.
 *
 * <p>Tabelas de origem: {@code TESTPRODUTOGERAL} (cadastro do produto) ⋈ {@code TESTPRODUTO}
 * (preço, custo e estoque POR EMPRESA), {@code TESTFABRICANTE}, {@code TESTGRUPO} → categoria,
 * {@code TESTSUBGRUPO} → subcategoria, {@code TESTGRUPOICMS} → a tributação,
 * {@code TRECCLIENTEGERAL} → cliente, {@code TPAGFORNECEDOR} → fornecedor,
 * {@code TRECPARCELA} → receber e {@code TPAGPARCELA} → pagar (os dois só com
 * {@code valorpendente > 0}).
 *
 * <p>O script confere a empresa em todo bloco ({@code WHERE empresa = 1}); a base de
 * referência tem uma empresa só — ver {@code EcoUtil.EMPRESA_ORIGEM}.
 *
 * <p>Tudo que o script faz NA ORIGEM (ALTER TABLE + UPDATE com JOIN para criar id_fabricante,
 * id_categoria, id_cidade, cst…) vira mapa em memória: a origem do worker é somente-leitura.
 *
 * <p>Isolado em {@code br.com.lcsistemas.syspdv.ecocentauro}.
 */
public class MigracaoEcoCentauro implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoEcoCentauro.class.getName());
    private static final String NOME = "MigracaoEcoCentauro";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final CancelCheck cancelCheck;

    public MigracaoEcoCentauro(MigracaoContext ctx,
                       MigracaoEngine.ProgressListener listener,
                       CancelCheck cancelCheck) {
        this.ctx = ctx; this.listener = listener; this.cancelCheck = cancelCheck;
    }

    @Override public String getNome() { return NOME; }

    @Override
    public void executar(Connection conn) throws Exception {
        List<MigracaoStep> steps = buildSteps();
        int total = steps.size();
        log("[ECO CENTAURO] Iniciando " + total + " steps (ECO CENTAURO Firebird → lc_sistemas)...");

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

                MigracaoContext.StepStats st = ctx.getStats().get(nome);
                int insR = st != null ? st.inseridos : 0;
                int ignR = st != null ? st.ignorados : 0;
                int errR = st != null ? st.erros     : 0;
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
        log("[ECO CENTAURO] Todos os steps concluídos. Controle retorna ao MigracaoEngine.");
    }

    private List<MigracaoStep> buildSteps() {
        Set<String> sel  = ctx.getConfig().getTabelasSelecionadas();
        boolean     tudo = !ctx.getConfig().temSelecao();
        List<MigracaoStep> steps = new ArrayList<MigracaoStep>();

        boolean comProduto    = tudo || sel.contains("PRODUTO");
        boolean comFornecedor = tudo || sel.contains("FORNECEDORES");
        boolean comCliente    = tudo || sel.contains("CLIENTE");
        boolean comReceber    = tudo || sel.contains("RECEBER");
        boolean comPagar      = tudo || sel.contains("PAGAR");

        // Dependências: FORNECEDOR p/ PRODUTO e PAGAR; CLIENTE p/ RECEBER
        if (comProduto) comFornecedor = true;
        if (comPagar)   comFornecedor = true;
        if (comReceber) comCliente    = true;

        if (comProduto || sel.contains("FABRICANTE"))   steps.add(new EcoFabricanteStep());
        if (comProduto || sel.contains("CATEGORIA"))    steps.add(new EcoCategoriaStep());
        if (comProduto || sel.contains("SUBCATEGORIA")) steps.add(new EcoSubcategoriaStep());
        if (comProduto || sel.contains("UNIDADE"))      steps.add(new EcoUnidadeStep());
        if (comProduto || sel.contains("NCM"))          steps.add(new EcoNcmStep());
        if (comProduto)                                 steps.add(new EcoProdutoStep());
        if (comFornecedor)                              steps.add(new EcoFornecedorStep());
        if (comCliente)                                 steps.add(new EcoClienteStep());
        if (comReceber)                                 steps.add(new EcoReceberStep());
        if (comPagar)                                   steps.add(new EcoPagarStep());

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

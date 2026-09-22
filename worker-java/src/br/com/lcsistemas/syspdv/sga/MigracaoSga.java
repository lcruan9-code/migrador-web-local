package br.com.lcsistemas.syspdv.sga;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.step.*;
import br.com.lcsistemas.syspdv.sga.step.*;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Estratégia de migração SGA SISTEMAS — origem <b>Firebird</b> (SAC4WIN.FDB).
 *
 * <p>Tabelas origem: PRODUTOS (+ RESUMOESTOQUEMES p/ estoque, PROREFERENCIA p/
 * fornecedor+referência, GRUPOS p/ categoria, SUBGRUPOS p/ subcategoria, MARCAS p/
 * fabricante), CLIENTES/FORNECEDORES (+ CEPS p/ endereço, cidade por IBGE direto),
 * ARECEBER (+ VENDAS/RECEBIMENTOS), APAGAR (+ COMPRAS/FORNECEDORES). Tributação por
 * REGIME via {@link SgaCstCfopStep}. <b>TEM contas a receber e a pagar.</b> Isolado
 * em br.com.lcsistemas.syspdv.sga.
 */
public class MigracaoSga implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoSga.class.getName());
    private static final String NOME = "MigracaoSga";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final CancelCheck cancelCheck;

    public MigracaoSga(MigracaoContext ctx,
                        MigracaoEngine.ProgressListener listener,
                        CancelCheck cancelCheck) {
        this.ctx = ctx; this.listener = listener; this.cancelCheck = cancelCheck;
    }

    @Override public String getNome() { return NOME; }

    @Override
    public void executar(Connection conn) throws Exception {
        log("[SGA] Criando índices temporários no Firebird...");
        criarIndicesTemporarios(ctx);

        List<MigracaoStep> steps = buildSteps();
        int total = steps.size();
        log("[SGA] Iniciando " + total + " steps (SGA SISTEMAS Firebird → lc_sistemas)...");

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
                removerIndicesTemporarios(ctx);
                throw new MigracaoException(NOME,
                    "Migração interrompida em '" + nome + "': " + e.getMessage(), e);
            } finally {
                step.cleanup(ctx);
            }
        }
        removerIndicesTemporarios(ctx);
        log("[SGA] Todos os steps concluídos. Controle retorna ao MigracaoEngine.");
    }

    private List<MigracaoStep> buildSteps() {
        Set<String> sel  = ctx.getConfig().getTabelasSelecionadas();
        boolean     tudo = !ctx.getConfig().temSelecao();
        List<MigracaoStep> steps = new ArrayList<>();

        boolean comProduto    = tudo || sel.contains("PRODUTO");
        boolean comFornecedor = tudo || sel.contains("FORNECEDORES");
        boolean comCliente    = tudo || sel.contains("CLIENTE");
        boolean comReceber    = tudo || sel.contains("RECEBER");
        boolean comPagar      = tudo || sel.contains("PAGAR");

        if (comPagar)   comFornecedor = true;
        if (comReceber) comCliente    = true;

        if (comProduto || sel.contains("NCM"))       steps.add(new SgaNcmStep());
        if (comProduto || sel.contains("CEST"))      steps.add(new SgaCestStep());
        if (comProduto || sel.contains("CATEGORIA")) steps.add(new SgaCategoriaStep());
        if (comProduto) steps.add(new SgaSubcategoriaStep());
        if (comProduto) steps.add(new SgaFabricanteStep());
        if (comProduto || sel.contains("UNIDADE"))   steps.add(new SgaUnidadeStep());
        if (comProduto || sel.contains("CST"))       steps.add(new SgaCstCfopStep());

        if (comFornecedor) steps.add(new SgaFornecedorStep());
        if (comProduto)    steps.add(new SgaProdutoStep());
        if (comCliente)    steps.add(new SgaClienteStep());
        if (comReceber)    steps.add(new SgaReceberStep());
        if (comPagar)      steps.add(new SgaPagarStep());

        steps.add(new AjustePosMigracaoStep());
        steps.add(new AjusteGeralStep());
        if (comProduto || sel.contains("GRUPO_TRIBUTACAO")) steps.add(new GrupoTributacaoStep());

        return steps;
    }

    // ── Índices temporários Firebird SGA (best-effort — banco de origem grande, 35k+ produtos) ──

    private void criarIndicesTemporarios(MigracaoContext ctx) {
        String[] idxs = {
            "CREATE INDEX IDX_SGA_PRO_GRUPO    ON PRODUTOS(IDGRUPO)",
            "CREATE INDEX IDX_SGA_PRO_SUBGRUPO ON PRODUTOS(IDSUBGRUPO)",
            "CREATE INDEX IDX_SGA_PRO_MARCA    ON PRODUTOS(IDMARCA)",
            "CREATE INDEX IDX_SGA_PROREF_PROD  ON PROREFERENCIA(IDPRODUTO)",
            "CREATE INDEX IDX_SGA_RESUMO_PROD  ON RESUMOESTOQUEMES(IDPRODUTO)",
            "CREATE INDEX IDX_SGA_CEPS_ID      ON CEPS(IDCEP)",
            "CREATE INDEX IDX_SGA_FORN_CEP     ON FORNECEDORES(IDCEP)",
            "CREATE INDEX IDX_SGA_CLI_CEP      ON CLIENTES(IDCEP)",
            "CREATE INDEX IDX_SGA_ARREC_COMPRA ON ARECEBER(IDCOMPRA)",
            "CREATE INDEX IDX_SGA_ARREC_PARC   ON ARECEBER(IDPARCELA)",
            "CREATE INDEX IDX_SGA_VENDAS_COMPRA ON VENDAS(IDCOMPRA)",
            "CREATE INDEX IDX_SGA_APAGAR_COMPRA ON APAGAR(IDCOMPRA)",
            "CREATE INDEX IDX_SGA_COMPRAS_FORN  ON COMPRAS(IDFORNECEDOR)"
        };
        executarMelhorEsforco(ctx.getOrigemConn(), idxs, "criação de índices Firebird SGA");
    }

    private void removerIndicesTemporarios(MigracaoContext ctx) {
        String[] drops = {
            "DROP INDEX IDX_SGA_PRO_GRUPO", "DROP INDEX IDX_SGA_PRO_SUBGRUPO",
            "DROP INDEX IDX_SGA_PRO_MARCA", "DROP INDEX IDX_SGA_PROREF_PROD",
            "DROP INDEX IDX_SGA_RESUMO_PROD", "DROP INDEX IDX_SGA_CEPS_ID",
            "DROP INDEX IDX_SGA_FORN_CEP", "DROP INDEX IDX_SGA_CLI_CEP",
            "DROP INDEX IDX_SGA_ARREC_COMPRA", "DROP INDEX IDX_SGA_ARREC_PARC",
            "DROP INDEX IDX_SGA_VENDAS_COMPRA", "DROP INDEX IDX_SGA_APAGAR_COMPRA",
            "DROP INDEX IDX_SGA_COMPRAS_FORN"
        };
        executarMelhorEsforco(ctx.getOrigemConn(), drops, "remoção de índices Firebird SGA");
    }

    private void executarMelhorEsforco(Connection conn, String[] sqls, String descricao) {
        Statement stmt = null;
        try {
            stmt = conn.createStatement();
            for (String sql : sqls) {
                try { stmt.execute(sql); }
                catch (SQLException e) { LOG.fine("[" + descricao + "] ignorado: " + e.getMessage()); }
            }
        } catch (SQLException e) {
            LOG.warning("Erro ao executar " + descricao + ": " + e.getMessage());
        } finally {
            if (stmt != null) try { stmt.close(); } catch (SQLException ignored) {}
        }
    }

    private boolean isCancelado() { return cancelCheck != null && cancelCheck.isCancelado(); }
    private void log(String msg) { if (listener != null) listener.onLog(msg); }
    private void stepInicio(String n, int a, int t) { if (listener != null) listener.onStepInicio(n, a, t); }
    private void stepConcluido(String n, int ins, int ign, int err, boolean ok) {
        if (listener != null) listener.onStepConcluido(n, ins, ign, err, ok);
    }
}

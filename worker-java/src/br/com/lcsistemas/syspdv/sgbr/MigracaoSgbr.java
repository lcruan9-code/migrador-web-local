package br.com.lcsistemas.syspdv.sgbr;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.step.*;
import br.com.lcsistemas.syspdv.sgbr.step.*;
import br.com.lcsistemas.syspdv.step.ajuste.*;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Estratégia de migração para SGBR — Firebird BASESGMASTER.FDB.
 *
 * <p>Tabelas de origem (Firebird, prefixo T):
 * <ul>
 *   <li>TESTOQUE — produtos/estoque</li>
 *   <li>TFORNECEDOR — fornecedores</li>
 *   <li>TCLIENTE — clientes</li>
 *   <li>TRECEBER — contas a receber</li>
 *   <li>TPAGAR — contas a pagar</li>
 * </ul>
 *
 * <p>Steps SGBR* lêem exclusivamente das tabelas com prefixo T.
 * Não reutiliza steps GDoor* ou syspdv.
 */
public class MigracaoSgbr implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoSgbr.class.getName());
    private static final String NOME = "MigracaoSgbr";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final AdaptadorMigracao.CancelCheck cancelCheck;

    public MigracaoSgbr(MigracaoContext ctx,
                        MigracaoEngine.ProgressListener listener,
                        AdaptadorMigracao.CancelCheck cancelCheck) {
        this.ctx         = ctx;
        this.listener    = listener;
        this.cancelCheck = cancelCheck;
    }

    @Override
    public String getNome() { return NOME; }

    @Override
    public void executar(Connection conn) throws Exception {

        log("[Sgbr] Criando índices temporários no Firebird (SGBR)...");
        criarIndicesTemporarios(ctx);
        log("[Sgbr] Índices criados.");

        if (isCancelado()) throw new MigracaoException(NOME, "Cancelado antes dos steps.");

        List<MigracaoStep> steps = buildSteps();
        int total = steps.size();
        log("[Sgbr] Iniciando " + total + " steps...");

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
                log("[Step " + (i + 1) + "/" + total + "] " + nome
                    + " — FALHOU: " + e.getMessage());
                try { ctx.getDestinoConn().rollback(); } catch (Exception rb) { /* ignora */ }
                step.rollback(ctx);

                MigracaoContext.StepStats s = ctx.getStats().get(nome);
                int ins = s != null ? s.inseridos : 0;
                int ign = s != null ? s.ignorados : 0;
                int err = s != null ? s.erros     : 0;
                stepConcluido(nome, ins, ign, err, false);
                step.cleanup(ctx);

                throw new MigracaoException(NOME,
                    "Migração interrompida em '" + nome + "': " + e.getMessage(), e);
            } finally {
                step.cleanup(ctx);
            }
        }

        removerIndicesTemporarios(ctx);
        log("[Sgbr] Todos os steps concluídos. Controle retorna ao MigracaoEngine.");
    }

    // ── Lista de steps SGBR ──────────────────────────────────────────────────
    // Ordem canônica: lookup → produto → cliente → financeiro → ajustes

    private List<MigracaoStep> buildSteps() {
        Set<String> sel  = ctx.getConfig().getTabelasSelecionadas();
        boolean     tudo = !ctx.getConfig().temSelecao();
        List<MigracaoStep> steps = new ArrayList<MigracaoStep>();

        boolean comProduto    = tudo || sel.contains("PRODUTO");
        boolean comFornecedor = tudo || sel.contains("FORNECEDORES");
        boolean comCliente    = tudo || sel.contains("CLIENTE");
        boolean comReceber    = tudo || sel.contains("RECEBER");
        boolean comPagar      = tudo || sel.contains("PAGAR");

        // Lookups de produto (NCM, unidade, CEST, categoria sempre incluídos se produto)
        if (tudo || sel.contains("NCM")      || comProduto)    steps.add(new SgbrNcmStep());
        if (tudo || sel.contains("UNIDADE")  || comProduto)    steps.add(new SgbrUnidadeStep());
        if (tudo || sel.contains("CEST")     || comProduto)    steps.add(new SgbrCestStep());
        if (tudo || sel.contains("CATEGORIA")|| comProduto)    steps.add(new SgbrCategoriaStep());
        if (tudo || sel.contains("CST")      || comProduto)    steps.add(new SgbrCstCfopStep());

        // Fabricante e subcategoria — lookup auxiliar de produto
        if (comProduto) steps.add(new SgbrFabricanteStep());
        if (comProduto) steps.add(new SgbrSubcategoriaStep());

        // Fornecedor — necessário para produto (FK) e para pagar
        if (comFornecedor || comProduto || comPagar) steps.add(new SgbrFornecedorStep());

        // Produto
        if (comProduto) steps.add(new SgbrProdutoStep());

        // Cliente
        if (comCliente || comReceber) steps.add(new SgbrClienteStep());

        // Financeiro
        if (comReceber) steps.add(new SgbrReceberStep());
        if (comPagar)   steps.add(new SgbrPagarStep());

        // Ajustes sempre ao final
        steps.add(new AjustePosMigracaoStep());
        steps.add(new AjusteGeralStep());
        if (tudo || sel.contains("GRUPO_TRIBUTACAO")) steps.add(new GrupoTributacaoStep());

        return steps;
    }

    // ── Índices temporários Firebird SGBR ─────────────────────────────────────

    private void criarIndicesTemporarios(MigracaoContext ctx) {
        String[] idxs = {
            "CREATE INDEX IDX_TESTO_NCM    ON TESTOQUE   (ncm)",
            "CREATE INDEX IDX_TESTO_FORN   ON TESTOQUE   (codfornecedor)",
            "CREATE INDEX IDX_TESTO_UNID   ON TESTOQUE   (unidade)",
            "CREATE INDEX IDX_TESTO_CEST   ON TESTOQUE   (cest)",
            "CREATE INDEX IDX_TESTO_GRUPO  ON TESTOQUE   (grupo)",
            "CREATE INDEX IDX_TESTO_CSOSN  ON TESTOQUE   (csosn)",
            "CREATE INDEX IDX_TESTO_MARCA  ON TESTOQUE   (marca)",
            "CREATE INDEX IDX_TESTO_SUBGR  ON TESTOQUE   (subgrupo)",
            "CREATE INDEX IDX_TFORN_CTRL   ON TFORNECEDOR(controle)",
            "CREATE INDEX IDX_TCLI_CTRL    ON TCLIENTE   (controle)",
            "CREATE INDEX IDX_TREC_CLI     ON TRECEBER   (cliente)",
            "CREATE INDEX IDX_TPAG_FORN    ON TPAGAR     (fornecedor)"
        };
        executarMelhorEsforco(ctx.getOrigemConn(), idxs, "criação de índices Firebird SGBR");
    }

    private void removerIndicesTemporarios(MigracaoContext ctx) {
        String[] drops = {
            "DROP INDEX IDX_TESTO_NCM",
            "DROP INDEX IDX_TESTO_FORN",
            "DROP INDEX IDX_TESTO_UNID",
            "DROP INDEX IDX_TESTO_CEST",
            "DROP INDEX IDX_TESTO_GRUPO",
            "DROP INDEX IDX_TESTO_CSOSN",
            "DROP INDEX IDX_TESTO_MARCA",
            "DROP INDEX IDX_TESTO_SUBGR",
            "DROP INDEX IDX_TFORN_CTRL",
            "DROP INDEX IDX_TCLI_CTRL",
            "DROP INDEX IDX_TREC_CLI",
            "DROP INDEX IDX_TPAG_FORN"
        };
        executarMelhorEsforco(ctx.getOrigemConn(), drops, "remoção de índices Firebird SGBR");
    }

    private void executarMelhorEsforco(Connection conn, String[] sqls, String descricao) {
        Statement stmt = null;
        try {
            stmt = conn.createStatement();
            for (String sql : sqls) {
                try { stmt.execute(sql); }
                catch (SQLException e) {
                    LOG.fine("[" + descricao + "] ignorado: " + e.getMessage());
                }
            }
        } catch (SQLException e) {
            LOG.warning("Erro ao executar " + descricao + ": " + e.getMessage());
        } finally {
            if (stmt != null) try { stmt.close(); } catch (SQLException ignored) {}
        }
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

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

package br.com.lcsistemas.syspdv.rcafarma;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.rcafarma.step.*;
import br.com.lcsistemas.syspdv.step.*;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Migracao RCA FARMA — origem <b>SQL Server</b> (.BAK, schema dbo), destino lc_sistemas.
 *
 * <p>O nome e' do fabricante do software, nao do ramo do cliente: a base medida em
 * 14/12/2026 e' de um <b>supermercado</b> (SUPERMERCADO LAC LTDA / AUTO SERVICOS SERVE BEM,
 * Sao Francisco de Itabapoana/RJ, Simples Nacional).
 *
 * <h3>Escopo: produto, cliente e contas a receber. Mais nada — e por falta de dado.</h3>
 * <ul>
 *   <li><b>Fornecedor nao existe:</b> {@code PessoaFornecedor} tem 0 linhas.</li>
 *   <li><b>Contas a pagar nao existe:</b> {@code ContasAPagar}, {@code VendasDuplicatas},
 *       {@code Conta}, {@code EntradaNF} e {@code ContaMovimentacao}, todas com 0 linhas.</li>
 * </ul>
 * Decisao do operador em 14/12/2026, com esses numeros na mao: seguir sem os dois.
 *
 * <h3>Uma empresa so', e mesmo assim sem id fixo</h3>
 * {@code Empresa} tem 1 linha ({@code B2F40DF04B}) e cada produto tem exatamente um preco e
 * um imposto. O script do setor fixava esse codigo nos WHERE; aqui nao se fixa — ver
 * {@link br.com.lcsistemas.syspdv.rcafarma.step.RcaFarmaProdutoStep}.
 *
 * <p>Isolado em {@code br.com.lcsistemas.syspdv.rcafarma} (CONTRATO §6).
 */
public class MigracaoRcaFarma implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoRcaFarma.class.getName());
    private static final String NOME = "MigracaoRcaFarma";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final CancelCheck cancelCheck;

    public MigracaoRcaFarma(MigracaoContext ctx,
                            MigracaoEngine.ProgressListener listener,
                            CancelCheck cancelCheck) {
        this.ctx = ctx; this.listener = listener; this.cancelCheck = cancelCheck;
    }

    @Override public String getNome() { return NOME; }

    @Override
    public void executar(Connection conn) throws Exception {
        List<MigracaoStep> steps = buildSteps();
        int total = steps.size();
        log("[RCAFARMA] Iniciando " + total + " steps (RCA FARMA SQL Server -> lc_sistemas)...");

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
                    "Migracao interrompida em '" + nome + "': " + e.getMessage(), e);
            } finally {
                step.cleanup(ctx);
            }
        }
        log("[RCAFARMA] Todos os steps concluidos. Controle retorna ao MigracaoEngine.");
    }

    private List<MigracaoStep> buildSteps() {
        Set<String> sel  = ctx.getConfig().getTabelasSelecionadas();
        boolean     tudo = !ctx.getConfig().temSelecao();
        List<MigracaoStep> steps = new ArrayList<MigracaoStep>();

        boolean comProduto = tudo || sel.contains("PRODUTO");
        boolean comCliente = tudo || sel.contains("CLIENTE");
        boolean comReceber = tudo || sel.contains("RECEBER");

        // RECEBER depende de CLIENTE: o titulo aponta para PessoaCliente.idCliente.
        if (comReceber) comCliente = true;

        if (comProduto || sel.contains("UNIDADE"))      steps.add(new RcaFarmaUnidadeStep());
        if (comProduto || sel.contains("CATEGORIA"))    steps.add(new RcaFarmaCategoriaStep());
        if (comProduto || sel.contains("SUBCATEGORIA")) steps.add(new RcaFarmaSubcategoriaStep());
        if (comProduto || sel.contains("NCM"))          steps.add(new RcaFarmaNcmStep());
        if (comProduto || sel.contains("CEST"))         steps.add(new RcaFarmaCestStep());
        if (comProduto)                                 steps.add(new RcaFarmaProdutoStep());
        if (comCliente)                                 steps.add(new RcaFarmaClienteStep());
        if (comReceber)                                 steps.add(new RcaFarmaReceberStep());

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

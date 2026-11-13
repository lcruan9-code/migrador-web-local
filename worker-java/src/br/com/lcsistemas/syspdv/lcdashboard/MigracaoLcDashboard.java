package br.com.lcsistemas.syspdv.lcdashboard;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.lcdashboard.step.*;
import br.com.lcsistemas.syspdv.step.AjusteGeralStep;
import br.com.lcsistemas.syspdv.step.AjustePosMigracaoStep;
import br.com.lcsistemas.syspdv.step.GrupoTributacaoStep;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Estratégia de migração LC DASHBOARD — origem <b>dump MySQL</b> (.sql), destino lc_sistemas.
 *
 * <p>O LC DASHBOARD é o painel na nuvem da própria LC, num RDS da AWS. O cliente entrega um
 * {@code .rar} com <b>um dump por tabela</b> — {@code db_<codigo>_produto.sql},
 * {@code _saldoproduto.sql}, {@code _categoria.sql}, {@code _subcategoria.sql},
 * {@code _fabricante.sql}, {@code _empresa.sql} — e o banco carrega o código do cliente
 * ({@code db_23012} na base de referência), nunca o nome "lc_dashboard".
 *
 * <p><b>Escopo.</b> Só produto e estoque. A origem não tem cliente, fornecedor, contas a
 * receber, contas a pagar, NCM, CEST nem CST — não é limitação do step, é o que a base contém.
 *
 * <p><b>As duas armadilhas desta origem</b>, as duas silenciosas:
 * <ul>
 *   <li>o estoque mora em {@code saldoproduto}, e {@code produto.estoque} chega zerado — ver
 *       {@link LdProdutoStep};</li>
 *   <li>o worker restaurava só o maior {@code .sql} do {@code .rar}, que é o do produto, e o
 *       {@code saldoproduto.sql} nunca era lido — resolvido no
 *       {@code GerenciadorMysqlDump} com o {@code dumpPorTabela} do
 *       {@code RegistroSistemas}.</li>
 * </ul>
 *
 * <p>Isolado em {@code br.com.lcsistemas.syspdv.lcdashboard}.
 */
public class MigracaoLcDashboard implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoLcDashboard.class.getName());
    private static final String NOME = "MigracaoLcDashboard";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final CancelCheck cancelCheck;

    public MigracaoLcDashboard(MigracaoContext ctx,
                               MigracaoEngine.ProgressListener listener,
                               CancelCheck cancelCheck) {
        this.ctx = ctx; this.listener = listener; this.cancelCheck = cancelCheck;
    }

    @Override public String getNome() { return NOME; }

    @Override
    public void executar(Connection conn) throws Exception {
        List<MigracaoStep> steps = buildSteps();
        int total = steps.size();
        log("[LC DASHBOARD] Iniciando " + total + " steps (dump MySQL → lc_sistemas)...");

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
        log("[LC DASHBOARD] Todos os steps concluídos. Controle retorna ao MigracaoEngine.");
    }

    private List<MigracaoStep> buildSteps() {
        Set<String> sel  = ctx.getConfig().getTabelasSelecionadas();
        boolean     tudo = !ctx.getConfig().temSelecao();
        List<MigracaoStep> steps = new ArrayList<MigracaoStep>();

        boolean comProduto = tudo || sel.contains("PRODUTO");

        // Os três cadastros rodam antes do produto porque publicam os mapas de FK que ele usa.
        if (comProduto || sel.contains("CATEGORIA"))    steps.add(new LdCategoriaStep());
        if (comProduto || sel.contains("SUBCATEGORIA")) steps.add(new LdSubcategoriaStep());
        if (comProduto || sel.contains("FABRICANTE"))   steps.add(new LdFabricanteStep());
        if (comProduto)                                 steps.add(new LdProdutoStep());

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

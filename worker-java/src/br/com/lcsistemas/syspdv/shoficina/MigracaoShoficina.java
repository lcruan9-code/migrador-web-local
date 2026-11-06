package br.com.lcsistemas.syspdv.shoficina;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.shoficina.step.*;
import br.com.lcsistemas.syspdv.step.AjusteGeralStep;
import br.com.lcsistemas.syspdv.step.AjustePosMigracaoStep;
import br.com.lcsistemas.syspdv.step.GrupoTributacaoStep;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Estratégia de migração <b>SHOFICINA</b> (oficina mecânica) — origem <b>Microsoft
 * Access</b> ({@code .MDB}), destino lc_sistemas.
 *
 * <p>O {@code GerenciadorAccess} copia as tabelas do {@code .MDB} para um H2 em memória, sob
 * o schema {@code shoficina}, e os steps leem de lá como se fosse qualquer outro banco.
 * Mesmo caminho do BST SYSTEM.
 *
 * <p>Tabelas usadas: {@code ITENS} (produto e todos os cadastros de apoio, que são colunas
 * de texto dentro dele), {@code CLIENTES}, {@code FORNECEDORES} e {@code CONTAS} — esta
 * última serve ao receber e ao pagar, separada pelo {@code TIPO}.
 *
 * <p><b>Duas coisas que o script do setor erra e este pacote corrige</b>, as duas medidas na
 * base de referência de 06/11/2026:
 * <ul>
 *   <li>o <b>contas a pagar</b> sairia com 4.931 títulos e R$ 1.913.775,61 porque o critério
 *       de "em aberto" olha colunas que no pagar são sempre nulas. Em aberto mesmo: 106
 *       títulos, R$ 46.581,42 (ver {@link ShoficinaPagarStep});</li>
 *   <li>a <b>tributação</b> deixaria <b>180 dos 193</b> produtos sem CST, por um de-para
 *       incompleto e sem o ramo do Regime Normal (ver {@code ShoficinaTributacao}).</li>
 * </ul>
 *
 * <p>Isolado em {@code br.com.lcsistemas.syspdv.shoficina}.
 */
public class MigracaoShoficina implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoShoficina.class.getName());
    private static final String NOME = "MigracaoShoficina";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final CancelCheck cancelCheck;

    public MigracaoShoficina(MigracaoContext ctx,
                             MigracaoEngine.ProgressListener listener,
                             CancelCheck cancelCheck) {
        this.ctx = ctx; this.listener = listener; this.cancelCheck = cancelCheck;
    }

    @Override public String getNome() { return NOME; }

    @Override
    public void executar(Connection conn) throws Exception {
        List<MigracaoStep> steps = buildSteps();
        int total = steps.size();
        log("[SHOFICINA] Iniciando " + total + " steps (Access .MDB → lc_sistemas)...");

        for (int i = 0; i < total; i++) {
            if (isCancelado()) {
                throw new MigracaoException(NOME, "Cancelado no step " + (i + 1) + "/" + total);
            }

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

                // As amostras não são só de erro: o ProdutoStep usa este canal para avisar
                // que o catálogo desta origem vem sem preço de venda. Por isso elas são
                // exibidas quando existem, e não só quando erros > 0.
                @SuppressWarnings("unchecked")
                java.util.List<String> amostras =
                    (java.util.List<String>) ctx.get("amostraErros_" + nome);
                if (amostras != null && !amostras.isEmpty()) {
                    log("[Step " + (i + 1) + "/" + total + "] " + nome + " — avisos:");
                    for (String em : amostras) log("    • " + em);
                }
                stepConcluido(nome, insR, ignR, errR, true);

            } catch (MigracaoException e) {
                log("[Step " + (i + 1) + "/" + total + "] " + nome + " — FALHOU: "
                    + e.getMessage());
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
        log("[SHOFICINA] Todos os steps concluídos. Controle retorna ao MigracaoEngine.");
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
        // O receber liga por cliente e o pagar por fornecedor — pelo mapa que só o step de
        // cadastro monta. A dependência entra junto com quem precisa dela.
        if (comReceber) comCliente = true;
        if (comPagar)   comFornecedor = true;

        if (comProduto || sel.contains("CATEGORIA"))    steps.add(new ShoficinaCategoriaStep());
        if (comProduto || sel.contains("SUBCATEGORIA")) steps.add(new ShoficinaSubcategoriaStep());
        if (comProduto || sel.contains("FABRICANTE"))   steps.add(new ShoficinaFabricanteStep());
        if (comProduto || sel.contains("UNIDADE"))      steps.add(new ShoficinaUnidadeStep());
        if (comProduto || sel.contains("NCM"))          steps.add(new ShoficinaNcmStep());
        if (comProduto || sel.contains("CEST"))         steps.add(new ShoficinaCestStep());
        if (comFornecedor)                              steps.add(new ShoficinaFornecedorStep());
        if (comProduto)                                 steps.add(new ShoficinaProdutoStep());
        if (comCliente)                                 steps.add(new ShoficinaClienteStep());
        if (comReceber)                                 steps.add(new ShoficinaReceberStep());
        if (comPagar)                                   steps.add(new ShoficinaPagarStep());

        steps.add(new AjustePosMigracaoStep());
        steps.add(new AjusteGeralStep());
        if (comProduto || sel.contains("GRUPO_TRIBUTACAO")) steps.add(new GrupoTributacaoStep());

        return steps;
    }

    private boolean isCancelado() { return cancelCheck != null && cancelCheck.isCancelado(); }
    private void log(String msg) { LOG.info(msg); if (listener != null) listener.onLog(msg); }
    private void stepInicio(String n, int a, int t) {
        if (listener != null) listener.onStepInicio(n, a, t);
    }
    private void stepConcluido(String n, int ins, int ign, int err, boolean ok) {
        if (listener != null) listener.onStepConcluido(n, ins, ign, err, ok);
    }
}

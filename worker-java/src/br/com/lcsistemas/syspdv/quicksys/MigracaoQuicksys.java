package br.com.lcsistemas.syspdv.quicksys;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.quicksys.step.*;
import br.com.lcsistemas.syspdv.step.AjusteGeralStep;
import br.com.lcsistemas.syspdv.step.AjustePosMigracaoStep;
import br.com.lcsistemas.syspdv.step.GrupoTributacaoStep;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Estrategia de migracao QUICKSYS - origem <b>dump MySQL</b> (.sql), destino lc_sistemas.
 *
 * <p>O dump vem de um MariaDB no Windows e cria o banco com o nome do proprio cliente
 * ({@code quick} no arquivo de referencia); o worker restaura tudo no schema {@code quicksys},
 * que e o nome usado aqui e no script do setor.
 *
 * <p>Tabelas: {@code safpro} (produto) ⋈ {@code safctb} (o grupo tributario, de onde saem
 * PIS/COFINS/IPI e o CSOSN) ⋈ {@code safqdt} (estoque por centro de custo), {@code saffrn}
 * (fornecedor), {@code safcli} (cliente), {@code safgpr} (categoria) e {@code safcve}
 * (subcategoria). Unidade, marca, NCM e CEST sao texto dentro do produto.
 *
 * <p><b>Sem contas a receber nem a pagar</b>: o script do setor nao cobre o financeiro.
 *
 * <p>Tudo que o script faz NA ORIGEM (ALTER TABLE + UPDATE com JOIN para criar id_fornecedor,
 * id_categoria, id_cst, estoque...) vira mapa em memoria — e a coluna auxiliar {@code codigo}
 * que ele cria e apaga no fornecedor do LC nao existe aqui: o destino nao e mexido.
 *
 * <p>Isolado em {@code br.com.lcsistemas.syspdv.quicksys}.
 */
public class MigracaoQuicksys implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoQuicksys.class.getName());
    private static final String NOME = "MigracaoQuicksys";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final CancelCheck cancelCheck;

    public MigracaoQuicksys(MigracaoContext ctx,
                       MigracaoEngine.ProgressListener listener,
                       CancelCheck cancelCheck) {
        this.ctx = ctx; this.listener = listener; this.cancelCheck = cancelCheck;
    }

    @Override public String getNome() { return NOME; }

    @Override
    public void executar(Connection conn) throws Exception {
        List<MigracaoStep> steps = buildSteps();
        int total = steps.size();
        log("[QUICKSYS] Iniciando " + total + " steps (ECO CENTAURO Firebird → lc_sistemas)...");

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
        log("[QUICKSYS] Todos os steps concluídos. Controle retorna ao MigracaoEngine.");
    }

    private List<MigracaoStep> buildSteps() {
        Set<String> sel  = ctx.getConfig().getTabelasSelecionadas();
        boolean     tudo = !ctx.getConfig().temSelecao();
        List<MigracaoStep> steps = new ArrayList<MigracaoStep>();

        boolean comProduto    = tudo || sel.contains("PRODUTO");
        boolean comFornecedor = tudo || sel.contains("FORNECEDORES");
        boolean comCliente    = tudo || sel.contains("CLIENTE");
        // O produto liga por id_fornecedor: o fornecedor roda antes.
        if (comProduto) comFornecedor = true;

        if (comFornecedor)                              steps.add(new QsFornecedorStep());
        if (comProduto || sel.contains("CATEGORIA"))    steps.add(new QsCategoriaStep());
        if (comProduto || sel.contains("SUBCATEGORIA")) steps.add(new QsSubcategoriaStep());
        if (comProduto || sel.contains("UNIDADE"))      steps.add(new QsUnidadeStep());
        if (comProduto || sel.contains("FABRICANTE"))   steps.add(new QsFabricanteStep());
        if (comProduto || sel.contains("NCM"))          steps.add(new QsNcmStep());
        if (comProduto || sel.contains("CEST"))         steps.add(new QsCestStep());
        if (comProduto)                                 steps.add(new QsProdutoStep());
        if (comCliente)                                 steps.add(new QsClienteStep());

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

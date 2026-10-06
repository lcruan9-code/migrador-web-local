package br.com.lcsistemas.syspdv.jc;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.jc.step.*;
import br.com.lcsistemas.syspdv.step.AjusteGeralStep;
import br.com.lcsistemas.syspdv.step.AjustePosMigracaoStep;
import br.com.lcsistemas.syspdv.step.GrupoTributacaoStep;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Estrategia de migracao JC SISTEMAS - origem <b>SQL Server</b> (.BAK), destino lc_sistemas.
 *
 * <p>O banco se chama <b>Agenda</b> e o schema e o dbo. Tabelas: {@code Produtos} (com unidade,
 * NCM e CEST dentro do proprio cadastro), {@code Grupos} -> categoria, {@code Marca} ->
 * fabricante, {@code CadCli} (cliente E fornecedor na mesma tabela, separados pelo texto da
 * coluna C18) e {@code CadContas} (receber E pagar na mesma tabela, separados pelo D5).
 *
 * <p><b>Colunas sem nome.</b> CadCli vai de C1 a C35 e CadContas de D1 a D11 - o significado de
 * cada uma esta anotado no step que a le, medido no banco do cliente, nao adivinhado.
 *
 * <p><b>Subcategoria fica de fora</b>: a tabela {@code Subclasses} existe e esta vazia, e o
 * script tambem nao insere nada nela.
 *
 * <p>Tudo que o script faz NA ORIGEM (ALTER TABLE + UPDATE para criar id_unidade, id_categoria,
 * id_cst...) vira mapa em memoria: a origem do worker e somente leitura.
 *
 * <p>Isolado em {@code br.com.lcsistemas.syspdv.jc}.
 */
public class MigracaoJc implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoJc.class.getName());
    private static final String NOME = "MigracaoJc";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final CancelCheck cancelCheck;

    public MigracaoJc(MigracaoContext ctx,
                       MigracaoEngine.ProgressListener listener,
                       CancelCheck cancelCheck) {
        this.ctx = ctx; this.listener = listener; this.cancelCheck = cancelCheck;
    }

    @Override public String getNome() { return NOME; }

    @Override
    public void executar(Connection conn) throws Exception {
        List<MigracaoStep> steps = buildSteps();
        int total = steps.size();
        log("[JC SISTEMAS] Iniciando " + total + " steps (JC Sistemas SQL Server → lc_sistemas)...");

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
        log("[JC SISTEMAS] Todos os steps concluídos. Controle retorna ao MigracaoEngine.");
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

        if (comProduto || sel.contains("FABRICANTE"))   steps.add(new JcFabricanteStep());
        if (comProduto || sel.contains("CATEGORIA"))    steps.add(new JcCategoriaStep());
        if (comProduto || sel.contains("UNIDADE"))      steps.add(new JcUnidadeStep());
        if (comProduto || sel.contains("NCM"))          steps.add(new JcNcmStep());
        if (comProduto || sel.contains("CEST"))         steps.add(new JcCestStep());
        if (comFornecedor)                              steps.add(new JcFornecedorStep());
        if (comProduto)                                 steps.add(new JcProdutoStep());
        if (comCliente)                                 steps.add(new JcClienteStep());
        if (comReceber)                                 steps.add(new JcReceberStep());
        if (comPagar)                                   steps.add(new JcPagarStep());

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

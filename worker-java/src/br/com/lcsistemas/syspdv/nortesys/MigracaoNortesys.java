package br.com.lcsistemas.syspdv.nortesys;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.nortesys.step.*;
import br.com.lcsistemas.syspdv.step.AjusteGeralStep;
import br.com.lcsistemas.syspdv.step.AjustePosMigracaoStep;
import br.com.lcsistemas.syspdv.step.GrupoTributacaoStep;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Estratégia de migração NORTESYS — origem <b>SQL Server</b> (.MDF + .LDF, schema dbo,
 * banco anexado "nortesys"), destino lc_sistemas.
 *
 * <p>Tabelas de origem: {@code produtos} (cadastro, tributação e os três códigos de barras),
 * {@code prodlojas} (preços/estoque/fornecedor por loja), {@code marcas} → fabricante,
 * {@code grupos} → categoria, {@code sub_grupos} → subcategoria, {@code cadfor} → fornecedor,
 * {@code clientes} → cliente, {@code titulos} → receber (em aberto: {@code pagamento IS NULL}),
 * {@code titulosp} → pagar (em aberto: {@code valreceb = 0}).
 *
 * <p>O SCRIPT de origem foi escrito contra um <i>staging</i> MySQL, e por isso nomeia as
 * tabelas como {@code nortesys.<tabela>}; no SQL Server real elas são {@code dbo.<tabela>}.
 * Todos os {@code ALTER TABLE}/{@code UPDATE} que o script faz NA ORIGEM (colunas temporárias
 * id_fabricante, id_cidade, fornecedor_nome, …) viram mapas em memória — a origem do worker é
 * somente-leitura.
 *
 * <p>Tributação por REGIME do portal: o script só escreveu o ramo SIMPLES (tabela 'B' de
 * {@code lc_sistemas.cst}); o ramo NORMAL (tabela 'A') segue a regra padrão do worker. Ver
 * {@link NortesysProdutoStep}.
 *
 * <p>Isolado em {@code br.com.lcsistemas.syspdv.nortesys} — só StepBase e os steps
 * compartilhados de fechamento são reaproveitados.
 */
public class MigracaoNortesys implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoNortesys.class.getName());
    private static final String NOME = "MigracaoNortesys";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final CancelCheck cancelCheck;

    public MigracaoNortesys(MigracaoContext ctx,
                            MigracaoEngine.ProgressListener listener,
                            CancelCheck cancelCheck) {
        this.ctx = ctx; this.listener = listener; this.cancelCheck = cancelCheck;
    }

    @Override public String getNome() { return NOME; }

    @Override
    public void executar(Connection conn) throws Exception {
        List<MigracaoStep> steps = buildSteps();
        int total = steps.size();
        log("[NORTESYS] Iniciando " + total + " steps (NORTESYS SQL Server → lc_sistemas)...");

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
        log("[NORTESYS] Todos os steps concluídos. Controle retorna ao MigracaoEngine.");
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

        // Dependências: FORNECEDOR p/ PRODUTO e PAGAR; CLIENTE p/ RECEBER
        if (comProduto) comFornecedor = true;
        if (comPagar)   comFornecedor = true;
        if (comReceber) comCliente    = true;

        if (comProduto || sel.contains("FABRICANTE"))   steps.add(new NortesysFabricanteStep());
        if (comProduto || sel.contains("CATEGORIA"))    steps.add(new NortesysCategoriaStep());
        if (comProduto || sel.contains("SUBCATEGORIA")) steps.add(new NortesysSubcategoriaStep());
        if (comProduto || sel.contains("UNIDADE"))      steps.add(new NortesysUnidadeStep());
        if (comProduto || sel.contains("NCM"))          steps.add(new NortesysNcmStep());
        if (comProduto || sel.contains("CEST"))         steps.add(new NortesysCestStep());
        if (comFornecedor)                              steps.add(new NortesysFornecedorStep());
        if (comProduto)                                 steps.add(new NortesysProdutoStep());
        if (comCliente)                                 steps.add(new NortesysClienteStep());
        if (comReceber)                                 steps.add(new NortesysReceberStep());
        if (comPagar)                                   steps.add(new NortesysPagarStep());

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

package br.com.lcsistemas.syspdv.nex;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.nex.step.*;
import br.com.lcsistemas.syspdv.step.AjusteGeralStep;
import br.com.lcsistemas.syspdv.step.AjustePosMigracaoStep;
import br.com.lcsistemas.syspdv.step.GrupoTributacaoStep;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Estratégia de migração <b>NEX</b> — origem NexusDB (pasta {@code Dados} com um {@code .nx1}
 * por tabela), destino lc_sistemas.
 *
 * <p>Não há banco de origem para conectar: o engine abre a pasta ({@link BancoNex}) e os steps
 * leem dali, como no caminho de planilha. Quem decifra o arquivo é
 * {@code br.com.lcsistemas.syspdv.nexusdb.TabelaNexus}.
 *
 * <p>Tabelas: {@code Produto}, {@code Cliente} (cliente <b>e</b> fornecedor, separados pelo
 * booleano {@code Fornecedor}), {@code CP} (contas a pagar) e os cadastros {@code Categoria},
 * {@code Marca} e {@code Unidade}, que ligam ao produto por GUID.
 *
 * <p><b>Sem contas a receber</b>: no NEX o fiado fica em {@code Debito.nx1} / {@code Recebiveis
 * .nx1}, e as duas vieram vazias no banco de referência — {@code Credito.nx1} é crédito de
 * fidelidade, não título a receber.
 *
 * <p>Isolado em {@code br.com.lcsistemas.syspdv.nex}.
 */
public class MigracaoNex implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoNex.class.getName());
    private static final String NOME = "MigracaoNex";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final CancelCheck cancelCheck;

    public MigracaoNex(MigracaoContext ctx,
                       MigracaoEngine.ProgressListener listener,
                       CancelCheck cancelCheck) {
        this.ctx = ctx; this.listener = listener; this.cancelCheck = cancelCheck;
    }

    @Override public String getNome() { return NOME; }

    @Override
    public void executar(Connection conn) throws Exception {
        List<MigracaoStep> steps = buildSteps();
        int total = steps.size();
        log("[NEX] Iniciando " + total + " steps (NexusDB -> lc_sistemas)...");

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
        log("[NEX] Todos os steps concluídos. Controle retorna ao MigracaoEngine.");
    }

    private List<MigracaoStep> buildSteps() {
        Set<String> sel  = ctx.getConfig().getTabelasSelecionadas();
        boolean     tudo = !ctx.getConfig().temSelecao();
        List<MigracaoStep> steps = new ArrayList<MigracaoStep>();

        boolean comProduto    = tudo || sel.contains("PRODUTO");
        boolean comFornecedor = tudo || sel.contains("FORNECEDORES");
        boolean comCliente    = tudo || sel.contains("CLIENTE");
        boolean comPagar      = tudo || sel.contains("PAGAR");
        // produto liga por id_fornecedor e o contas a pagar e' do fornecedor: ele entra junto
        if (comProduto || comPagar) comFornecedor = true;

        if (comFornecedor)                            steps.add(new NexFornecedorStep());
        if (comProduto || sel.contains("CATEGORIA"))  steps.add(new NexCategoriaStep());
        if (comProduto || sel.contains("FABRICANTE")) steps.add(new NexMarcaStep());
        if (comProduto || sel.contains("UNIDADE"))    steps.add(new NexUnidadeStep());
        if (comProduto || sel.contains("NCM"))        steps.add(new NexNcmStep());
        if (comProduto)                               steps.add(new NexProdutoStep());
        if (comCliente)                               steps.add(new NexClienteStep());
        if (comPagar)                                 steps.add(new NexPagarStep());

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

package br.com.lcsistemas.syspdv.cmm;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.step.*;
import br.com.lcsistemas.syspdv.cmm.step.*;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Estratégia de migração CMM SISTEMAS — origem <b>SQL Server</b> (.BAK, schema dbo,
 * banco restaurado "cmmsistemas"), destino lc_sistemas.
 *
 * <p>Tabelas origem: Produtos (+ EstFil p/ estoque do CodFil=1, Grupos p/ categoria, Marcas p/
 * fabricante, Unidades, Tributos p/ CST/CFOP por regime), Clientes (também guarda fornecedor,
 * via CadFor=1), ContasReceber (Situacao='A'), ContasPagar (Situacao='A'). Cidade por IBGE
 * direto (CodMun). Tributação por REGIME (ids fixos do SCRIPT — ver Javadoc de
 * {@link CmmProdutoStep}). <b>TEM contas a receber e a pagar.</b> Isolado em
 * br.com.lcsistemas.syspdv.cmm.
 */
public class MigracaoCmm implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoCmm.class.getName());
    private static final String NOME = "MigracaoCmm";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final CancelCheck cancelCheck;

    public MigracaoCmm(MigracaoContext ctx,
                        MigracaoEngine.ProgressListener listener,
                        CancelCheck cancelCheck) {
        this.ctx = ctx; this.listener = listener; this.cancelCheck = cancelCheck;
    }

    @Override public String getNome() { return NOME; }

    @Override
    public void executar(Connection conn) throws Exception {
        List<MigracaoStep> steps = buildSteps();
        int total = steps.size();
        log("[CMM] Iniciando " + total + " steps (CMM SISTEMAS SQL Server → lc_sistemas)...");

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
        log("[CMM] Todos os steps concluídos. Controle retorna ao MigracaoEngine.");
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

        // Dependências: FORNECEDOR p/ PAGAR; CLIENTE p/ RECEBER.
        // PRODUTO não depende de FORNECEDOR aqui — Produtos não tem FK de fornecedor
        // (id_fornecedor sai do default 1 do AjusteGeralStep).
        if (comPagar)   comFornecedor = true;
        if (comReceber) comCliente    = true;

        if (comFornecedor)                          steps.add(new CmmFornecedorStep());
        if (comProduto || sel.contains("CATEGORIA")) steps.add(new CmmCategoriaStep());
        if (comProduto || sel.contains("FABRICANTE")) steps.add(new CmmFabricanteStep());
        if (comProduto || sel.contains("UNIDADE"))  steps.add(new CmmUnidadeStep());
        if (comProduto || sel.contains("NCM"))      steps.add(new CmmNcmStep());
        if (comProduto || sel.contains("CEST"))     steps.add(new CmmCestStep());
        if (comProduto)                             steps.add(new CmmProdutoStep());
        if (comCliente)                             steps.add(new CmmClienteStep());
        if (comReceber)                             steps.add(new CmmReceberStep());
        if (comPagar)                               steps.add(new CmmPagarStep());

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

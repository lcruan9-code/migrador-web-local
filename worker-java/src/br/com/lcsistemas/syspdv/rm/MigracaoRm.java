package br.com.lcsistemas.syspdv.rm;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.step.*;
import br.com.lcsistemas.syspdv.rm.step.*;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Estratégia de migração RM SISTEMAS — origem <b>SQL Server</b> (.MDF+.LDF, schema dbo,
 * banco anexado "rm"), destino lc_sistemas.
 *
 * <p>Tabelas origem: tab_estoque (produto + NCM/CEST/UNIDADE derivados + tributação por regime),
 * tab_fornecedor, tab_cliente, tab_receber (statusreceber='NÃO PAGO'), tab_pagar
 * (statuspagar='NÃO PAGO'). Endereço por código IBGE direto (codmunicipiofor/codmunicipiocliente).
 * Tributação por REGIME (SIMPLES → tabela B / NORMAL → tabela A). <b>TEM contas a pagar</b>
 * (diferente do ESYSTEM). Isolado em br.com.lcsistemas.syspdv.rm.
 */
public class MigracaoRm implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoRm.class.getName());
    private static final String NOME = "MigracaoRm";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final CancelCheck cancelCheck;

    public MigracaoRm(MigracaoContext ctx,
                      MigracaoEngine.ProgressListener listener,
                      CancelCheck cancelCheck) {
        this.ctx = ctx; this.listener = listener; this.cancelCheck = cancelCheck;
    }

    @Override public String getNome() { return NOME; }

    @Override
    public void executar(Connection conn) throws Exception {
        List<MigracaoStep> steps = buildSteps();
        int total = steps.size();
        log("[RM] Iniciando " + total + " steps (RM SISTEMAS SQL Server → lc_sistemas)...");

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
        log("[RM] Todos os steps concluídos. Controle retorna ao MigracaoEngine.");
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

        if (comFornecedor)                          steps.add(new RmFornecedorStep());
        if (comProduto || sel.contains("UNIDADE"))  steps.add(new RmUnidadeStep());
        if (comProduto || sel.contains("NCM"))      steps.add(new RmNcmStep());
        if (comProduto || sel.contains("CEST"))     steps.add(new RmCestStep());
        if (comProduto || sel.contains("CST"))      steps.add(new RmCstCfopStep());
        // Classificacao: categoria -> subcategoria (o pai vem do mapa) -> fabricante.
        if (comProduto || sel.contains("CATEGORIA"))   steps.add(new RmCategoriaStep());
        if (comProduto || sel.contains("CATEGORIA"))   steps.add(new RmSubcategoriaStep());
        if (comProduto || sel.contains("FABRICANTE"))  steps.add(new RmFabricanteStep());
        if (comProduto)                             steps.add(new RmProdutoStep());
        if (comCliente)                             steps.add(new RmClienteStep());
        if (comReceber)                             steps.add(new RmReceberStep());
        if (comPagar)                               steps.add(new RmPagarStep());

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

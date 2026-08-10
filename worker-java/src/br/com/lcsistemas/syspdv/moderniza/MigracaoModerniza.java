package br.com.lcsistemas.syspdv.moderniza;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.step.*;
import br.com.lcsistemas.syspdv.moderniza.step.*;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Estratégia de migração MODERNIZA (Lojamix) — origem <b>SQL Server</b> (.BAK, schema dbo,
 * banco anexado "moderniza"), destino lc_sistemas.
 *
 * <p>Tabelas origem: produto (+ saldo_estoque somado + produto_sinonimo p/ código de
 * barras/referência), entidade (flag_fornecedor=1 → fornecedor; TODAS as linhas com nome
 * → cliente, sem filtro de flag_fornecedor), unidade_medida, marca_produto,
 * hierarquia_produto (alimenta categoria E subcategoria, independentemente), cidade
 * (id_ibge), pessoa_fisica/pessoa_juridica (cpf/cnpj/ie/rg/fantasia — resolvidos via JOIN
 * direto na origem), documento_receber/documento_pagar (aberto = data_quitacao IS NULL).
 *
 * <p><b>Tributação:</b> a origem MODERNIZA NÃO tem CST/CSOSN em dbo.produto — id_cst/
 * id_cfop ficam NULL no INSERT e são preenchidos pelos defaults do AjusteGeralStep
 * compartilhado (id_cst=15, id_cfop=289), exatamente como o .txt original também
 * dependia implicitamente (ver javadoc de {@link ModernizaProdutoStep}). Isolado em
 * br.com.lcsistemas.syspdv.moderniza.
 */
public class MigracaoModerniza implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoModerniza.class.getName());
    private static final String NOME = "MigracaoModerniza";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final CancelCheck cancelCheck;

    public MigracaoModerniza(MigracaoContext ctx,
                      MigracaoEngine.ProgressListener listener,
                      CancelCheck cancelCheck) {
        this.ctx = ctx; this.listener = listener; this.cancelCheck = cancelCheck;
    }

    @Override public String getNome() { return NOME; }

    @Override
    public void executar(Connection conn) throws Exception {
        List<MigracaoStep> steps = buildSteps();
        int total = steps.size();
        log("[MODERNIZA] Iniciando " + total + " steps (MODERNIZA/Lojamix SQL Server → lc_sistemas)...");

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
        log("[MODERNIZA] Todos os steps concluídos. Controle retorna ao MigracaoEngine.");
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

        if (comFornecedor)                             steps.add(new ModernizaFornecedorStep());
        if (comProduto || sel.contains("UNIDADE"))     steps.add(new ModernizaUnidadeStep());
        if (comProduto || sel.contains("FABRICANTE"))  steps.add(new ModernizaFabricanteStep());
        if (comProduto || sel.contains("CATEGORIA"))   steps.add(new ModernizaCategoriaStep());
        if (comProduto || sel.contains("SUBCATEGORIA"))steps.add(new ModernizaSubcategoriaStep());
        if (comProduto || sel.contains("NCM"))         steps.add(new ModernizaNcmStep());
        if (comProduto || sel.contains("CEST"))        steps.add(new ModernizaCestStep());
        if (comProduto)                                steps.add(new ModernizaProdutoStep());
        if (comCliente)                                steps.add(new ModernizaClienteStep());
        if (comReceber)                                steps.add(new ModernizaReceberStep());
        if (comPagar)                                  steps.add(new ModernizaPagarStep());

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

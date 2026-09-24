package br.com.lcsistemas.syspdv.linkpro;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.step.*;
import br.com.lcsistemas.syspdv.linkpro.step.*;
import br.com.lcsistemas.syspdv.step.ajuste.*;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Estratégia de migração para LINK PRO — origem <b>PostgreSQL</b> (schema public),
 * destino lc_sistemas (H2 / SQL output).
 *
 * <p>Os steps LinkPro* lêem das tabelas Postgres (produto, marca, prod_grupo,
 * prod_subgrupo, prod_unidade, fornecedor, cliente, cidade, prod_cod_barras,
 * produto_setor_estoque, desconto_condicional_produto) via JDBC e escrevem em
 * lc_sistemas — mesmo pipeline dos demais sistemas. A instância PostgreSQL é
 * preparada em Docker pelo {@code GerenciadorPostgres} (passos [2]/[3] do
 * MigracaoEngine).
 *
 * <p><b>ESCOPO — SEM contas a receber/pagar.</b> As tabelas receber/pagar do
 * script de referência são planilhas EXCEL e NÃO existem no backup PostgreSQL
 * (só há a view vw_contas_pagar_receber). Por isso não há Receber/PagarStep.
 *
 * <p><b>Ordem dos steps (confirmada):</b> lookups (Ncm/Cest/Categoria/
 * Subcategoria/Unidade/Fabricante/CstCfop) → Fornecedor → Produto → Cliente →
 * AjustePos → AjusteGeral → GrupoTributacao (ÚLTIMO). Fornecedor roda ANTES de
 * Produto porque o Produto liga por id_fornecedor (mapa em memória).
 */
public class MigracaoLinkPro implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoLinkPro.class.getName());
    private static final String NOME = "MigracaoLinkPro";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final CancelCheck cancelCheck;

    public MigracaoLinkPro(MigracaoContext ctx,
                           MigracaoEngine.ProgressListener listener,
                           CancelCheck cancelCheck) {
        this.ctx         = ctx;
        this.listener    = listener;
        this.cancelCheck = cancelCheck;
    }

    @Override public String getNome() { return NOME; }

    @Override
    public void executar(Connection conn) throws Exception {
        List<MigracaoStep> steps = buildSteps();
        int total = steps.size();
        log("[LinkPro] Iniciando " + total + " steps...");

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

                MigracaoContext.StepStats s = ctx.getStats().get(nome);
                int ins = s != null ? s.inseridos : 0;
                int ign = s != null ? s.ignorados : 0;
                int err = s != null ? s.erros     : 0;
                log("[Step " + (i + 1) + "/" + total + "] " + nome
                    + " — OK. inseridos=" + ins + " ignorados=" + ign + " erros=" + err);

                if (err > 0) {
                    @SuppressWarnings("unchecked")
                    java.util.List<String> amostras =
                        (java.util.List<String>) ctx.get("amostraErros_" + nome);
                    if (amostras != null && !amostras.isEmpty()) {
                        log("[Step " + (i + 1) + "/" + total + "] " + nome
                            + " — Amostra dos primeiros " + amostras.size() + " erro(s):");
                        for (String em : amostras) log("    • " + em);
                    }
                }
                stepConcluido(nome, ins, ign, err, true);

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
        log("[LinkPro] Todos os steps concluídos. Controle retorna ao MigracaoEngine.");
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

        // Produto liga por id_fornecedor → Fornecedor precisa rodar antes.
        if (comProduto) comFornecedor = true;
        // O titulo do financeiro chega pelo id da contraparte: cliente p/ receber,
        // fornecedor p/ pagar. Sem o cadastro migrado nao ha em quem pendurar a conta.
        if (comReceber) comCliente    = true;
        if (comPagar)   comFornecedor = true;

        // Lookups necessários ao produto (ou se a tabela foi explicitamente marcada)
        if (comProduto || sel.contains("NCM"))          steps.add(new LinkProNcmStep());
        if (comProduto || sel.contains("CEST"))         steps.add(new LinkProCestStep());
        if (comProduto || sel.contains("CATEGORIA"))    steps.add(new LinkProCategoriaStep());
        if (comProduto || sel.contains("SUBCATEGORIA")) steps.add(new LinkProSubcategoriaStep());
        if (comProduto || sel.contains("UNIDADE"))      steps.add(new LinkProUnidadeStep());
        if (comProduto || sel.contains("FABRICANTE"))   steps.add(new LinkProFabricanteStep());
        if (comProduto || sel.contains("CST"))          steps.add(new LinkProCstCfopStep());

        if (comFornecedor)                              steps.add(new LinkProFornecedorStep());
        if (comProduto)                                 steps.add(new LinkProProdutoStep());
        if (comCliente)                                 steps.add(new LinkProClienteStep());
        if (comReceber)                                 steps.add(new LinkProReceberStep());
        if (comPagar)                                   steps.add(new LinkProPagarStep());

        // Ajustes finais — SEMPRE; GrupoTributacao é o ÚLTIMO (precisa de tudo ajustado)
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

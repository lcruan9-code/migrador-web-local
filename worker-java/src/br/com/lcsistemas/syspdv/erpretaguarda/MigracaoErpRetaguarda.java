package br.com.lcsistemas.syspdv.erpretaguarda;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.erpretaguarda.step.*;
import br.com.lcsistemas.syspdv.step.AjusteGeralStep;
import br.com.lcsistemas.syspdv.step.AjustePosMigracaoStep;
import br.com.lcsistemas.syspdv.step.GrupoTributacaoStep;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Estratégia de migração <b>ERP RETAGUARDA</b> — origem Firebird 2.5 (ODS 11), destino
 * {@code lc_sistemas}.
 *
 * <p>Tabelas usadas: {@code PRODUTO} (com preço, estoque e tributação dentro), {@code GRUPO}
 * (categoria), {@code MARCA} (fabricante), {@code PESSOA} (cliente E fornecedor, separados pelas
 * colunas {@code CLI} e {@code FORN}) e {@code CRECEBER} (contas a receber).
 *
 * <p><b>O setor já migrou este sistema 4 vezes à mão</b>, com dois scripts
 * (`2 - SCRIPT.txt`, cliente do PA; `3 - SCRIPT 2.txt`, cliente do MA). Os scripts rodavam sobre
 * um staging MySQL chamado {@code erp_retaguarda}; os nomes de coluna deles foram conferidos
 * contra o Firebird em 24/11/2026 e batem todos.
 *
 * <p><b>Cinco pontos em que este pacote NÃO segue o script</b>, cada um por uma medição:
 * <ol>
 *   <li><b>Tributação nos dois regimes.</b> O script só resolve o SIMPLES
 *       ({@code where c.tabela = 'B'}); aqui o regime da tela escolhe a tabela, e a origem tem
 *       {@code CSOSN} e {@code CSTICMS} separados. Ver {@link ErpRetProdutoStep}.</li>
 *   <li><b>Telefone em campo próprio, por ordem de utilidade.</b> O script fixava
 *       {@code whatsapp → fax}, e nesta base 153 das 361 pessoas <b>só têm whatsapp</b>: 150
 *       clientes ficariam com o único telefone num campo que ninguém olha. Ver
 *       {@link ErpRetTelefones}.</li>
 *   <li><b>Marca entra.</b> O script ignora a {@code MARCA}, e o {@code PRODUTO.FK_MARCA} está
 *       preenchido nos 2.475 produtos. Ver {@link ErpRetFabricanteStep}.</li>
 *   <li><b>Cidade pelo IBGE.</b> O script casa {@code cidades.nome = pessoa.municipio}; a origem
 *       tem {@code PESSOA.CODMUN}, que é o IBGE e acerta 357 das 361. Ver
 *       {@link ErpRetCidades}.</li>
 *   <li><b>Contas a receber entra.</b> Nenhum dos dois scripts toca no financeiro, e a
 *       {@code CRECEBER} tem 3.374 títulos — 570 em aberto, R$ 57.637,11. Ver a LIMITAÇÃO
 *       registrada em {@link ErpRetReceberStep}.</li>
 * </ol>
 *
 * <p><b>Sem contas a pagar:</b> {@code CPAGAR}, {@code CPPAGAMENTO} e {@code CPPAGAMENTO_LOTE}
 * existem com as colunas certas e <b>zero linha</b>. O grupo está bloqueado na tela do portal.
 *
 * <p>Isolado em {@code br.com.lcsistemas.syspdv.erpretaguarda}.
 */
public class MigracaoErpRetaguarda implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoErpRetaguarda.class.getName());
    private static final String NOME = "MigracaoErpRetaguarda";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final CancelCheck cancelCheck;

    public MigracaoErpRetaguarda(MigracaoContext ctx,
                                 MigracaoEngine.ProgressListener listener,
                                 CancelCheck cancelCheck) {
        this.ctx = ctx; this.listener = listener; this.cancelCheck = cancelCheck;
    }

    @Override public String getNome() { return NOME; }

    @Override
    public void executar(Connection conn) throws Exception {
        List<MigracaoStep> steps = buildSteps();
        int total = steps.size();
        log("[ERP RETAGUARDA] Iniciando " + total + " steps (Firebird -> lc_sistemas)...");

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
        log("[ERP RETAGUARDA] Todos os steps concluídos. Controle retorna ao MigracaoEngine.");
    }

    private List<MigracaoStep> buildSteps() {
        Set<String> sel  = ctx.getConfig().getTabelasSelecionadas();
        boolean     tudo = !ctx.getConfig().temSelecao();
        List<MigracaoStep> steps = new ArrayList<MigracaoStep>();

        boolean comProduto    = tudo || sel.contains("PRODUTO");
        boolean comFornecedor = tudo || sel.contains("FORNECEDORES");
        boolean comCliente    = tudo || sel.contains("CLIENTE");
        boolean comReceber    = tudo || sel.contains("RECEBER");
        // o produto liga por id_fornecedor e o receber por cliente
        if (comProduto) comFornecedor = true;
        if (comReceber) comCliente    = true;

        if (comFornecedor)                             steps.add(new ErpRetFornecedorStep());
        if (comProduto || sel.contains("CATEGORIA"))    steps.add(new ErpRetCategoriaStep());
        if (comProduto || sel.contains("FABRICANTE"))   steps.add(new ErpRetFabricanteStep());
        if (comProduto || sel.contains("UNIDADE"))      steps.add(new ErpRetUnidadeStep());
        if (comProduto || sel.contains("NCM"))          steps.add(new ErpRetNcmStep());
        if (comProduto || sel.contains("CEST"))         steps.add(new ErpRetCestStep());
        if (comProduto)                                 steps.add(new ErpRetProdutoStep());
        if (comCliente)                                 steps.add(new ErpRetClienteStep());
        if (comReceber)                                 steps.add(new ErpRetReceberStep());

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

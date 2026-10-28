package br.com.lcsistemas.syspdv.lsinsgestor;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.lsinsgestor.step.*;
import br.com.lcsistemas.syspdv.step.AjusteGeralStep;
import br.com.lcsistemas.syspdv.step.AjustePosMigracaoStep;
import br.com.lcsistemas.syspdv.step.GrupoTributacaoStep;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Estratégia de migração LSI NS GESTOR — origem <b>Firebird</b> (.FDB, ODS 11 → engine
 * 2.5), destino {@code lc_sistemas}.
 *
 * <p>Banco grande em tabelas e pequeno em dados: 593 tabelas, 319 com conteúdo, mas só 116
 * produtos, 340 clientes e 17 fornecedores na base de referência.
 *
 * <h3>O que este pacote faz que o script do setor não fazia</h3>
 *
 * <ol>
 *   <li><b>Contas a pagar</b> — era a lacuna registrada no catálogo do portal. São 80
 *       parcelas e R$ 422.435,92 em aberto.</li>
 *   <li><b>A pessoa certa no título.</b> {@code CONTAS_PARCELAS.ID_PESSOA} aponta para a
 *       ponte {@code IDCLIENTEFORNECEDOR}, não para o cliente: tratar o id como id de
 *       cliente pendura o título na ficha errada (só 2 dos 369 lançamentos a receber
 *       casariam por coincidência). Ver {@link NsGestorPessoas}.</li>
 *   <li><b>Telefone em campo próprio</b>, e não concatenado na observação.</li>
 *   <li><b>Tributação pelo regime do portal</b>, já que a origem não tem CST
 *       aproveitável.</li>
 * </ol>
 *
 * <p>De-para: {@code PRODUTO} → produto; {@code GRUPO_PRODUTO} → categoria;
 * {@code SUBGRUPO_PRODUTO} → subcategoria; {@code UNIDADE_PRODUTO} → unidade (só as que
 * algum produto usa); {@code PRODUTO.NCM} → ncm; {@code PRODUTO.CEST} → cest;
 * {@code CLIENTE} → cliente; {@code FORNECEDOR} → fornecedor; e
 * {@code CONTAS_DETALHE} ⋈ {@code CONTAS_PARCELAS} → receber ({@code TIPO = 'R'}) e pagar
 * ({@code TIPO = 'P'}).
 *
 * <p>Isolado em {@code br.com.lcsistemas.syspdv.lsinsgestor} — só o {@code StepBase} e os
 * steps compartilhados de fechamento são reaproveitados (contrato, seção 6).
 */
public class MigracaoNsGestor implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoNsGestor.class.getName());
    private static final String NOME = "MigracaoNsGestor";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final CancelCheck cancelCheck;

    public MigracaoNsGestor(MigracaoContext ctx,
                            MigracaoEngine.ProgressListener listener,
                            CancelCheck cancelCheck) {
        this.ctx = ctx; this.listener = listener; this.cancelCheck = cancelCheck;
    }

    @Override public String getNome() { return NOME; }

    @Override
    public void executar(Connection conn) throws Exception {
        List<MigracaoStep> steps = buildSteps();
        int total = steps.size();
        log("[LSI NS GESTOR] Iniciando " + total + " steps (NS GESTOR Firebird -> lc_sistemas)...");

        for (int i = 0; i < total; i++) {
            if (isCancelado()) throw new MigracaoException(NOME, "Cancelado no step " + (i + 1) + "/" + total);

            MigracaoStep step = steps.get(i);
            String nome = step.getNome();
            stepInicio(nome, i + 1, total);
            log("[Step " + (i + 1) + "/" + total + "] " + nome + " - executando...");

            try {
                step.prepare(ctx);
                step.execute(ctx);
                ctx.getDestinoConn().commit();

                MigracaoContext.StepStats st = ctx.getStats().get(nome);
                int insR = st != null ? st.inseridos : 0;
                int ignR = st != null ? st.ignorados : 0;
                int errR = st != null ? st.erros     : 0;
                log("[Step " + (i + 1) + "/" + total + "] " + nome
                    + " - OK. inseridos=" + insR + " ignorados=" + ignR + " erros=" + errR);

                if (errR > 0) {
                    @SuppressWarnings("unchecked")
                    List<String> amostras = (List<String>) ctx.get("amostraErros_" + nome);
                    if (amostras != null && !amostras.isEmpty()) {
                        log("[Step " + (i + 1) + "/" + total + "] " + nome
                            + " - Amostra dos primeiros " + amostras.size() + " erro(s):");
                        for (String em : amostras) log("    - " + em);
                    }
                }
                stepConcluido(nome, insR, ignR, errR, true);

            } catch (MigracaoException e) {
                log("[Step " + (i + 1) + "/" + total + "] " + nome + " - FALHOU: " + e.getMessage());
                try { ctx.getDestinoConn().rollback(); } catch (Exception rb) { /* ignora */ }
                step.rollback(ctx);
                stepConcluido(nome, 0, 0, 0, false);
                step.cleanup(ctx);
                throw new MigracaoException(NOME,
                    "Migracao interrompida em '" + nome + "': " + e.getMessage(), e);
            } finally {
                step.cleanup(ctx);
            }
        }
        log("[LSI NS GESTOR] Todos os steps concluidos. Controle retorna ao MigracaoEngine.");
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

        // Dependencias: CLIENTE p/ RECEBER, FORNECEDOR p/ PAGAR e p/ PRODUTO.
        if (comReceber) comCliente    = true;
        if (comPagar)   comFornecedor = true;
        if (comProduto) comFornecedor = true;

        if (comProduto || sel.contains("CATEGORIA"))    steps.add(new NsGestorCategoriaStep());
        if (comProduto || sel.contains("SUBCATEGORIA")) steps.add(new NsGestorSubcategoriaStep());
        if (comProduto || sel.contains("UNIDADE"))      steps.add(new NsGestorUnidadeStep());
        if (comProduto || sel.contains("NCM"))          steps.add(new NsGestorNcmStep());
        if (comProduto || sel.contains("CEST"))         steps.add(new NsGestorCestStep());
        if (comFornecedor)                              steps.add(new NsGestorFornecedorStep());
        if (comProduto)                                 steps.add(new NsGestorProdutoStep());
        if (comCliente)                                 steps.add(new NsGestorClienteStep());
        if (comReceber)                                 steps.add(new NsGestorReceberStep());
        if (comPagar)                                   steps.add(new NsGestorPagarStep());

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

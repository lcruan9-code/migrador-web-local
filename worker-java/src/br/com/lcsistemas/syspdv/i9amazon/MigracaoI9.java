package br.com.lcsistemas.syspdv.i9amazon;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.i9amazon.step.*;
import br.com.lcsistemas.syspdv.step.AjusteGeralStep;
import br.com.lcsistemas.syspdv.step.AjustePosMigracaoStep;
import br.com.lcsistemas.syspdv.step.GrupoTributacaoStep;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Estratégia de migração I9 AMAZON / I9 EMPRESA — origem <b>dump MySQL</b> do schema
 * {@code i9erp}, destino {@code lc_sistemas}.
 *
 * <p>O dump sai do HeidiSQL sobre um MySQL 5.5 e restaura limpo: declara o banco, não traz
 * rotina nem view, e as tabelas são minúsculas. São 181 tabelas, 71 com dados.
 *
 * <p><b>Um cadastro só para quatro papéis.</b> {@code cad_cliente} é cliente, fornecedor,
 * fabricante e transportadora ao mesmo tempo, separados por flags — e a mesma pessoa pode
 * acumular. Cada papel vira o cadastro correspondente no LC.
 *
 * <p>De-para: {@code cad_produto} → produto (com um produto a mais por código de barras
 * extra); {@code cad_categoria} → categoria; {@code cad_subcategoria} → subcategoria, na
 * categoria do pai; {@code cad_produto.unidade} → unidade; {@code ncm} e {@code cest} →
 * as tabelas do LC; {@code cad_cliente} → fabricante, fornecedor e cliente pelas flags;
 * {@code fin_receber} → receber e {@code fin_pagar} → pagar.
 *
 * <p>Isolado em {@code br.com.lcsistemas.syspdv.i9amazon} — só o {@code StepBase} e os
 * steps compartilhados de fechamento são reaproveitados (contrato, seção 6).
 */
public class MigracaoI9 implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoI9.class.getName());
    private static final String NOME = "MigracaoI9";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final CancelCheck cancelCheck;

    public MigracaoI9(MigracaoContext ctx,
                      MigracaoEngine.ProgressListener listener,
                      CancelCheck cancelCheck) {
        this.ctx = ctx; this.listener = listener; this.cancelCheck = cancelCheck;
    }

    @Override public String getNome() { return NOME; }

    @Override
    public void executar(Connection conn) throws Exception {
        List<MigracaoStep> steps = buildSteps();
        int total = steps.size();
        log("[I9] Iniciando " + total + " steps (I9 AMAZON / I9 EMPRESA -> lc_sistemas)...");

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
        log("[I9] Todos os steps concluidos. Controle retorna ao MigracaoEngine.");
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

        if (comProduto || sel.contains("CATEGORIA"))    steps.add(new I9CategoriaStep());
        if (comProduto || sel.contains("SUBCATEGORIA")) steps.add(new I9SubcategoriaStep());
        if (comProduto || sel.contains("UNIDADE"))      steps.add(new I9UnidadeStep());
        if (comProduto || sel.contains("NCM"))          steps.add(new I9NcmStep());
        if (comProduto || sel.contains("CEST"))         steps.add(new I9CestStep());
        if (comProduto || sel.contains("FABRICANTE"))   steps.add(new I9FabricanteStep());
        if (comFornecedor)                              steps.add(new I9FornecedorStep());
        if (comProduto)                                 steps.add(new I9ProdutoStep());
        if (comCliente)                                 steps.add(new I9ClienteStep());
        if (comReceber)                                 steps.add(new I9ReceberStep());
        if (comPagar)                                   steps.add(new I9PagarStep());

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

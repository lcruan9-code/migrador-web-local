package br.com.lcsistemas.syspdv.sigecomplus;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.sigecomplus.step.*;
import br.com.lcsistemas.syspdv.step.AjusteGeralStep;
import br.com.lcsistemas.syspdv.step.AjustePosMigracaoStep;
import br.com.lcsistemas.syspdv.step.GrupoTributacaoStep;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Estrategia de migracao SIGECOM PLUS - origem <b>PostgreSQL</b> (.backup), destino lc_sistemas.
 *
 * <p>O sistema e migrado de duas formas, e o setor tem um script para cada uma: o banco do
 * <b>servidor</b> (completo) e o da maquina de <b>PDV</b> (so' o catalogo, na tabela
 * {@code pdvproduto}). O operador nao escolhe: {@code SgEsquema} olha as tabelas que vieram e
 * cada step confere a sua antes de rodar — instalacao de PDV mais antiga tem as tabelas do
 * servidor sem o financeiro, e isso tambem funciona.
 *
 * <p>Tabelas do servidor: {@code produto} ⋈ {@code produtoi} (preco/estoque por loja),
 * {@code grupo} → categoria, {@code icms} → a tributacao, {@code cliente} (com
 * {@code cadbairro} e {@code cadmun}), {@code fornecedor}, {@code contapag} → pagar e
 * {@code venda} a prazo → receber.
 *
 * <p><b>Tributacao.</b> A regra de ICMS traz CSOSN e CST na mesma linha. No Simples vale o
 * CSOSN — que e o que o script NOVO do setor usa, e e' o que salva o produto isento: pelo
 * caminho antigo, do CST, o "040" nao existe na tabela de CSOSN e aqueles produtos ficariam
 * sem tributacao. No Normal vale o CST.
 *
 * <p>Tudo que os scripts fazem NA ORIGEM (ALTER TABLE + UPDATE para criar id_categoria,
 * id_cst, estoque, bairro...) vira mapa em memoria: a origem do worker e somente leitura.
 *
 * <p>Isolado em {@code br.com.lcsistemas.syspdv.sigecomplus}.
 */
public class MigracaoSigecomPlus implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoSigecomPlus.class.getName());
    private static final String NOME = "MigracaoSigecomPlus";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final CancelCheck cancelCheck;

    public MigracaoSigecomPlus(MigracaoContext ctx,
                       MigracaoEngine.ProgressListener listener,
                       CancelCheck cancelCheck) {
        this.ctx = ctx; this.listener = listener; this.cancelCheck = cancelCheck;
    }

    @Override public String getNome() { return NOME; }

    @Override
    public void executar(Connection conn) throws Exception {
        List<MigracaoStep> steps = buildSteps();
        int total = steps.size();
        log("[SIGECOM PLUS] Iniciando " + total + " steps (ECO CENTAURO Firebird → lc_sistemas)...");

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
        log("[SIGECOM PLUS] Todos os steps concluídos. Controle retorna ao MigracaoEngine.");
    }

    private List<MigracaoStep> buildSteps() {
        Set<String> sel  = ctx.getConfig().getTabelasSelecionadas();
        boolean     tudo = !ctx.getConfig().temSelecao();
        List<MigracaoStep> steps = new ArrayList<MigracaoStep>();

        boolean comProduto    = tudo || sel.contains("PRODUTO");
        boolean comFornecedor = tudo || sel.contains("FORNECEDORES");
        boolean comCliente    = tudo || sel.contains("CLIENTE");
        boolean comReceber = tudo || sel.contains("RECEBER");
        boolean comPagar   = tudo || sel.contains("PAGAR");

        // O titulo amarra na contraparte: cliente p/ receber, fornecedor p/ pagar.
        if (comReceber) comCliente    = true;
        if (comPagar)   comFornecedor = true;

        if (comProduto || sel.contains("CATEGORIA"))    steps.add(new SgCategoriaStep());
        if (comProduto || sel.contains("UNIDADE"))      steps.add(new SgUnidadeStep());
        if (comProduto || sel.contains("NCM"))          steps.add(new SgNcmStep());
        if (comProduto || sel.contains("CEST"))         steps.add(new SgCestStep());
        if (comProduto)                                 steps.add(new SgProdutoStep());
        if (comFornecedor)                              steps.add(new SgFornecedorStep());
        if (comCliente)                                 steps.add(new SgClienteStep());
        if (comReceber)                                 steps.add(new SgReceberStep());
        if (comPagar)                                   steps.add(new SgPagarStep());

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

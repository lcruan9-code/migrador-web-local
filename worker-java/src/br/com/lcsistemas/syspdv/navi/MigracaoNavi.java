package br.com.lcsistemas.syspdv.navi;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.navi.step.*;
import br.com.lcsistemas.syspdv.step.AjusteGeralStep;
import br.com.lcsistemas.syspdv.step.AjustePosMigracaoStep;
import br.com.lcsistemas.syspdv.step.GrupoTributacaoStep;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Estratégia de migração NAVI Vendas / PDV+ — origem <b>SQLite</b>, destino lc_sistemas.
 *
 * <p>O NAVI guarda o sistema inteiro num único arquivo SQLite ({@code navi_db.db}): não há
 * servidor, restore nem container — o worker abre o arquivo direto, em somente leitura
 * (ver {@code br.com.lcsistemas.syspdv.sqlite.ConexaoSqlite}).
 *
 * <p>Tabelas de origem: {@code produto} ⋈ {@code prod_cod_barras}, {@code prod_unidade},
 * {@code prod_grupo} → categoria, {@code prod_subgrupo} → subcategoria, NCM e CEST tirados do
 * próprio produto, {@code cliente}, {@code fornecedor} e {@code conta_pagar_receber} →
 * receber (só o que está em aberto).
 *
 * <p><b>Sem contas a pagar.</b> A tabela {@code conta_pagar_receber} serve aos dois lados
 * ({@code positiva_negativa}), mas o NAVI é frente de caixa: na base de referência as 205
 * linhas são todas de receber, e o script do setor também só cobre receber.
 *
 * <p>Tudo que o script faz NA ORIGEM (ALTER TABLE + UPDATE com JOIN para criar id_unidade,
 * id_categoria, id_cst, referencia…) vira mapa em memória: a origem do worker é somente leitura.
 *
 * <p>Isolado em {@code br.com.lcsistemas.syspdv.navi}.
 */
public class MigracaoNavi implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoNavi.class.getName());
    private static final String NOME = "MigracaoNavi";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final CancelCheck cancelCheck;

    public MigracaoNavi(MigracaoContext ctx,
                       MigracaoEngine.ProgressListener listener,
                       CancelCheck cancelCheck) {
        this.ctx = ctx; this.listener = listener; this.cancelCheck = cancelCheck;
    }

    @Override public String getNome() { return NOME; }

    @Override
    public void executar(Connection conn) throws Exception {
        List<MigracaoStep> steps = buildSteps();
        int total = steps.size();
        log("[NAVI] Iniciando " + total + " steps (ECO CENTAURO Firebird → lc_sistemas)...");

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
        log("[NAVI] Todos os steps concluídos. Controle retorna ao MigracaoEngine.");
    }

    private List<MigracaoStep> buildSteps() {
        Set<String> sel  = ctx.getConfig().getTabelasSelecionadas();
        boolean     tudo = !ctx.getConfig().temSelecao();
        List<MigracaoStep> steps = new ArrayList<MigracaoStep>();

        boolean comProduto    = tudo || sel.contains("PRODUTO");
        boolean comFornecedor = tudo || sel.contains("FORNECEDORES");
        boolean comCliente    = tudo || sel.contains("CLIENTE");
        boolean comReceber    = tudo || sel.contains("RECEBER");

        // Dependência: CLIENTE p/ RECEBER (o título casa pelo id_cliente da origem)
        if (comReceber) comCliente = true;

        if (comProduto || sel.contains("CATEGORIA"))    steps.add(new NaviCategoriaStep());
        if (comProduto || sel.contains("SUBCATEGORIA")) steps.add(new NaviSubcategoriaStep());
        if (comProduto || sel.contains("UNIDADE"))      steps.add(new NaviUnidadeStep());
        if (comProduto || sel.contains("NCM"))          steps.add(new NaviNcmStep());
        if (comProduto || sel.contains("CEST"))         steps.add(new NaviCestStep());
        if (comProduto)                                 steps.add(new NaviProdutoStep());
        if (comFornecedor)                              steps.add(new NaviFornecedorStep());
        if (comCliente)                                 steps.add(new NaviClienteStep());
        if (comReceber)                                 steps.add(new NaviReceberStep());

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

package br.com.lcsistemas.syspdv.megasys;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.megasys.step.*;
import br.com.lcsistemas.syspdv.step.AjusteGeralStep;
import br.com.lcsistemas.syspdv.step.AjustePosMigracaoStep;
import br.com.lcsistemas.syspdv.step.GrupoTributacaoStep;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Estratégia de migração <b>MEGASYS (Santana Software)</b> — origem Firebird 3.0 (ODS 12),
 * destino {@code lc_sistemas}.
 *
 * <p>Tabelas usadas: {@code PRODUTOS} (com estoque, preço e tributação dentro), {@code GRUPO}
 * (categoria), {@code MARCA} (fabricante), {@code UNIDADES}, {@code FORNECEDOR},
 * {@code CLIENTES} e o financeiro em {@code CONTAS_RECEBER} + {@code CONTAS_RECEBER_DADOS}.
 *
 * <p><b>Não há script do setor para este sistema</b> — o mapeamento inteiro saiu do banco medido
 * em 24/11/2026 (base DROGA MELO, Capoeiras/PE: 226 tabelas, 57 com conteúdo) conferido contra o
 * relatório "Contas a Receber Detalhada" que o cliente mandou junto.
 *
 * <p><b>Quatro steps que existiriam e não existem</b>, porque a origem não tem o dado:
 * <ul>
 *   <li><b>contas a pagar</b> — {@code CONTAS_PAGAR} e {@code CONTAS_PAGAR_DADOS} têm as colunas
 *       certas e <b>zero linha</b>. O grupo está bloqueado na tela do portal; migrar sem nunca
 *       ter visto um título de verdade é entregar dinheiro no escuro.</li>
 *   <li><b>NCM</b> e <b>CEST</b> — zerados/vazios nos 10.825 produtos (ver
 *       {@link MegasysProdutoStep}).</li>
 *   <li><b>subcategoria</b> — a {@code SECAO} veio vazia e {@code PRO_SECAO} é NULL em todos.</li>
 * </ul>
 *
 * <p>Isolado em {@code br.com.lcsistemas.syspdv.megasys}.
 */
public class MigracaoMegasys implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoMegasys.class.getName());
    private static final String NOME = "MigracaoMegasys";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final CancelCheck cancelCheck;

    public MigracaoMegasys(MigracaoContext ctx,
                           MigracaoEngine.ProgressListener listener,
                           CancelCheck cancelCheck) {
        this.ctx = ctx; this.listener = listener; this.cancelCheck = cancelCheck;
    }

    @Override public String getNome() { return NOME; }

    @Override
    public void executar(Connection conn) throws Exception {
        List<MigracaoStep> steps = buildSteps();
        int total = steps.size();
        log("[MEGASYS] Iniciando " + total + " steps (Firebird -> lc_sistemas)...");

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
        log("[MEGASYS] Todos os steps concluídos. Controle retorna ao MigracaoEngine.");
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

        if (comFornecedor)                             steps.add(new MegasysFornecedorStep());
        if (comProduto || sel.contains("CATEGORIA"))   steps.add(new MegasysCategoriaStep());
        if (comProduto || sel.contains("FABRICANTE"))  steps.add(new MegasysFabricanteStep());
        if (comProduto || sel.contains("UNIDADE"))     steps.add(new MegasysUnidadeStep());
        if (comProduto)                                steps.add(new MegasysProdutoStep());
        if (comCliente)                                steps.add(new MegasysClienteStep());
        if (comReceber)                                steps.add(new MegasysReceberStep());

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

package br.com.lcsistemas.syspdv.pallas;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.pallas.step.*;
import br.com.lcsistemas.syspdv.step.AjusteGeralStep;
import br.com.lcsistemas.syspdv.step.AjustePosMigracaoStep;
import br.com.lcsistemas.syspdv.step.GrupoTributacaoStep;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Estratégia de migração <b>PALLAS</b> — origem dump MySQL ({@code .sql}), destino lc_sistemas.
 *
 * <p>O PALLAS é um PDV de restaurante/loja (comanda, KDS, mesa, delivery, SAT-CFe, NFC-e).
 * O dump traz {@code CREATE DATABASE `sispallas`} + {@code USE `sispallas`}, então o schema
 * restaurado no container chama-se sempre {@code sispallas}, seja qual for o cliente.
 * Origem de referência: KEROBIS DOCES E CIA (Quissamã/RJ), MariaDB 10.2.26, 74 tabelas,
 * 506,7 MB — importada sem um único erro no {@code mysql:5.7} do
 * {@code GerenciadorMysqlDump} em 03/12/2026.
 *
 * <p>Tabelas usadas: {@code produto} ⋈ {@code estoque}, {@code grupo} (categoria),
 * {@code unidade_embalagem}, {@code ncm}, {@code cliente} (que é cliente, fornecedor,
 * funcionário e a própria loja ao mesmo tempo), {@code conta} ⋈ {@code conta_itens} (a
 * pagar) e {@code movimento} (o a receber, que é saldo de conta corrente — ver
 * {@link PallasReceberStep}).
 *
 * <p>Nada de venda, comanda, NFC-e ou SAT é migrado: o LC recomeça o movimento.
 *
 * <p>Isolado em {@code br.com.lcsistemas.syspdv.pallas}.
 */
public class MigracaoPallas implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoPallas.class.getName());
    private static final String NOME = "MigracaoPallas";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final CancelCheck cancelCheck;

    public MigracaoPallas(MigracaoContext ctx,
                          MigracaoEngine.ProgressListener listener,
                          CancelCheck cancelCheck) {
        this.ctx = ctx; this.listener = listener; this.cancelCheck = cancelCheck;
    }

    @Override public String getNome() { return NOME; }

    @Override
    public void executar(Connection conn) throws Exception {
        List<MigracaoStep> steps = buildSteps();
        int total = steps.size();
        log("[PALLAS] Iniciando " + total + " steps (PALLAS dump MySQL → lc_sistemas)...");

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
        log("[PALLAS] Todos os steps concluídos. Controle retorna ao MigracaoEngine.");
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

        // o produto aponta para o fornecedor; o receber para o cliente; o pagar para o
        // fornecedor — as dependências entram junto, senão a FK fica nula em silêncio
        if (comProduto) comFornecedor = true;
        if (comPagar)   comFornecedor = true;
        if (comReceber) comCliente    = true;

        if (comFornecedor)                            steps.add(new PallasFornecedorStep());
        if (comProduto || sel.contains("CATEGORIA"))  steps.add(new PallasCategoriaStep());
        if (comProduto || sel.contains("UNIDADE"))    steps.add(new PallasUnidadeStep());
        if (comProduto || sel.contains("NCM"))        steps.add(new PallasNcmStep());
        if (comProduto || sel.contains("CEST"))       steps.add(new PallasCestStep());
        if (comProduto)                               steps.add(new PallasCstCfopStep());
        if (comProduto)                               steps.add(new PallasProdutoStep());
        if (comCliente)                               steps.add(new PallasClienteStep());
        if (comReceber)                               steps.add(new PallasReceberStep());
        if (comPagar)                                 steps.add(new PallasPagarStep());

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

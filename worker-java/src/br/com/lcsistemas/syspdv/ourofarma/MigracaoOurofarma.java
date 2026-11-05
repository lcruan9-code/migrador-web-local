package br.com.lcsistemas.syspdv.ourofarma;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.ourofarma.step.*;
import br.com.lcsistemas.syspdv.step.AjusteGeralStep;
import br.com.lcsistemas.syspdv.step.AjustePosMigracaoStep;
import br.com.lcsistemas.syspdv.step.GrupoTributacaoStep;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Estratégia de migração <b>VSM</b> (farmácia; cliente de referência OURO FARMA) — origem
 * dump MySQL ({@code .sql}), destino lc_sistemas.
 *
 * <p><b>O banco se chama {@code myouro}</b>, não {@code ouro_farma}. O dump traz
 * {@code CREATE DATABASE `myouro`} seguido de {@code USE `myouro`}, e o {@code USE} do dump
 * sobrepõe qualquer banco padrão passado ao cliente {@code mysql}. O script do setor fala em
 * {@code ouro_farma} porque é assim que ele batiza o banco ao restaurar à mão.
 *
 * <p>Base grande: 1.056 tabelas, 2,4 GB de dump, 54.415 produtos. O restore completo levou
 * <b>209 s</b> na medição de 05/11/2026 — folgado dentro do {@code TIMEOUT_RESTORE} de 1.200 s
 * do {@code GerenciadorMysqlDump}.
 *
 * <p>Tabelas usadas: {@code produtos} (299 colunas) com estoque em {@code stock}, códigos de
 * barras em {@code codigos} e preço promocional em {@code promocoes}/{@code promocoes_detalhes};
 * os lookups em {@code classes}, {@code laboratorios} e {@code seccoes}; cliente em
 * {@code clientes} + {@code endcli} + {@code telcli}; fornecedor em {@code fornecedores}; e as
 * contas em {@code pendentes} (receber) e {@code pagar}.
 *
 * <p>Tudo que o script do setor faz NA ORIGEM ({@code ALTER TABLE} + {@code UPDATE} com
 * {@code JOIN} para criar id_categoria, id_ncm, id_fornecedor…) vira mapa em memória; o banco
 * do cliente não é alterado.
 *
 * <p>Isolado em {@code br.com.lcsistemas.syspdv.ourofarma}.
 */
public class MigracaoOurofarma implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoOurofarma.class.getName());
    private static final String NOME = "MigracaoOurofarma";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final CancelCheck cancelCheck;

    public MigracaoOurofarma(MigracaoContext ctx,
                             MigracaoEngine.ProgressListener listener,
                             CancelCheck cancelCheck) {
        this.ctx = ctx; this.listener = listener; this.cancelCheck = cancelCheck;
    }

    @Override public String getNome() { return NOME; }

    @Override
    public void executar(Connection conn) throws Exception {
        List<MigracaoStep> steps = buildSteps();
        int total = steps.size();
        log("[VSM] Iniciando " + total + " steps (VSM dump MySQL → lc_sistemas)...");

        for (int i = 0; i < total; i++) {
            if (isCancelado()) {
                throw new MigracaoException(NOME, "Cancelado no step " + (i + 1) + "/" + total);
            }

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
                    java.util.List<String> amostras =
                        (java.util.List<String>) ctx.get("amostraErros_" + nome);
                    if (amostras != null && !amostras.isEmpty()) {
                        log("[Step " + (i + 1) + "/" + total + "] " + nome
                            + " — Amostra dos primeiros " + amostras.size() + " erro(s):");
                        for (String em : amostras) log("    • " + em);
                    }
                }
                stepConcluido(nome, insR, ignR, errR, true);

            } catch (MigracaoException e) {
                log("[Step " + (i + 1) + "/" + total + "] " + nome + " — FALHOU: "
                    + e.getMessage());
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
        log("[VSM] Todos os steps concluídos. Controle retorna ao MigracaoEngine.");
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
        // O produto liga por id_fornecedor, o receber por cliente e o pagar por fornecedor
        // (pelo IDFAVORECIDO, que só o FornecedorStep conhece): as dependências entram junto.
        if (comProduto) comFornecedor = true;
        if (comPagar)   comFornecedor = true;
        if (comReceber) comCliente = true;

        if (comProduto || sel.contains("CATEGORIA"))    steps.add(new OurofarmaCategoriaStep());
        if (comProduto || sel.contains("SUBCATEGORIA")) steps.add(new OurofarmaSubcategoriaStep());
        if (comProduto || sel.contains("FABRICANTE"))   steps.add(new OurofarmaFabricanteStep());
        if (comProduto || sel.contains("UNIDADE"))      steps.add(new OurofarmaUnidadeStep());
        if (comProduto || sel.contains("NCM"))          steps.add(new OurofarmaNcmStep());
        if (comProduto || sel.contains("CEST"))         steps.add(new OurofarmaCestStep());
        if (comFornecedor)                              steps.add(new OurofarmaFornecedorStep());
        if (comProduto)                                 steps.add(new OurofarmaProdutoStep());
        if (comCliente)                                 steps.add(new OurofarmaClienteStep());
        if (comReceber)                                 steps.add(new OurofarmaReceberStep());
        if (comPagar)                                   steps.add(new OurofarmaPagarStep());

        steps.add(new AjustePosMigracaoStep());
        steps.add(new AjusteGeralStep());
        if (comProduto || sel.contains("GRUPO_TRIBUTACAO")) steps.add(new GrupoTributacaoStep());

        return steps;
    }

    private boolean isCancelado() { return cancelCheck != null && cancelCheck.isCancelado(); }
    private void log(String msg) { LOG.info(msg); if (listener != null) listener.onLog(msg); }
    private void stepInicio(String n, int a, int t) {
        if (listener != null) listener.onStepInicio(n, a, t);
    }
    private void stepConcluido(String n, int ins, int ign, int err, boolean ok) {
        if (listener != null) listener.onStepConcluido(n, ins, ign, err, ok);
    }
}

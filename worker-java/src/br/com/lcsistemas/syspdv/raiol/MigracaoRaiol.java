package br.com.lcsistemas.syspdv.raiol;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.raiol.step.RsCategoriaStep;
import br.com.lcsistemas.syspdv.raiol.step.RsCestStep;
import br.com.lcsistemas.syspdv.raiol.step.RsFabricanteStep;
import br.com.lcsistemas.syspdv.raiol.step.RsClienteStep;
import br.com.lcsistemas.syspdv.raiol.step.RsFornecedorStep;
import br.com.lcsistemas.syspdv.raiol.step.RsNcmStep;
import br.com.lcsistemas.syspdv.raiol.step.RsProdutoStep;
import br.com.lcsistemas.syspdv.raiol.step.RsPagarStep;
import br.com.lcsistemas.syspdv.raiol.step.RsReceberStep;
import br.com.lcsistemas.syspdv.raiol.step.RsUnidadeStep;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.step.AjusteGeralStep;
import br.com.lcsistemas.syspdv.step.AjustePosMigracaoStep;
import br.com.lcsistemas.syspdv.step.GrupoTributacaoStep;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Estrategia de migracao <b>RAIOL SISTEMAS</b> &mdash; origem Firebird ({@code .fdb}), destino
 * lc_sistemas.
 *
 * <p>Base de referencia (out/2026): Firebird <b>ODS 12</b> (engine 3.0), pagina de 16 KB,
 * 1,2 GB. Uma fruteira: 1.442 produtos, 20 cadastros de pessoa, 83 titulos a pagar.
 *
 * <p><b>Mesma familia do EXATA</b> &mdash; as tabelas sao as mesmas ({@code PRODUTO},
 * {@code PESSOA} com {@code CLI}/{@code FORN}, {@code CRECEBER}/{@code CPAGAR} com
 * {@code VL_RESTANTE}). O que muda sao as regras do script do setor, e elas mudam bastante:
 *
 * <ul>
 *   <li>o <b>codigo</b> do produto sai do {@code PREFIXO_BALANCA}, nao do {@code CODIGO}
 *       (ver {@link br.com.lcsistemas.syspdv.raiol.step.RsProdutoStep#codigoDoProduto});</li>
 *   <li>categoria e fabricante tem tabela propria ({@code GRUPO}, {@code MARCA}), cada uma
 *       com a sua lista de nomes genericos que ficam de fora;</li>
 *   <li>a tributacao tem <b>dois caminhos</b>: {@code CSOSN} no SIMPLES e
 *       {@code SUBSTRING(CSTICMS, 2)} no NORMAL &mdash; o primeiro digito do
 *       {@code CSTICMS} e a origem da mercadoria, nao o CST.</li>
 * </ul>
 *
 * <p><b>O contas a receber nao tem o que migrar:</b> a {@code CRECEBER} desta base esta
 * vazia (0 linhas). O step existe e roda; numa base com fiado ele traz.
 *
 * <p>Tudo que o script do setor faz NA ORIGEM (ALTER TABLE + UPDATE com JOIN) vira mapa em
 * memoria; o banco do cliente nao e alterado.
 *
 * <p>Isolado em {@code br.com.lcsistemas.syspdv.raiol}.
 */
public class MigracaoRaiol implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoRaiol.class.getName());
    private static final String NOME = "MigracaoRaiol";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final CancelCheck cancelCheck;

    public MigracaoRaiol(MigracaoContext ctx,
                             MigracaoEngine.ProgressListener listener,
                             CancelCheck cancelCheck) {
        this.ctx = ctx; this.listener = listener; this.cancelCheck = cancelCheck;
    }

    @Override public String getNome() { return NOME; }

    @Override
    public void executar(Connection conn) throws Exception {
        List<MigracaoStep> steps = buildSteps();
        int total = steps.size();
        log("[ATUAL] Iniciando " + total + " steps (ATUAL SISTEMAS / INTEGRA wshop → lc_sistemas)...");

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
        log("[TEK] Todos os steps concluídos. Controle retorna ao MigracaoEngine.");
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
        // O produto liga por id_fornecedor, o receber por cliente e o pagar por fornecedor.
        if (comProduto) comFornecedor = true;
        if (comReceber) comCliente = true;
        if (comPagar)   comFornecedor = true;

        if (comProduto || sel.contains("UNIDADE"))    steps.add(new RsUnidadeStep());
        if (comProduto || sel.contains("CATEGORIA"))  steps.add(new RsCategoriaStep());
        if (comProduto || sel.contains("FABRICANTE")) steps.add(new RsFabricanteStep());
        if (comProduto || sel.contains("NCM"))        steps.add(new RsNcmStep());
        if (comProduto || sel.contains("CEST"))       steps.add(new RsCestStep());
        if (comFornecedor)                            steps.add(new RsFornecedorStep());
        if (comProduto)                               steps.add(new RsProdutoStep());
        if (comCliente)                               steps.add(new RsClienteStep());
        if (comReceber)                               steps.add(new RsReceberStep());
        if (comPagar)                                 steps.add(new RsPagarStep());

        steps.add(new AjustePosMigracaoStep());
        steps.add(new AjusteGeralStep());
        if (comProduto || sel.contains("GRUPO_TRIBUTACAO")) steps.add(new GrupoTributacaoStep());

        return steps;
    }

    private boolean isCancelado() { return cancelCheck != null && cancelCheck.isCancelado(); }
    private void log(String msg) { LOG.info(msg); if (listener != null) listener.onLog(msg); }
    private void stepInicio(String n, int a, int t) { if (listener != null) listener.onStepInicio(n, a, t); }
    private void stepConcluido(String n, int ins, int ign, int err, boolean ok) {
        if (listener != null) listener.onStepConcluido(n, ins, ign, err, ok);
    }
}

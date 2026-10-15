package br.com.lcsistemas.syspdv.sic;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.sic.step.*;
import br.com.lcsistemas.syspdv.step.AjusteGeralStep;
import br.com.lcsistemas.syspdv.step.AjustePosMigracaoStep;
import br.com.lcsistemas.syspdv.step.GrupoTributacaoStep;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Estratégia de migração <b>SIC</b> (WinSIC) — origem <b>Paradox</b>, destino lc_sistemas.
 *
 * <p>Primeiro sistema do worker em Paradox (Borland/BDE): não há servidor nem driver JDBC de
 * licença permissiva, a pasta com os {@code .DB} é o banco e quem lê é o
 * {@code br.com.lcsistemas.syspdv.paradox} — incluindo o memo, que mora num {@code .MB} ao
 * lado de cada tabela. É a mesma forma do SIAC em DBF.
 *
 * <p>Com 30 migrações registradas, o SIC é o sistema Paradox mais pedido; o leitor criado aqui
 * atende também Milenium, BYTE, SC Supreme, Superpharma, Tagsoft e EASY Store, que usam o
 * mesmo formato.
 *
 * <p>Tabelas que interessam: {@code TabEst1} (produto, com unidade, fabricante e NCM soltos
 * como texto dentro dele), {@code TabEst8} (categoria/setor), {@code TabCli} (cliente),
 * {@code TabFor} (fornecedor), {@code TabCr1} (contas a receber) e {@code TabCp1} (contas a
 * pagar). Endereço por <b>nome</b> da cidade mais a UF — o SIC não guarda IBGE.
 *
 * <p><b>O que a base de referência (out/2026, relojoaria) tem:</b> 602 produtos, 16 setores,
 * 5.649 clientes (5.615 com histórico escrito à mão), 62 fornecedores e 1.597 títulos a
 * receber em aberto. O contas a pagar tem 2 linhas, ambas sem fornecedor. Os produtos vêm sem
 * código de barras, sem NCM e sem CST — a tributação sai do regime escolhido no portal.
 *
 * <p><b>O esquema do SIC muda com a versão instalada no cliente.</b> Esta base não tem as
 * colunas {@code CEAN}, {@code CEANTRIB} nem {@code CEST} que o script manual usa; como o
 * leitor devolve cada linha como mapa, a coluna ausente simplesmente não vem e o step grava
 * vazio, sem precisar conferir esquema.
 *
 * <p>Isolado em {@code br.com.lcsistemas.syspdv.sic}.
 */public class MigracaoSic implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoSic.class.getName());
    private static final String NOME = "MigracaoSic";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final CancelCheck cancelCheck;

    public MigracaoSic(MigracaoContext ctx,
                        MigracaoEngine.ProgressListener listener,
                        CancelCheck cancelCheck) {
        this.ctx = ctx; this.listener = listener; this.cancelCheck = cancelCheck;
    }

    @Override public String getNome() { return NOME; }

    @Override
    public void executar(Connection conn) throws Exception {
        List<MigracaoStep> steps = buildSteps();
        int total = steps.size();
        log("[SIC] Iniciando " + total + " steps (SIC Paradox .DB → lc_sistemas)...");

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
                int insR = s != null ? s.inseridos : 0;
                int ignR = s != null ? s.ignorados : 0;
                int errR = s != null ? s.erros     : 0;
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
        log("[SIC] Todos os steps concluídos. Controle retorna ao MigracaoEngine.");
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

        // O título só existe com o dono.
        if (comReceber) comCliente = true;
        if (comPagar)   comFornecedor = true;

        if (comProduto || sel.contains("UNIDADE"))   steps.add(new SicUnidadeStep());
        if (comProduto || sel.contains("NCM"))       steps.add(new SicNcmStep());
        if (comProduto || sel.contains("CEST"))      steps.add(new SicCestStep());
        if (comProduto || sel.contains("FABRICANTE")) steps.add(new SicFabricanteStep());
        if (comProduto || sel.contains("CATEGORIA")) steps.add(new SicCategoriaStep());
        if (comFornecedor)                           steps.add(new SicFornecedorStep());
        if (comProduto)                              steps.add(new SicProdutoStep());
        if (comCliente)                              steps.add(new SicClienteStep());
        if (comReceber)                              steps.add(new SicReceberStep());
        if (comPagar)                                steps.add(new SicPagarStep());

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

package br.com.lcsistemas.syspdv.teksistemas;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.teksistemas.step.TekCategoriaStep;
import br.com.lcsistemas.syspdv.teksistemas.step.TekCestStep;
import br.com.lcsistemas.syspdv.teksistemas.step.TekClienteStep;
import br.com.lcsistemas.syspdv.teksistemas.step.TekFabricanteStep;
import br.com.lcsistemas.syspdv.teksistemas.step.TekFornecedorStep;
import br.com.lcsistemas.syspdv.teksistemas.step.TekNcmStep;
import br.com.lcsistemas.syspdv.teksistemas.step.TekProdutoStep;
import br.com.lcsistemas.syspdv.teksistemas.step.TekPagarStep;
import br.com.lcsistemas.syspdv.teksistemas.step.TekReceberStep;
import br.com.lcsistemas.syspdv.teksistemas.step.TekSubcategoriaStep;
import br.com.lcsistemas.syspdv.teksistemas.step.TekUnidadeStep;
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
 * Estratégia de migração <b>TEK Sistemas</b> &mdash; origem Firebird ({@code .fdb}), destino
 * lc_sistemas.
 *
 * <p>Base de referência (out/2026): Firebird <b>ODS 11.0</b>, página de 1 KB, dialeto 3,
 * {@code CHARACTER SET NONE}, 423 MB, 123 tabelas. É uma <b>farmácia</b> &mdash; há SNGPC,
 * receituário, classe terapêutica, PBM e Farmácia Popular no esquema.
 *
 * <p><b>O banco tranca o SYSDBA.</b> O fabricante criou um {@code ROLE} chamado SYSDBA, que
 * colide com o login de mesmo nome e devolve 28000. Quem resolve é o
 * {@code FirebirdDonoBanco}, no caminho de conexão do engine: ele descobre o dono do banco
 * ({@code D84$Y5} nesta base, nome ofuscado de propósito) e entra como ele. Diferente do GFIL,
 * aqui <b>não há nenhum gatilho</b> anti-violação &mdash; a tabela {@code RDB$TRIGGERS} do
 * usuário está vazia.
 *
 * <p>Estrutura:
 * <ul>
 *   <li>{@code PRODUTO} (13.872) &mdash; cadastro, preço, tributação e <b>estoque</b> na mesma
 *       linha; a tabela {@code ESTOQUE} existe e está vazia, assim como a
 *       {@code PRODUTOMULTILOJAS}</li>
 *   <li>{@code CLASSE} (1, "GERAL") &rarr; categoria e {@code FABRICANTE} (672) &rarr;
 *       fabricante; unidade, NCM e CEST moram dentro do produto</li>
 *   <li>{@code FORNECEDOR} (103) e {@code CLIENTE} (707, um deles o balcão) &mdash; cidade pelo
 *       <b>código IBGE</b>, sem casamento por nome</li>
 *   <li>{@code CONTASRECEBER} (100.095, 3.201 em aberto) e {@code CONTASPAGAR} (1 linha)</li>
 * </ul>
 *
 * <p><b>O cadastro de classificação e o fiscal estão vazios.</b> {@code SUBCLASSE},
 * {@code LINHA} e {@code CLASSETERAPEUTICA} não têm uso; só 109 dos 13.872 produtos têm NCM
 * (6.468 gravam {@code '00000000'}) e o CEST tem três valores distintos. Os steps trazem o que
 * há &mdash; numa base classificada de verdade vem tudo, sem mudar uma linha daqui.
 *
 * <p>Isolado em {@code br.com.lcsistemas.syspdv.teksistemas}.
 */
public class MigracaoTekSistemas implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoTekSistemas.class.getName());
    private static final String NOME = "MigracaoTekSistemas";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final CancelCheck cancelCheck;

    public MigracaoTekSistemas(MigracaoContext ctx,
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

        if (comProduto || sel.contains("UNIDADE"))    steps.add(new TekUnidadeStep());
        if (comProduto || sel.contains("CATEGORIA"))  steps.add(new TekCategoriaStep());
        if (comProduto || sel.contains("CATEGORIA"))  steps.add(new TekSubcategoriaStep());
        if (comProduto || sel.contains("FABRICANTE")) steps.add(new TekFabricanteStep());
        if (comProduto || sel.contains("NCM"))        steps.add(new TekNcmStep());
        if (comProduto || sel.contains("CEST"))       steps.add(new TekCestStep());
        if (comFornecedor)                            steps.add(new TekFornecedorStep());
        if (comProduto)                               steps.add(new TekProdutoStep());
        if (comCliente)                               steps.add(new TekClienteStep());
        if (comReceber)                               steps.add(new TekReceberStep());
        if (comPagar)                                 steps.add(new TekPagarStep());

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

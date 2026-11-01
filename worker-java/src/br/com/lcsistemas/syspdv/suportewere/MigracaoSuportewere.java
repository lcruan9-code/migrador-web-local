package br.com.lcsistemas.syspdv.suportewere;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.step.AjusteGeralStep;
import br.com.lcsistemas.syspdv.step.AjustePosMigracaoStep;
import br.com.lcsistemas.syspdv.step.GrupoTributacaoStep;
import br.com.lcsistemas.syspdv.suportewere.step.*;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Estratégia de migração SUPORTEWERE — origem <b>SQL Server</b>, destino lc_sistemas.
 *
 * <p>O que torna este ERP diferente de todos os outros do worker: ele é <b>partido em 52
 * bancos</b> no mesmo servidor, e a migração precisa de três ao mesmo tempo —
 * {@code sg01cadastro} (produto, cliente, fornecedor, tributação), {@code sg01estoque}
 * (<b>preço</b> e saldo) e {@code sg01financeiro} (títulos). Os companheiros são
 * declarados no {@code RegistroSistemas} e restaurados pelo motor; os steps cruzam os três
 * por {@code [banco].dbo.tabela}.
 *
 * <p>Pontos medidos na base do cliente (backup de 24/10/2026, 33.581 produtos):
 * <ul>
 *   <li>a tributação vem do <b>grupo</b> ({@code cadgrptrb02}), não do produto;</li>
 *   <li>o preço <b>não está</b> no cadastro — as colunas de preço do {@code cadpro00}
 *       estão todas zeradas;</li>
 *   <li>cada código de barras alternativo vira um produto, com estoque zero;</li>
 *   <li>o balcão (cliente 99999) e seus 25.783 títulos ficam de fora.</li>
 * </ul>
 *
 * <p>Isolado em {@code br.com.lcsistemas.syspdv.suportewere}: só o núcleo e os três steps
 * de fechamento são compartilhados.
 */
public class MigracaoSuportewere implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoSuportewere.class.getName());
    private static final String NOME = "MigracaoSuportewere";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final CancelCheck cancelCheck;

    public MigracaoSuportewere(MigracaoContext ctx,
                               MigracaoEngine.ProgressListener listener,
                               CancelCheck cancelCheck) {
        this.ctx = ctx; this.listener = listener; this.cancelCheck = cancelCheck;
    }

    @Override public String getNome() { return NOME; }

    @Override
    public void executar(Connection conn) throws Exception {
        List<MigracaoStep> steps = buildSteps();
        int total = steps.size();
        log("[SUPORTEWERE] Iniciando " + total + " steps (SQL Server, 3 bancos → lc_sistemas)...");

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
                    List<String> amostras = (List<String>) ctx.get("amostraErros_" + nome);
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
        log("[SUPORTEWERE] Todos os steps concluídos. Controle retorna ao MigracaoEngine.");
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

        // Dependências: o produto aponta para fornecedor; o título aponta para a pessoa.
        if (comProduto) comFornecedor = true;
        if (comPagar)   comFornecedor = true;
        if (comReceber) comCliente    = true;

        if (comFornecedor)                               steps.add(new SwFornecedorStep());
        if (comProduto || sel.contains("UNIDADE"))       steps.add(new SwUnidadeStep());
        if (comProduto || sel.contains("CATEGORIA"))     steps.add(new SwCategoriaStep());
        if (comProduto || sel.contains("SUBCATEGORIA"))  steps.add(new SwSubcategoriaStep());
        if (comProduto || sel.contains("FABRICANTE"))    steps.add(new SwFabricanteStep());
        if (comProduto || sel.contains("NCM"))           steps.add(new SwNcmStep());
        if (comProduto || sel.contains("CEST"))          steps.add(new SwCestStep());
        if (comProduto || sel.contains("CST"))           steps.add(new SwCstCfopStep());
        if (comProduto)                                  steps.add(new SwProdutoStep());
        if (comCliente)                                  steps.add(new SwClienteStep());
        if (comReceber)                                  steps.add(new SwReceberStep());
        if (comPagar)                                    steps.add(new SwPagarStep());

        steps.add(new AjustePosMigracaoStep());
        steps.add(new AjusteGeralStep());
        if (comProduto || sel.contains("GRUPO_TRIBUTACAO")) steps.add(new GrupoTributacaoStep());

        return steps;
    }

    private boolean isCancelado() { return cancelCheck != null && cancelCheck.isCancelado(); }
    private void log(String msg) { if (listener != null) listener.onLog(msg); else LOG.info(msg); }

    private void stepInicio(String nome, int atual, int total) {
        if (listener != null) listener.onStepInicio(nome, atual, total);
    }

    private void stepConcluido(String nome, int ins, int ign, int err, boolean ok) {
        if (listener != null) listener.onStepConcluido(nome, ins, ign, err, ok);
    }
}

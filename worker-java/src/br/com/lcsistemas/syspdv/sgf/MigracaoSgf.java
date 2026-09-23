package br.com.lcsistemas.syspdv.sgf;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.sgf.step.*;
import br.com.lcsistemas.syspdv.step.AjusteGeralStep;
import br.com.lcsistemas.syspdv.step.AjustePosMigracaoStep;
import br.com.lcsistemas.syspdv.step.GrupoTributacaoStep;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Estratégia de migração SGF — Sistema de Gerenciamento de Farmácia, origem <b>Firebird</b>
 * (.FDB, ODS 11.x), destino lc_sistemas.
 *
 * <p><b>De onde vieram as regras.</b> O SGF é da mesma família do SERVSIC, que o setor já migra
 * há tempo (script SQL Server): {@code TABEST1} é o produto, {@code TABEST8} o setor,
 * {@code TABCLI} o cliente. Mas o banco não é igual, e as diferenças foram medidas neste
 * arquivo antes de virar código:
 *
 * <ul>
 *   <li>{@code TABFOR} → aqui é <b>TABFORN</b>, e a ligação com o produto é pelo
 *       {@code CODIGO} (o {@code CONTROLE} não casa com nenhum produto).</li>
 *   <li>{@code TABCLI.CONTROLE} está <b>nulo nas 2.998 linhas</b>; quem casa com o contas a
 *       receber é o {@code CODIGO}.</li>
 *   <li>{@code tabcr1}/{@code tabcr2} (aberto/pago) → aqui é <b>TABRECEBER</b>, uma tabela só
 *       com a marca {@code BAIXA}.</li>
 *   <li>{@code tabcp1} → aqui é <b>PAGAR</b>, e nesta base está vazia.</li>
 *   <li>O fabricante não vem do campo texto do produto (um único valor em 21.492 linhas) e sim
 *       de <b>TABLAB</b>, ligado por {@code LKLAB}.</li>
 *   <li>Não existem {@code tabest11} (princípio ativo), {@code tabcli02} (limite — que aqui
 *       está na própria TABCLI) nem unidade de atacado.</li>
 * </ul>
 *
 * <p>Tudo que o script faz NA ORIGEM (ALTER TABLE + UPDATE com JOIN para criar id_categoria,
 * id_fabricante, id_cidade…) vira mapa em memória: a origem do worker é somente-leitura.
 *
 * <p>Isolado em {@code br.com.lcsistemas.syspdv.sgf} — só StepBase e os steps compartilhados de
 * fechamento são reaproveitados.
 */
public class MigracaoSgf implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoSgf.class.getName());
    private static final String NOME = "MigracaoSgf";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final CancelCheck cancelCheck;

    public MigracaoSgf(MigracaoContext ctx,
                       MigracaoEngine.ProgressListener listener,
                       CancelCheck cancelCheck) {
        this.ctx = ctx; this.listener = listener; this.cancelCheck = cancelCheck;
    }

    @Override public String getNome() { return NOME; }

    @Override
    public void executar(Connection conn) throws Exception {
        List<MigracaoStep> steps = buildSteps();
        int total = steps.size();
        log("[SGF] Iniciando " + total + " steps (SGF Firebird → lc_sistemas)...");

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
        log("[SGF] Todos os steps concluídos. Controle retorna ao MigracaoEngine.");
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

        // Dependências: FORNECEDOR p/ PRODUTO e PAGAR; CLIENTE p/ RECEBER
        if (comProduto) comFornecedor = true;
        if (comPagar)   comFornecedor = true;
        if (comReceber) comCliente    = true;

        if (comProduto || sel.contains("CATEGORIA"))  steps.add(new SgfCategoriaStep());
        if (comProduto || sel.contains("FABRICANTE")) steps.add(new SgfFabricanteStep());
        if (comProduto || sel.contains("UNIDADE"))    steps.add(new SgfUnidadeStep());
        if (comProduto || sel.contains("NCM"))        steps.add(new SgfNcmStep());
        if (comProduto || sel.contains("CEST"))       steps.add(new SgfCestStep());
        if (comFornecedor)                            steps.add(new SgfFornecedorStep());
        if (comProduto)                               steps.add(new SgfProdutoStep());
        if (comCliente)                               steps.add(new SgfClienteStep());
        if (comReceber)                               steps.add(new SgfReceberStep());
        if (comPagar)                                 steps.add(new SgfPagarStep());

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

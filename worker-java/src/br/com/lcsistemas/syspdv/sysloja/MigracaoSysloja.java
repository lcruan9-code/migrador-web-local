package br.com.lcsistemas.syspdv.sysloja;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.step.AjusteGeralStep;
import br.com.lcsistemas.syspdv.step.AjustePosMigracaoStep;
import br.com.lcsistemas.syspdv.step.GrupoTributacaoStep;
import br.com.lcsistemas.syspdv.sysloja.step.*;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Estratégia de migração SYS LOJA / TK2000 — origem <b>dump MySQL</b> (.sql restaurado num
 * container efêmero), destino lc_sistemas.
 *
 * <p>Tabelas de origem: {@code produtos} (cadastro, preços, estoque e tributação numa linha
 * só), {@code codbarra} (as barras, uma por linha), {@code cdgrupos} → categoria,
 * {@code cadlabor} → fabricante, {@code forneced} → fornecedor, {@code clientes} → cliente,
 * {@code duplrece} → receber e {@code duplpaga} → pagar (só o que está em aberto,
 * {@code DatPag IS NULL}).
 *
 * <p>O nome do banco dentro do dump muda de cliente para cliente (a base de referência veio
 * como {@code sysloja_fiscal}, o script fala {@code sysloja}), por isso o schema é sondado em
 * execução — ver {@link SyslojaEsquema}.
 *
 * <p>Tudo que o script faz NA ORIGEM (ALTER TABLE para criar id_ncm/id_categoria/id_cidade,
 * UPDATE com INNER JOIN para preencher, DELETE de barras repetidas) vira mapa em memória: a
 * origem do worker é somente-leitura, e o destino nunca ganha coluna temporária.
 *
 * <p>Isolado em {@code br.com.lcsistemas.syspdv.sysloja} — só StepBase e os steps
 * compartilhados de fechamento são reaproveitados.
 */
public class MigracaoSysloja implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoSysloja.class.getName());
    private static final String NOME = "MigracaoSysloja";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final CancelCheck cancelCheck;

    public MigracaoSysloja(MigracaoContext ctx,
                           MigracaoEngine.ProgressListener listener,
                           CancelCheck cancelCheck) {
        this.ctx = ctx; this.listener = listener; this.cancelCheck = cancelCheck;
    }

    @Override public String getNome() { return NOME; }

    @Override
    public void executar(Connection conn) throws Exception {
        List<MigracaoStep> steps = buildSteps();
        int total = steps.size();
        log("[SYSLOJA] Iniciando " + total + " steps (SYS LOJA / TK2000 → lc_sistemas)...");
        log("[SYSLOJA] Schema de origem: " + SyslojaEsquema.nome(ctx, ctx.getOrigemConn()));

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
        log("[SYSLOJA] Todos os steps concluídos. Controle retorna ao MigracaoEngine.");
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

        if (comProduto || sel.contains("NCM"))        steps.add(new SyslojaNcmStep());
        if (comProduto || sel.contains("UNIDADE"))    steps.add(new SyslojaUnidadeStep());
        if (comProduto || sel.contains("CATEGORIA"))  steps.add(new SyslojaCategoriaStep());
        if (comProduto || sel.contains("FABRICANTE")) steps.add(new SyslojaFabricanteStep());
        if (comProduto || sel.contains("CEST"))       steps.add(new SyslojaCestStep());
        if (comFornecedor)                            steps.add(new SyslojaFornecedorStep());
        if (comProduto)                               steps.add(new SyslojaProdutoStep());
        if (comCliente)                               steps.add(new SyslojaClienteStep());
        if (comReceber)                               steps.add(new SyslojaReceberStep());
        if (comPagar)                                 steps.add(new SyslojaPagarStep());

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

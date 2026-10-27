package br.com.lcsistemas.syspdv.gigatron;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.gigatron.step.*;
import br.com.lcsistemas.syspdv.step.AjusteGeralStep;
import br.com.lcsistemas.syspdv.step.AjustePosMigracaoStep;
import br.com.lcsistemas.syspdv.step.GrupoTributacaoStep;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Estratégia de migração GIGATRON (GIGAERP) — origem <b>Firebird</b> (.FDB, ODS 11 →
 * engine 2.5), destino {@code lc_sistemas}.
 *
 * <p>Banco grande e cheio de módulo ligado: 506 tabelas, 228 com dados. O que se migra é
 * cadastro e financeiro em aberto; os 170.532 lançamentos de kardex, as 25.892 vendas e os
 * 75.808 itens de venda ficam onde estão.
 *
 * <h3>O produto é a GRADE</h3>
 *
 * <p>A decisão que molda este pacote: preço, custo, saldo, unidade, código de barras e
 * referência têm {@code COD_GRADE} na chave primária, e o preço muda de verdade entre as
 * grades em 267 dos 689 produtos multigrade. Então cada par (produto, grade) vira um
 * produto do LC — 3.910 na base de referência, contra 3.200 linhas de {@code PRODUTOS}.
 * Ver {@link GigatronProdutoStep}.
 *
 * <p>De-para: {@code PRODUTOS} ⋈ {@code PRODUTOS_GRADE} → produto;
 * {@code GRUPOS_PRODUTO} → categoria; {@code PRODUTOS_GRADE_UND} → unidade;
 * {@code PRODUTOS.COD_CLASS} → ncm; {@code PRODUTOS.COD_CEST} → cest;
 * {@code PESSOAS} ⋈ {@code PESSOAS_ENDERECOS} → cliente e fornecedor, pelas flags de papel;
 * {@code FATURAS_RECEBER_PARCELAS} ⋈ {@code FATURAS_RECEBER} → receber.
 *
 * <p><b>Sem SubcategoriaStep e sem PagarStep, de propósito.</b> {@code GRUPOS_PRODUTO} não
 * tem segundo nível e não existe tabela de subgrupo; as sete tabelas {@code FATURAS_PAGAR*}
 * existem e estão todas vazias.
 *
 * <p>Isolado em {@code br.com.lcsistemas.syspdv.gigatron} — só o {@code StepBase} e os
 * steps compartilhados de fechamento são reaproveitados (contrato, seção 6).
 */
public class MigracaoGigatron implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoGigatron.class.getName());
    private static final String NOME = "MigracaoGigatron";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final CancelCheck cancelCheck;

    public MigracaoGigatron(MigracaoContext ctx,
                            MigracaoEngine.ProgressListener listener,
                            CancelCheck cancelCheck) {
        this.ctx = ctx; this.listener = listener; this.cancelCheck = cancelCheck;
    }

    @Override public String getNome() { return NOME; }

    @Override
    public void executar(Connection conn) throws Exception {
        List<MigracaoStep> steps = buildSteps();
        int total = steps.size();
        log("[GIGATRON] Iniciando " + total + " steps (GIGAERP Firebird -> lc_sistemas)...");

        for (int i = 0; i < total; i++) {
            if (isCancelado()) throw new MigracaoException(NOME, "Cancelado no step " + (i + 1) + "/" + total);

            MigracaoStep step = steps.get(i);
            String nome = step.getNome();
            stepInicio(nome, i + 1, total);
            log("[Step " + (i + 1) + "/" + total + "] " + nome + " - executando...");

            try {
                step.prepare(ctx);
                step.execute(ctx);
                ctx.getDestinoConn().commit();

                MigracaoContext.StepStats st = ctx.getStats().get(nome);
                int insR = st != null ? st.inseridos : 0;
                int ignR = st != null ? st.ignorados : 0;
                int errR = st != null ? st.erros     : 0;
                log("[Step " + (i + 1) + "/" + total + "] " + nome
                    + " - OK. inseridos=" + insR + " ignorados=" + ignR + " erros=" + errR);

                if (errR > 0) {
                    @SuppressWarnings("unchecked")
                    List<String> amostras = (List<String>) ctx.get("amostraErros_" + nome);
                    if (amostras != null && !amostras.isEmpty()) {
                        log("[Step " + (i + 1) + "/" + total + "] " + nome
                            + " - Amostra dos primeiros " + amostras.size() + " erro(s):");
                        for (String em : amostras) log("    - " + em);
                    }
                }
                stepConcluido(nome, insR, ignR, errR, true);

            } catch (MigracaoException e) {
                log("[Step " + (i + 1) + "/" + total + "] " + nome + " - FALHOU: " + e.getMessage());
                try { ctx.getDestinoConn().rollback(); } catch (Exception rb) { /* ignora */ }
                step.rollback(ctx);
                stepConcluido(nome, 0, 0, 0, false);
                step.cleanup(ctx);
                throw new MigracaoException(NOME,
                    "Migracao interrompida em '" + nome + "': " + e.getMessage(), e);
            } finally {
                step.cleanup(ctx);
            }
        }
        log("[GIGATRON] Todos os steps concluidos. Controle retorna ao MigracaoEngine.");
    }

    private List<MigracaoStep> buildSteps() {
        Set<String> sel  = ctx.getConfig().getTabelasSelecionadas();
        boolean     tudo = !ctx.getConfig().temSelecao();
        List<MigracaoStep> steps = new ArrayList<MigracaoStep>();

        boolean comProduto    = tudo || sel.contains("PRODUTO");
        boolean comFornecedor = tudo || sel.contains("FORNECEDORES");
        boolean comCliente    = tudo || sel.contains("CLIENTE");
        boolean comReceber    = tudo || sel.contains("RECEBER");

        // O titulo so' entra se o cliente dele estiver no destino.
        if (comReceber) comCliente = true;

        if (comProduto || sel.contains("CATEGORIA")) steps.add(new GigatronCategoriaStep());
        if (comProduto || sel.contains("UNIDADE"))   steps.add(new GigatronUnidadeStep());
        if (comProduto || sel.contains("NCM"))       steps.add(new GigatronNcmStep());
        if (comProduto || sel.contains("CEST"))      steps.add(new GigatronCestStep());
        if (comFornecedor)                           steps.add(new GigatronFornecedorStep());
        if (comProduto)                              steps.add(new GigatronProdutoStep());
        if (comCliente)                              steps.add(new GigatronClienteStep());
        if (comReceber)                              steps.add(new GigatronReceberStep());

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

package br.com.lcsistemas.syspdv.smallsoft;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.smallsoft.step.*;
import br.com.lcsistemas.syspdv.step.AjusteGeralStep;
import br.com.lcsistemas.syspdv.step.AjustePosMigracaoStep;
import br.com.lcsistemas.syspdv.step.GrupoTributacaoStep;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Estrategia de migracao SMALLSOFT - origem <b>Firebird</b> (.FDB, ODS 11 / FB 2.5), destino
 * lc_sistemas.
 *
 * <p>Banco enxuto, com duas tabelas fazendo papel duplo:
 * <ul>
 *   <li>{@code CLIFOR} guarda <b>cliente E fornecedor</b>, separados pelo TAMANHO DO CGC
 *       (14 = CPF, 18 = CNPJ). A coluna {@code CLIFOR} existe mas vem nula em todas as linhas —
 *       e o proprio script do setor a preenche por esse criterio antes de usar.</li>
 *   <li>{@code ESTOQUE} guarda cadastro, preco e saldo juntos; a <b>categoria</b> e o campo
 *       {@code NOME} (o nome do produto e a {@code DESCRICAO}), a unidade e {@code MEDIDA}, o
 *       NCM e {@code CF} e o fornecedor e o NOME em texto.</li>
 * </ul>
 *
 * <p>{@code RECEBER} e {@code PAGAR} entram so' sem baixa ({@code RECEBIMENT}/{@code PAGAMENTO}
 * nulos), amarrados a contraparte <b>pelo nome</b>.
 *
 * <p>Cidade casa por <b>nome + UF</b> ({@code SmCidades}) — a origem nao tem codigo IBGE.
 *
 * <p>Tudo que o script faz NA ORIGEM (ALTER TABLE + UPDATE para criar id_categoria, id_cst,
 * id_fornecedor...) vira mapa em memoria: a origem do worker e somente leitura.
 *
 * <p>Isolado em {@code br.com.lcsistemas.syspdv.smallsoft}.
 */
public class MigracaoSmallsoft implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoSmallsoft.class.getName());
    private static final String NOME = "MigracaoSmallsoft";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final CancelCheck cancelCheck;

    public MigracaoSmallsoft(MigracaoContext ctx,
                       MigracaoEngine.ProgressListener listener,
                       CancelCheck cancelCheck) {
        this.ctx = ctx; this.listener = listener; this.cancelCheck = cancelCheck;
    }

    @Override public String getNome() { return NOME; }

    @Override
    public void executar(Connection conn) throws Exception {
        List<MigracaoStep> steps = buildSteps();
        int total = steps.size();
        log("[SMALLSOFT] Iniciando " + total + " steps (ECO CENTAURO Firebird → lc_sistemas)...");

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
        log("[SMALLSOFT] Todos os steps concluídos. Controle retorna ao MigracaoEngine.");
    }

    private List<MigracaoStep> buildSteps() {
        Set<String> sel  = ctx.getConfig().getTabelasSelecionadas();
        boolean     tudo = !ctx.getConfig().temSelecao();
        List<MigracaoStep> steps = new ArrayList<MigracaoStep>();

        boolean comProduto    = tudo || sel.contains("PRODUTO");
        boolean comFornecedor = tudo || sel.contains("FORNECEDORES");
        boolean comCliente    = tudo || sel.contains("CLIENTE");
        boolean comReceber = tudo || sel.contains("RECEBER");
        boolean comPagar   = tudo || sel.contains("PAGAR");

        // O produto e o contas a pagar amarram no fornecedor pelo nome; o receber, no cliente.
        if (comProduto) comFornecedor = true;
        if (comPagar)   comFornecedor = true;
        if (comReceber) comCliente    = true;

        if (comProduto || sel.contains("CATEGORIA"))    steps.add(new SmCategoriaStep());
        if (comProduto || sel.contains("UNIDADE"))      steps.add(new SmUnidadeStep());
        if (comProduto || sel.contains("NCM"))          steps.add(new SmNcmStep());
        if (comProduto || sel.contains("CEST"))         steps.add(new SmCestStep());
        if (comFornecedor)                              steps.add(new SmFornecedorStep());
        if (comProduto)                                 steps.add(new SmProdutoStep());
        if (comCliente)                                 steps.add(new SmClienteStep());
        if (comReceber)                                 steps.add(new SmReceberStep());
        if (comPagar)                                   steps.add(new SmPagarStep());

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

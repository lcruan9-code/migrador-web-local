package br.com.lcsistemas.syspdv.alterdata;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.alterdata.step.AdCategoriaStep;
import br.com.lcsistemas.syspdv.alterdata.step.AdCestStep;
import br.com.lcsistemas.syspdv.alterdata.step.AdClienteStep;
import br.com.lcsistemas.syspdv.alterdata.step.AdFornecedorStep;
import br.com.lcsistemas.syspdv.alterdata.step.AdNcmStep;
import br.com.lcsistemas.syspdv.alterdata.step.AdPagarStep;
import br.com.lcsistemas.syspdv.alterdata.step.AdProdutoStep;
import br.com.lcsistemas.syspdv.alterdata.step.AdReceberStep;
import br.com.lcsistemas.syspdv.alterdata.step.AdSubcategoriaStep;
import br.com.lcsistemas.syspdv.alterdata.step.AdUnidadeStep;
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
 * Estratégia de migração <b>ALTERDATA SHOP</b> — origem PostgreSQL ({@code .backup} do
 * {@code pg_dump} custom), destino lc_sistemas.
 *
 * <p>O banco do ALTERDATA guarda <b>a empresa inteira</b>: 16 schemas, um por módulo
 * (contabilidade, folha, ponto, fiscal, ativo imobilizado, guias…). O varejo é o
 * {@code wshop} e é só dele que a migração trata — mesmo ele sozinho tem 546 tabelas. Por isso
 * o sistema declara em {@code RegistroSistemas} a lista das tabelas que precisa: o restore
 * traz 13 em vez de 546, e o que seria uma espera de minutos num backup de meio giga vira
 * segundos.
 *
 * <p>Estrutura do cadastro (base de referência de out/2026, 511 MB):
 * <ul>
 *   <li>{@code produto} + {@code detalhe} — 933 itens, com preço, custo e tributação no detalhe</li>
 *   <li>{@code codigos} — códigos por tipo ({@code Chamada}, {@code EAN13}, {@code EAN8},
 *       {@code EAN12}, {@code Personalizado})</li>
 *   <li>{@code estoque} — razão diário de saldo, 43.937 linhas; é de onde sai o estoque</li>
 *   <li>{@code grupo} (8) e {@code familia} (2) — categoria e subcategoria</li>
 *   <li>{@code unidade} (3) — pela sigla</li>
 *   <li>{@code pessoas} (81) — cliente, fornecedor e usuário na mesma tabela</li>
 *   <li>{@code fluxo} (47.549) — contas a receber e a pagar juntas, 129 em aberto</li>
 * </ul>
 *
 * <p>Tudo que o script do setor faz NA ORIGEM (ALTER TABLE + UPDATE com JOIN para criar
 * id_unidade, estoque, id_cidade…) vira mapa em memória; o banco do cliente não é alterado.
 *
 * <p>Isolado em {@code br.com.lcsistemas.syspdv.alterdata}.
 */
public class MigracaoAlterdata implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoAlterdata.class.getName());
    private static final String NOME = "MigracaoAlterdata";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final CancelCheck cancelCheck;

    public MigracaoAlterdata(MigracaoContext ctx,
                             MigracaoEngine.ProgressListener listener,
                             CancelCheck cancelCheck) {
        this.ctx = ctx; this.listener = listener; this.cancelCheck = cancelCheck;
    }

    @Override public String getNome() { return NOME; }

    @Override
    public void executar(Connection conn) throws Exception {
        List<MigracaoStep> steps = buildSteps();
        int total = steps.size();
        log("[ALTERDATA] Iniciando " + total + " steps (ALTERDATA SHOP wshop → lc_sistemas)...");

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
        log("[ALTERDATA] Todos os steps concluídos. Controle retorna ao MigracaoEngine.");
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

        if (comProduto || sel.contains("UNIDADE"))      steps.add(new AdUnidadeStep());
        if (comProduto || sel.contains("CATEGORIA"))    steps.add(new AdCategoriaStep());
        if (comProduto || sel.contains("SUBCATEGORIA")) steps.add(new AdSubcategoriaStep());
        if (comProduto || sel.contains("NCM"))          steps.add(new AdNcmStep());
        if (comProduto || sel.contains("CEST"))         steps.add(new AdCestStep());
        if (comFornecedor)                              steps.add(new AdFornecedorStep());
        if (comProduto)                                 steps.add(new AdProdutoStep());
        if (comCliente)                                 steps.add(new AdClienteStep());
        if (comReceber)                                 steps.add(new AdReceberStep());
        if (comPagar)                                   steps.add(new AdPagarStep());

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

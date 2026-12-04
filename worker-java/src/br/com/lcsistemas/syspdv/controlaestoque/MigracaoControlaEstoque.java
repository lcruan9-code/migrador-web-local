package br.com.lcsistemas.syspdv.controlaestoque;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.controlaestoque.step.*;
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
 * Estratégia de migração <b>CONTROLA ESTOQUE</b> — origem backup SQL Server
 * ({@code .bak}, banco {@code BancoEstoque}), destino lc_sistemas.
 *
 * <p>Sistema de controle de estoque e frente de loja. Base de referência: loja de móveis e
 * eletrodomésticos de Itarantim/BA, Simples Nacional, backup de 6,3 MB restaurado no
 * {@code mssql/server:2022} em 04/12/2026. <b>Não veio script do setor nem relatório
 * extraído: o próprio backup é a única fonte do mapeamento.</b>
 *
 * <h3>Como a origem é por dentro</h3>
 * 46 tabelas, <b>zero chaves estrangeiras, zero views, zero procedures, zero triggers</b> —
 * as ligações são por convenção, e algumas estão erradas (ver
 * {@link ControlaEstoquePagarStep}). Toda coluna de valor é {@code varchar} em pt-BR, então
 * número nenhum é lido com {@code getDouble}: tudo passa por {@code numBR}.
 *
 * <p>Tabelas usadas: {@code tbProduto}, {@code tbFornecedor}, {@code tbCliente},
 * {@code tbNcm} (catálogo oficial, só para descrição), {@code tbVendaAprazo} ⋈
 * {@code tbVendaAprazoParcela} (a receber) e {@code tbEntrada} (a pagar).
 *
 * <p>Fora do escopo porque a origem não permite ou o LC recomeça: venda, pedido, NF-e,
 * grade ({@code tbGrade} vazia), transportadora, veículo, funcionário e CEST
 * (vazio nos 658 produtos).
 *
 * <p>Isolado em {@code br.com.lcsistemas.syspdv.controlaestoque} (CONTRATO §6).
 */
public class MigracaoControlaEstoque implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoControlaEstoque.class.getName());
    private static final String NOME = "MigracaoControlaEstoque";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final CancelCheck cancelCheck;

    public MigracaoControlaEstoque(MigracaoContext ctx,
                                   MigracaoEngine.ProgressListener listener,
                                   CancelCheck cancelCheck) {
        this.ctx = ctx; this.listener = listener; this.cancelCheck = cancelCheck;
    }

    @Override public String getNome() { return NOME; }

    @Override
    public void executar(Connection conn) throws Exception {
        List<MigracaoStep> steps = buildSteps();
        int total = steps.size();
        log("[CONTROLA ESTOQUE] Iniciando " + total + " steps (SQL Server → lc_sistemas)...");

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
        log("[CONTROLA ESTOQUE] Todos os steps concluídos. Controle retorna ao MigracaoEngine.");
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

        // o produto aponta para o fornecedor; o receber para o cliente; o pagar para o
        // fornecedor — as dependências entram junto, senão a FK fica nula em silêncio
        if (comProduto) comFornecedor = true;
        if (comPagar)   comFornecedor = true;
        if (comReceber) comCliente    = true;

        if (comFornecedor)                             steps.add(new ControlaEstoqueFornecedorStep());
        if (comProduto || sel.contains("CATEGORIA"))   steps.add(new ControlaEstoqueCategoriaStep());
        if (comProduto || sel.contains("FABRICANTE"))  steps.add(new ControlaEstoqueFabricanteStep());
        if (comProduto || sel.contains("UNIDADE"))     steps.add(new ControlaEstoqueUnidadeStep());
        if (comProduto || sel.contains("NCM"))         steps.add(new ControlaEstoqueNcmStep());
        if (comProduto)                                steps.add(new ControlaEstoqueCstCfopStep());
        if (comProduto)                                steps.add(new ControlaEstoqueProdutoStep());
        if (comCliente)                                steps.add(new ControlaEstoqueClienteStep());
        if (comReceber)                                steps.add(new ControlaEstoqueReceberStep());
        if (comPagar)                                  steps.add(new ControlaEstoquePagarStep());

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

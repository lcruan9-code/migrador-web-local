package br.com.lcsistemas.syspdv.atxxpert;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.step.*;
import br.com.lcsistemas.syspdv.atxxpert.step.*;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Estratégia de migração ATX XPERT — origem <b>SQL Server</b> (.MDF+.LDF, schema dbo),
 * destino lc_sistemas.
 *
 * <p>Tabelas da origem: PRODUTOS + PRODUTOSCODBAR (código de barras) + PRODUTOSPORLOCALVENDA
 * (o preço, que não está no cadastro) + GRUPOPRODUTOS (categoria) + MARCAS (fabricante) +
 * LOCALVENDAS (produto.local), NCM e unidade dentro do próprio produto, ENTIDADES (cliente) e
 * CONTASRECEBER. Endereço por IBGE (dbo.CIDADES). Tributação por REGIME (CONTRATO §5).
 *
 * <p><b>SEM fornecedor e SEM contas a pagar</b>: as tabelas existem na origem e estão vazias
 * (MEDIDO em 03/12/2026 na base CONVENIENCIA POSTO SANTA CECILIA).
 *
 * <p>O script do setor cobre só o produto e os lookups — cliente e receber foram mapeados a
 * partir da medição da origem.
 */
public class MigracaoAtxXpert implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoAtxXpert.class.getName());
    private static final String NOME = "MigracaoAtxXpert";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final CancelCheck cancelCheck;

    public MigracaoAtxXpert(MigracaoContext ctx,
                            MigracaoEngine.ProgressListener listener,
                            CancelCheck cancelCheck) {
        this.ctx = ctx; this.listener = listener; this.cancelCheck = cancelCheck;
    }

    @Override public String getNome() { return NOME; }

    @Override
    public void executar(Connection conn) throws Exception {
        List<MigracaoStep> steps = buildSteps();
        int total = steps.size();
        log("[ATX XPERT] Iniciando " + total + " steps (ATX XPERT SQL Server → lc_sistemas)...");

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
        log("[ATX XPERT] Todos os steps concluídos. Controle retorna ao MigracaoEngine.");
    }

    private List<MigracaoStep> buildSteps() {
        Set<String> sel  = ctx.getConfig().getTabelasSelecionadas();
        boolean     tudo = !ctx.getConfig().temSelecao();
        List<MigracaoStep> steps = new ArrayList<>();

        boolean comProduto = tudo || sel.contains("PRODUTO");
        boolean comCliente = tudo || sel.contains("CLIENTE");
        boolean comReceber = tudo || sel.contains("RECEBER");

        // CLIENTE é dependência de RECEBER (o título aponta para ENTIDADES).
        if (comReceber) comCliente = true;

        if (comProduto || sel.contains("UNIDADE"))    steps.add(new AtxXpertUnidadeStep());
        if (comProduto || sel.contains("CATEGORIA"))  steps.add(new AtxXpertCategoriaStep());
        if (comProduto || sel.contains("FABRICANTE")) steps.add(new AtxXpertFabricanteStep());
        if (comProduto || sel.contains("NCM"))        steps.add(new AtxXpertNcmStep());
        if (comProduto || sel.contains("CST"))        steps.add(new AtxXpertCstCfopStep());
        if (comProduto)                               steps.add(new AtxXpertProdutoStep());
        if (comCliente)                               steps.add(new AtxXpertClienteStep());
        if (comReceber)                               steps.add(new AtxXpertReceberStep());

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

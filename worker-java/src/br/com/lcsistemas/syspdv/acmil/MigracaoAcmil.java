package br.com.lcsistemas.syspdv.acmil;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.step.*;
import br.com.lcsistemas.syspdv.acmil.step.*;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Estratégia de migração ACMIL — origem <b>Firebird 2.5</b> (ODS 11, charset Cp1252),
 * destino lc_sistemas. Empresa única (CODEMP=1). Soft-delete por {@code EXCLUIDO = '*'}.
 *
 * <p>Tabelas origem: {@code TB_PRODUTO} (+ TB_UNIDADE, TB_GRUPO/TB_SUBGRUPO, TB_NCM, TB_CEST,
 * TB_FABRICANTE, TB_PRODUTOEAN, TB_PRODUTO_FORNECEDOR), {@code TB_FORNECEDOR}, {@code TB_CLIENTE}
 * (+ TB_CIDADE/TB_BAIRRO para endereço por IBGE), {@code TB_MOVRECEBER} (extrato do fiado) e
 * {@code TB_DOCTOS_PAGAR} (documentos a pagar).
 *
 * <p><b>O financeiro não segue o script manual em dois pontos</b>, porque o script contraria o
 * próprio sistema do cliente: o a receber não filtra por {@code ESPECIE='PD'} e o a pagar não
 * filtra por {@code NUMLOTE IS NOT NULL}. Ver {@link AcmilReceberStep} e {@link AcmilPagarStep}.
 *
 * <p>Tributação (id_cst/id_cfop) via {@link GrupoTributacaoStep}/{@link AjusteGeralStep}
 * compartilhados (regime do portal) — o produto NÃO grava CST. Isolado em
 * br.com.lcsistemas.syspdv.acmil.
 */
public class MigracaoAcmil implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoAcmil.class.getName());
    private static final String NOME = "MigracaoAcmil";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final CancelCheck cancelCheck;

    public MigracaoAcmil(MigracaoContext ctx,
                         MigracaoEngine.ProgressListener listener,
                         CancelCheck cancelCheck) {
        this.ctx = ctx; this.listener = listener; this.cancelCheck = cancelCheck;
    }

    @Override public String getNome() { return NOME; }

    @Override
    public void executar(Connection conn) throws Exception {
        List<MigracaoStep> steps = buildSteps();
        int total = steps.size();
        log("[ACMIL] Iniciando " + total + " steps (ACMIL Firebird → lc_sistemas)...");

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
        log("[ACMIL] Todos os steps concluídos. Controle retorna ao MigracaoEngine.");
    }

    private List<MigracaoStep> buildSteps() {
        Set<String> sel  = ctx.getConfig().getTabelasSelecionadas();
        boolean     tudo = !ctx.getConfig().temSelecao();
        List<MigracaoStep> steps = new ArrayList<>();

        boolean comProduto    = tudo || sel.contains("PRODUTO");
        boolean comFornecedor = tudo || sel.contains("FORNECEDORES");
        boolean comCliente    = tudo || sel.contains("CLIENTE");
        boolean comReceber    = tudo || sel.contains("RECEBER");
        boolean comPagar      = tudo || sel.contains("PAGAR");

        // FORNECEDOR é dependência do PRODUTO (produto.id_fornecedor via TB_PRODUTO_FORNECEDOR)
        if (comProduto) comFornecedor = true;
        // O título só existe com o dono: receber liga no cliente, pagar no fornecedor.
        if (comReceber) comCliente = true;
        if (comPagar)   comFornecedor = true;

        // Cadastros/lookups derivados do produto (mapas para o ProdutoStep)
        if (comProduto || sel.contains("NCM"))        steps.add(new AcmilNcmStep());
        if (comProduto || sel.contains("UNIDADE"))    steps.add(new AcmilUnidadeStep());
        if (comProduto || sel.contains("FABRICANTE")) steps.add(new AcmilFabricanteStep());
        if (comProduto || sel.contains("CATEGORIA"))  steps.add(new AcmilCategoriaStep());
        if (comProduto || sel.contains("CATEGORIA"))  steps.add(new AcmilSubcategoriaStep());
        if (comProduto || sel.contains("CEST"))       steps.add(new AcmilCestStep());
        if (comFornecedor)                            steps.add(new AcmilFornecedorStep());
        if (comProduto)                               steps.add(new AcmilProdutoStep());
        if (comCliente)                               steps.add(new AcmilClienteStep());
        if (comReceber)                               steps.add(new AcmilReceberStep());
        if (comPagar)                                 steps.add(new AcmilPagarStep());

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

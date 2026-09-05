package br.com.lcsistemas.syspdv.prosystem;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.step.*;
import br.com.lcsistemas.syspdv.prosystem.step.*;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Estratégia de migração PROSYSTEM (Farmácia/Drogaria) — origem <b>MySQL</b> via dump
 * {@code .sql} (schema {@code prosystem}, restaurado em container 5.7), destino
 * lc_sistemas.
 *
 * <p>Tabelas origem: grupo_produto/sub_grupo_produto → categoria/subcategoria; produto.unidade
 * → unidade; empresa (tipo_empresa FABRICANTE/FORNECEDOR) → fabricante/fornecedor;
 * produto.ncm/cest → ncm/cest; produto + generico + estoque + estoque_lote +
 * produto_cod_barra + tributacao → produto; cliente → cliente; estoque_lote → lote/lotedet;
 * receber+total → receber; financeiro → pagar. FKs cross-DB do .txt resolvidas em memória
 * (mapas). Regime tributário via {@code ctx.getConfig().getRegimeTributario()}
 * (SIMPLES→CST tabela 'B' via cascata de CSOSN; NORMAL→'A', ver pendência em
 * {@link ProsystemCstCfopStep}); GrupoTributacaoStep (compartilhado, espelha a stored
 * procedure NOVOGRUPOTRIB2 do .txt) por último.
 *
 * <p>Dependências: RECEBER→CLIENTE (total.cliente), PAGAR→FORNECEDOR (financeiro.empresa),
 * PRODUTO→CATEGORIA/SUBCATEGORIA/UNIDADE/FABRICANTE/FORNECEDOR/NCM/CEST/CST, LOTE→PRODUTO.
 */
public class MigracaoProsystem implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoProsystem.class.getName());
    private static final String NOME = "MigracaoProsystem";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final CancelCheck cancelCheck;

    public MigracaoProsystem(MigracaoContext ctx,
                              MigracaoEngine.ProgressListener listener,
                              CancelCheck cancelCheck) {
        this.ctx = ctx; this.listener = listener; this.cancelCheck = cancelCheck;
    }

    @Override public String getNome() { return NOME; }

    @Override
    public void executar(Connection conn) throws Exception {
        List<MigracaoStep> steps = buildSteps();
        int total = steps.size();
        log("[PROSYSTEM] Iniciando " + total + " steps (Prosystem MySQL dump → lc_sistemas)...");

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
        log("[PROSYSTEM] Todos os steps concluídos. Controle retorna ao MigracaoEngine.");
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

        // Dependências: CLIENTE p/ RECEBER, FORNECEDOR p/ PAGAR e p/ PRODUTO (id_fornecedor)
        if (comReceber) comCliente    = true;
        if (comPagar)   comFornecedor = true;
        if (comProduto) comFornecedor = true;

        // Cadastros/tributos derivados do produto (mapas para o ProdutoStep)
        if (comProduto || sel.contains("CATEGORIA"))    steps.add(new ProsystemCategoriaStep());
        if (comProduto || sel.contains("SUBCATEGORIA")) steps.add(new ProsystemSubcategoriaStep());
        if (comProduto || sel.contains("UNIDADE"))      steps.add(new ProsystemUnidadeStep());
        if (comProduto || sel.contains("FABRICANTE"))   steps.add(new ProsystemFabricanteStep());
        if (comProduto || sel.contains("NCM"))          steps.add(new ProsystemNcmStep());
        if (comProduto || sel.contains("CEST"))         steps.add(new ProsystemCestStep());
        if (comProduto || sel.contains("CST"))          steps.add(new ProsystemCstCfopStep());

        if (comFornecedor)                              steps.add(new ProsystemFornecedorStep());
        if (comProduto)                                 steps.add(new ProsystemProdutoStep());
        if (comProduto)                                 steps.add(new ProsystemLoteStep());

        if (comCliente)                                 steps.add(new ProsystemClienteStep());
        if (comReceber)                                 steps.add(new ProsystemReceberStep());
        if (comPagar)                                   steps.add(new ProsystemPagarStep());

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

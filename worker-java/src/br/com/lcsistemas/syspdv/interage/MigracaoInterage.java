package br.com.lcsistemas.syspdv.interage;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.step.*;
import br.com.lcsistemas.syspdv.interage.step.*;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Estratégia de migração INTERAGE — origem <b>Firebird</b> (TABPRO, TABCLI, TABFOR, TABFAB,
 * TABGRU, TABPROFIL, TABPROCOD, TITULOR, TITULOP), destino lc_sistemas.
 *
 * <p>Baseado em "2 - SCRIPT MAIS COMPLETO.txt" (confirmado contra o gabarito
 * {@code docs/gabaritos/interage.md} — mesma contagem de tabelas/volume). Tabelas
 * fabricante/categoria/ncm/cest/unidade/cliente/fornecedor/produto/receber/pagar têm steps
 * próprios (ver {@code interage.step}); {@code ajusteestoque}/{@code estoque}/
 * {@code estoquesaldo} e a tributação ({@code grupotributacao}/{@code cst}/{@code cfop})
 * são cobertos pelos steps compartilhados {@link AjusteGeralStep} e
 * {@link GrupoTributacaoStep} — não foram duplicados aqui. {@code subcategoria} não tem
 * step: o .txt nunca a referencia, e o gabarito mostra só o registro-padrão fixo (1).
 *
 * <p>Dependências: RECEBER→CLIENTE (tituloR.codcli), PAGAR→FORNECEDOR (titulop.codfor),
 * PRODUTO→CATEGORIA/FABRICANTE/FORNECEDOR/NCM/CEST/UNIDADE/CST.
 */
public class MigracaoInterage implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoInterage.class.getName());
    private static final String NOME = "MigracaoInterage";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final CancelCheck cancelCheck;

    public MigracaoInterage(MigracaoContext ctx,
                             MigracaoEngine.ProgressListener listener,
                             CancelCheck cancelCheck) {
        this.ctx = ctx; this.listener = listener; this.cancelCheck = cancelCheck;
    }

    @Override public String getNome() { return NOME; }

    @Override
    public void executar(Connection conn) throws Exception {
        List<MigracaoStep> steps = buildSteps();
        int total = steps.size();
        log("[INTERAGE] Iniciando " + total + " steps (INTERAGE Firebird → lc_sistemas)...");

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
        log("[INTERAGE] Todos os steps concluídos. Controle retorna ao MigracaoEngine.");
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

        // Cliente é dep de Receber; Fornecedor é dep de Pagar e de Produto (id_fornecedor)
        if (comReceber) comCliente    = true;
        if (comPagar)   comFornecedor = true;
        if (comProduto) comFornecedor = true;

        // Cadastros/tributos derivados do produto (mapas para o ProdutoStep)
        if (comProduto || sel.contains("CATEGORIA"))   steps.add(new InterageCategoriaStep());
        if (comProduto || sel.contains("FABRICANTE"))  steps.add(new InterageFabricanteStep());
        if (comProduto || sel.contains("NCM"))         steps.add(new InterageNcmStep());
        if (comProduto || sel.contains("CEST"))        steps.add(new InterageCestStep());
        if (comProduto || sel.contains("UNIDADE"))     steps.add(new InterageUnidadeStep());
        if (comProduto || sel.contains("CST"))         steps.add(new InterageCstCfopStep());

        if (comFornecedor)                             steps.add(new InterageFornecedorStep());
        if (comProduto)                                steps.add(new InterageProdutoStep());

        if (comCliente)                                steps.add(new InterageClienteStep());
        if (comReceber)                                steps.add(new InterageReceberStep());
        if (comPagar)                                  steps.add(new InteragePagarStep());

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

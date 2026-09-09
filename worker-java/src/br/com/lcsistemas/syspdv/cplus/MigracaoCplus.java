package br.com.lcsistemas.syspdv.cplus;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.cplus.step.CplusCadastrosStep;
import br.com.lcsistemas.syspdv.cplus.step.CplusClienteStep;
import br.com.lcsistemas.syspdv.cplus.step.CplusFornecedorStep;
import br.com.lcsistemas.syspdv.cplus.step.CplusPagarStep;
import br.com.lcsistemas.syspdv.cplus.step.CplusProdutoStep;
import br.com.lcsistemas.syspdv.cplus.step.CplusReceberStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Estratégia de migração C-PLUS — origem <b>Firebird</b>, destino {@code lc_sistemas}.
 *
 * <p>Sistema ISOLADO: pacote próprio {@code br.com.lcsistemas.syspdv.cplus} e steps próprios; só
 * o framework compartilhado é reutilizado ({@code StepBase}, {@code AjustePosMigracaoStep},
 * {@code AjusteGeralStep}, {@code GrupoTributacaoStep}).
 *
 * <p><b>Fonte de verdade:</b> {@code Script\CPLUS\2 - SCRIPT VERSÃO NOVA CPLUS.txt}, conferido
 * contra o gabarito {@code docs/gabaritos/cplus.md} e contra o schema real do {@code CPlus.FDB}
 * (Firebird ODS 11 / FB 2.5 — origem Firebird é o default do worker, então não há registro em
 * {@code RegistroSistemas}). A pasta tem três variantes de script; esta é a que casa com o banco,
 * porque usa {@code PRODUTOESTOQUE}/{@code PRODUTOPRECO}/{@code CALCULOICMS}/
 * {@code CLASSIFICACAOFISCAL}, que existem, enquanto a "VERSÃO ANTIGA" fala de {@code produtos} e
 * {@code clientes} no plural, que não existem.
 *
 * <p><b>Ordem:</b> Fabricante · Categoria · Unidade · Ncm · Fornecedor · Produto · Cliente ·
 * Receber · Pagar · AjustePos · AjusteGeral · GrupoTributacao. Os cadastros vêm antes do produto
 * porque é deles que saem os mapas de FK; o fornecedor vem antes do produto
 * ({@code PRODUTO.CODFORN}) e antes do pagar; o cliente vem antes do receber.
 *
 * <p><b>De onde vem o resto do gabarito:</b> {@code estoque}/{@code ajusteestoque}/
 * {@code estoquesaldo}, os defaults de cliente/fornecedor/produto e a tributação
 * ({@code grupotributacao}) saem dos steps compartilhados do framework — não foram duplicados
 * aqui. {@code cest} não tem step: <b>esta origem não tem CEST em lugar nenhum</b> e o script
 * também não insere; o que aparece no gabarito é a tabela de referência que já vem no schema.
 *
 * <p><b>Tabelas que podem vir vazias, e isso é caso real:</b> no banco de homologação
 * {@code CLASSIFICACAOFISCAL}, {@code PRODUTOCODIGO}, {@code CONTARECEBER} e {@code CONTAPAGAR}
 * têm 0 registros. Os steps correspondentes terminam com {@code ins=0} e um aviso no log, sem
 * derrubar a migração — zero ali é o dado, não falha.
 */
public class MigracaoCplus implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoCplus.class.getName());
    private static final String NOME = "MigracaoCplus";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final AdaptadorMigracao.CancelCheck cancelCheck;

    public MigracaoCplus(MigracaoContext ctx,
                         MigracaoEngine.ProgressListener listener,
                         AdaptadorMigracao.CancelCheck cancelCheck) {
        this.ctx = ctx;
        this.listener = listener;
        this.cancelCheck = cancelCheck;
    }

    @Override public String getNome() { return NOME; }

    @Override
    public void executar(Connection conn) throws Exception {
        List<MigracaoStep> steps = buildSteps();
        int total = steps.size();
        log("[CPLUS] Iniciando " + total + " steps (C-PLUS Firebird → lc_sistemas)...");

        for (int i = 0; i < total; i++) {
            if (isCancelado()) throw new MigracaoException(NOME, "Cancelado no step " + (i + 1) + "/" + total);

            MigracaoStep step = steps.get(i);
            String nome = step.getNome();
            stepInicio(nome, i + 1, total);
            log("[Step " + (i + 1) + "/" + total + "] " + nome + " — preparando...");

            try {
                step.prepare(ctx);
                log("[Step " + (i + 1) + "/" + total + "] " + nome + " — executando...");
                step.execute(ctx);
                ctx.getDestinoConn().commit();

                MigracaoContext.StepStats s = ctx.getStats().get(nome);
                int ins = s != null ? s.inseridos : 0;
                int ign = s != null ? s.ignorados : 0;
                int err = s != null ? s.erros     : 0;
                log("[Step " + (i + 1) + "/" + total + "] " + nome
                    + " — OK. inseridos=" + ins + " ignorados=" + ign + " erros=" + err);

                if (err > 0) {
                    Object a = ctx.get("amostraErros_" + nome);
                    if (a instanceof List) {
                        @SuppressWarnings("unchecked") List<String> amostras = (List<String>) a;
                        if (!amostras.isEmpty()) {
                            log("[Step " + (i + 1) + "/" + total + "] " + nome
                                + " — Amostra dos primeiros " + amostras.size() + " erro(s):");
                            for (String em : amostras) log("    • " + em);
                        }
                    }
                }
                stepConcluido(nome, ins, ign, err, true);

            } catch (MigracaoException e) {
                log("[Step " + (i + 1) + "/" + total + "] " + nome + " — FALHOU: " + e.getMessage());
                try { ctx.getDestinoConn().rollback(); } catch (Exception rb) { /* ignora */ }
                step.rollback(ctx);
                MigracaoContext.StepStats s = ctx.getStats().get(nome);
                int ins = s != null ? s.inseridos : 0;
                int ign = s != null ? s.ignorados : 0;
                int err = s != null ? s.erros     : 0;
                stepConcluido(nome, ins, ign, err, false);
                step.cleanup(ctx);
                throw new MigracaoException(NOME,
                    "Migração interrompida em '" + nome + "': " + e.getMessage(), e);
            }
            step.cleanup(ctx);
        }
        log("[CPLUS] Todos os steps concluídos. Controle retorna ao MigracaoEngine.");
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

        // Dependências reais: produto referencia fornecedor (PRODUTO.CODFORN); receber precisa do
        // cliente (CONTARECEBER.CODCLI); pagar precisa do fornecedor (CONTAPAGAR.CODFORN).
        if (comProduto) comFornecedor = true;
        if (comReceber) comCliente    = true;
        if (comPagar)   comFornecedor = true;

        if (comProduto || sel.contains("FABRICANTE")) steps.add(new CplusCadastrosStep.Fabricante());
        if (comProduto || sel.contains("CATEGORIA"))  steps.add(new CplusCadastrosStep.Categoria());
        if (comProduto || sel.contains("UNIDADE"))    steps.add(new CplusCadastrosStep.Unidade());
        if (comProduto || sel.contains("NCM"))        steps.add(new CplusCadastrosStep.Ncm());

        if (comFornecedor)                            steps.add(new CplusFornecedorStep());
        if (comProduto)                               steps.add(new CplusProdutoStep());
        if (comCliente)                               steps.add(new CplusClienteStep());
        if (comReceber)                               steps.add(new CplusReceberStep());
        if (comPagar)                                 steps.add(new CplusPagarStep());

        // Pós-processamento genérico do framework (estoque, defaults e tributação do gabarito)
        steps.add(new br.com.lcsistemas.syspdv.step.AjustePosMigracaoStep());
        steps.add(new br.com.lcsistemas.syspdv.step.AjusteGeralStep());
        if (comProduto || sel.contains("GRUPO_TRIBUTACAO"))
            steps.add(new br.com.lcsistemas.syspdv.step.GrupoTributacaoStep());

        return steps;
    }

    private boolean isCancelado() { return cancelCheck != null && cancelCheck.isCancelado(); }
    private void log(String msg) { LOG.info(msg); if (listener != null) listener.onLog(msg); }
    private void stepInicio(String n, int a, int t) { if (listener != null) listener.onStepInicio(n, a, t); }
    private void stepConcluido(String n, int ins, int ign, int err, boolean ok) {
        if (listener != null) listener.onStepConcluido(n, ins, ign, err, ok);
    }
}

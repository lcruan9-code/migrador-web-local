package br.com.lcsistemas.syspdv.interage;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.interage.step.InterageCadastrosStep;
import br.com.lcsistemas.syspdv.interage.step.InterageClienteStep;
import br.com.lcsistemas.syspdv.interage.step.InterageFornecedorStep;
import br.com.lcsistemas.syspdv.interage.step.InteragePagarStep;
import br.com.lcsistemas.syspdv.interage.step.InterageProdutoStep;
import br.com.lcsistemas.syspdv.interage.step.InterageReceberStep;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Estratégia de migração INTERAGE — origem <b>Firebird</b>, destino {@code lc_sistemas}.
 *
 * <p>Sistema ISOLADO: pacote próprio {@code br.com.lcsistemas.syspdv.interage} e steps próprios;
 * só o framework compartilhado é reutilizado ({@code StepBase}, {@code AjustePosMigracaoStep},
 * {@code AjusteGeralStep}, {@code GrupoTributacaoStep}).
 *
 * <p><b>Fonte de verdade:</b> {@code Script\INTERAGE\3 - Scrip INTERAGE.txt}, conferido contra o
 * gabarito {@code docs/gabaritos/interage.md}. Origem em nove tabelas: {@code TABPRO} (produto),
 * {@code TABPROFIL} (preço/estoque por filial), {@code TABPROCOD} (códigos extras),
 * {@code TABFAB}, {@code TABGRU}, {@code TABFOR}, {@code TABCLI}, {@code TITULOR} e
 * {@code TITULOP}. Firebird ODS 11 (FB 2.5) — origem Firebird é o default do worker, então não há
 * registro em {@code RegistroSistemas}.
 *
 * <p><b>Ordem:</b> Fabricante · Categoria · Ncm · Cest · Unidade · Fornecedor · Produto ·
 * Cliente · Receber · Pagar · AjustePos · AjusteGeral · GrupoTributacao. Os cadastros vêm antes
 * do produto porque é deles que saem os mapas de FK; o fornecedor vem antes do produto
 * ({@code TABPRO.FORPRO01}) e antes do pagar; o cliente vem antes do receber.
 *
 * <p><b>De onde vem o resto do gabarito:</b> {@code estoque}/{@code ajusteestoque}/
 * {@code estoquesaldo}, os defaults de cliente/fornecedor/produto e a tributação
 * ({@code grupotributacao}/{@code cst}/{@code cfop}) saem dos steps compartilhados
 * {@code AjustePosMigracaoStep}, {@code AjusteGeralStep} e {@code GrupoTributacaoStep} — não
 * foram duplicados aqui. {@code subcategoria} não tem step: o script nunca a referencia e o
 * gabarito mostra só o registro padrão fixo.
 *
 * <p><b>Fornecedor e contas a pagar podem vir vazios</b> e isso é caso real: no banco de
 * homologação {@code TABFOR} e {@code TITULOP} têm 0 registros. Os dois steps terminam com
 * {@code ins=0} e um aviso no log, sem derrubar a migração.
 */
public class MigracaoInterage implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoInterage.class.getName());
    private static final String NOME = "MigracaoInterage";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final AdaptadorMigracao.CancelCheck cancelCheck;

    public MigracaoInterage(MigracaoContext ctx,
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
        log("[INTERAGE] Iniciando " + total + " steps (INTERAGE Firebird → lc_sistemas)...");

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
            } finally {
                step.cleanup(ctx);
            }
        }
        log("[INTERAGE] Todos os steps concluídos. Controle retorna ao MigracaoEngine.");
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

        // Dependências reais: produto referencia fornecedor (FORPRO01); receber precisa do
        // cliente (TITULOR.CODCLI); pagar precisa do fornecedor (TITULOP.CODFOR).
        if (comProduto) comFornecedor = true;
        if (comReceber) comCliente    = true;
        if (comPagar)   comFornecedor = true;

        if (comProduto || sel.contains("FABRICANTE")) steps.add(new InterageCadastrosStep.Fabricante());
        if (comProduto || sel.contains("CATEGORIA"))  steps.add(new InterageCadastrosStep.Categoria());
        if (comProduto || sel.contains("NCM"))        steps.add(new InterageCadastrosStep.Ncm());
        if (comProduto || sel.contains("CEST"))       steps.add(new InterageCadastrosStep.Cest());
        if (comProduto || sel.contains("UNIDADE"))    steps.add(new InterageCadastrosStep.Unidade());

        if (comFornecedor)                            steps.add(new InterageFornecedorStep());
        if (comProduto)                               steps.add(new InterageProdutoStep());
        if (comCliente)                               steps.add(new InterageClienteStep());
        if (comReceber)                               steps.add(new InterageReceberStep());
        if (comPagar)                                 steps.add(new InteragePagarStep());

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

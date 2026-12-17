package br.com.lcsistemas.syspdv.satfacil;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.satfacil.step.SatCadastrosStep;
import br.com.lcsistemas.syspdv.satfacil.step.SatFinanceiroStep;
import br.com.lcsistemas.syspdv.satfacil.step.SatPessoasStep;
import br.com.lcsistemas.syspdv.satfacil.step.SatProdutoStep;
import br.com.lcsistemas.syspdv.step.AjusteGeralStep;
import br.com.lcsistemas.syspdv.step.AjustePosMigracaoStep;
import br.com.lcsistemas.syspdv.step.GrupoTributacaoStep;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Estratégia de migração SAT FÁCIL — origem <b>Firebird 2.5</b> (ODS 11), destino
 * lc_sistemas.
 *
 * <p>Tabelas de origem: {@code PRODUTOS} (cadastro, preço, custo e estoque num lugar só),
 * {@code SECAO} → categoria, {@code UNIDADES} → unidade, {@code FABRICANTES} →
 * fabricante, {@code CLIENTES}, {@code FORNECEDORES}, {@code CONTAS_RECEBER} e
 * {@code CONTAS_PAGAR}. O NCM e o CEST saem do próprio cadastro do produto — não há
 * tabela de NCM do cliente.
 *
 * <p>O {@code AjusteGeralStep} compartilhado é quem aplica, no fim, as duas regras
 * globais de 17/12/2026: o corretor de GTIN (que tira do {@code codigo_barras} o código
 * que o LC recusaria) e o resgate de telefone da {@code obs}.
 */
public class MigracaoSatfacil implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoSatfacil.class.getName());
    private static final String NOME = "SATFACIL";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final CancelCheck cancelCheck;

    public MigracaoSatfacil(MigracaoContext ctx,
                            MigracaoEngine.ProgressListener listener,
                            CancelCheck cancelCheck) {
        this.ctx = ctx;
        this.listener = listener;
        this.cancelCheck = cancelCheck;
    }

    @Override public String getNome() { return NOME; }

    @Override
    public void executar(Connection conn) throws Exception {
        log("[" + NOME + "] Iniciando migracao...");

        List<MigracaoStep> steps = buildSteps();
        int total = steps.size();
        log("[" + NOME + "] Iniciando " + total + " steps...");

        for (int i = 0; i < total; i++) {
            if (isCancelado()) throw new MigracaoException(NOME, "Cancelado");

            MigracaoStep step = steps.get(i);
            String nome = step.getNome();
            stepInicio(nome, i + 1, total);
            log("[Step " + (i + 1) + "/" + total + "] " + nome + " - executando...");

            try {
                step.prepare(ctx);
                step.execute(ctx);
                ctx.getDestinoConn().commit();

                MigracaoContext.StepStats s = ctx.getStats().get(nome);
                int ins = s != null ? s.inseridos : 0;
                int ign = s != null ? s.ignorados : 0;
                int err = s != null ? s.erros     : 0;
                log("[Step " + (i + 1) + "/" + total + "] " + nome
                    + " - OK. inseridos=" + ins + " ignorados=" + ign + " erros=" + err);

                if (err > 0) {
                    @SuppressWarnings("unchecked")
                    List<String> amostras = (List<String>) ctx.get("amostraErros_" + nome);
                    if (amostras != null && !amostras.isEmpty()) {
                        log("[Step " + (i + 1) + "/" + total + "] " + nome
                            + " - Amostra dos primeiros " + amostras.size() + " erro(s):");
                        for (String em : amostras) log("    - " + em);
                    }
                }
                stepConcluido(nome, ins, ign, err, true);
            } catch (MigracaoException e) {
                log("[Step " + (i + 1) + "/" + total + "] " + nome + " - FALHOU: " + e.getMessage());
                try { ctx.getDestinoConn().rollback(); } catch (Exception ignored) {}
                step.rollback(ctx);
                stepConcluido(nome, 0, 0, 0, false);
                throw e;
            }
        }
        log("[" + NOME + "] Todos os steps concluidos.");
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

        // Cliente é dependência do Receber; Fornecedor é do Pagar (e o produto aponta
        // para o fornecedor por CODIGO_FORNECEDOR).
        if (comReceber) comCliente    = true;
        if (comPagar)   comFornecedor = true;

        if (comProduto) {
            steps.add(new SatCadastrosStep.Categoria());
            steps.add(new SatCadastrosStep.Unidade());
            steps.add(new SatCadastrosStep.Fabricante());
            steps.add(new SatCadastrosStep.Ncm());
            steps.add(new SatCadastrosStep.Cest());
        }
        if (comFornecedor || comProduto) steps.add(new SatPessoasStep.Fornecedor());
        if (comProduto)                  steps.add(new SatProdutoStep());
        if (comCliente)                  steps.add(new SatPessoasStep.Cliente());
        if (comReceber)                  steps.add(new SatFinanceiroStep.Receber());
        if (comPagar)                    steps.add(new SatFinanceiroStep.Pagar());

        steps.add(new AjustePosMigracaoStep());
        steps.add(new AjusteGeralStep());
        if (tudo || sel.contains("GRUPO_TRIBUTACAO")) steps.add(new GrupoTributacaoStep());

        return steps;
    }

    private boolean isCancelado() { return cancelCheck != null && cancelCheck.isCancelado(); }
    private void log(String msg) { if (listener != null) listener.onLog(msg); else LOG.info(msg); }
    private void stepInicio(String n, int a, int t) { if (listener != null) listener.onStepInicio(n, a, t); }
    private void stepConcluido(String n, int ins, int ign, int err, boolean ok) {
        if (listener != null) listener.onStepConcluido(n, ins, ign, err, ok);
    }
}

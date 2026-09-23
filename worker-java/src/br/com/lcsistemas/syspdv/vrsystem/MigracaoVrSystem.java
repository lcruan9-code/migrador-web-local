package br.com.lcsistemas.syspdv.vrsystem;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.step.*;
import br.com.lcsistemas.syspdv.vrsystem.step.*;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Estratégia de migração para E-Trade / VR System — origem <b>SQL Server</b> (schema dbo),
 * destino lc_sistemas.
 *
 * <p>Peculiaridades: preços vêm direto da Produto (Preco1/Custo1); FKs por GUID
 * (Marca/CEST/ClasseImposto); cidade resolvida por nome+UF; CST derivado de
 * ClasseImposto + regime. Cliente = Cli_For tipo 'C'; fornecedor = tipo 'F'.
 * GrupoTributacao por último.
 *
 * <p>Financeiro: as duas pontas saem da mesma {@code Financeiro_Conta} — receber com
 * {@code Pagar_Receber='R'} e pagar com {@code 'P'}. O filtro {@code Tipo='P'} vale só no
 * receber; no pagar ele zerava o resultado (ver {@code VrSystemPagarStep}).
 */
public class MigracaoVrSystem implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoVrSystem.class.getName());
    private static final String NOME = "MigracaoVrSystem";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final CancelCheck cancelCheck;

    public MigracaoVrSystem(MigracaoContext ctx,
                            MigracaoEngine.ProgressListener listener,
                            CancelCheck cancelCheck) {
        this.ctx = ctx; this.listener = listener; this.cancelCheck = cancelCheck;
    }

    @Override public String getNome() { return NOME; }

    @Override
    public void executar(Connection conn) throws Exception {
        List<MigracaoStep> steps = buildSteps();
        int total = steps.size();
        log("[VrSystem] Iniciando " + total + " steps...");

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
        log("[VrSystem] Todos os steps concluídos. Controle retorna ao MigracaoEngine.");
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

        if (comReceber) comCliente = true;
        if (comPagar)   comFornecedor = true;   // o título a pagar precisa do fornecedor

        if (comProduto || sel.contains("NCM"))          steps.add(new VrSystemNcmStep());
        if (comProduto || sel.contains("FABRICANTE"))   steps.add(new VrSystemFabricanteStep());
        if (comProduto || sel.contains("CATEGORIA"))    steps.add(new VrSystemCategoriaStep());
        if (comProduto || sel.contains("SUBCATEGORIA")) steps.add(new VrSystemSubcategoriaStep());
        if (comProduto || sel.contains("CEST"))         steps.add(new VrSystemCestStep());
        if (comFornecedor || comProduto)                steps.add(new VrSystemFornecedorStep());
        if (comProduto)                                 steps.add(new VrSystemProdutoStep());
        if (comCliente)                                 steps.add(new VrSystemClienteStep());
        if (comReceber)                                 steps.add(new VrSystemReceberStep());
        if (comPagar)                                   steps.add(new VrSystemPagarStep());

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

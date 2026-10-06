package br.com.lcsistemas.syspdv.excel;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.excel.step.*;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

/**
 * Estratégia de migração para o importador genérico de <b>EXCEL/planilha</b>.
 *
 * <p>Origem: registros normalizados (JSON) enviados pelo portal — uma linha por
 * produto, já chaveada pelos campos do LC. O {@link MigracaoEngine} lê o JSON
 * ({@link LeitorPlanilha}) e injeta em {@code ctx.put("excelRegistros", ...)}.
 * Não há conexão de banco de origem.
 *
 * <p><b>Escopo v1:</b> somente PRODUTOS (+ lookups NCM/CEST/CATEGORIA/UNIDADE/
 * FABRICANTE + tributação por regime). Sem cliente/fornecedor/contas.
 *
 * <p><b>Ordem:</b> Ncm/Cest/Categoria/Unidade/Fabricante/CstCfop → Produto →
 * AjustePos → AjusteGeral → GrupoTributacao (ÚLTIMO). Mesmo pipeline dos demais
 * sistemas; reusa StepBase, GrupoTributacaoStep e o SqlFileWriter.
 */
public class MigracaoExcel implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoExcel.class.getName());
    private static final String NOME = "MigracaoExcel";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final CancelCheck cancelCheck;

    public MigracaoExcel(MigracaoContext ctx,
                         MigracaoEngine.ProgressListener listener,
                         CancelCheck cancelCheck) {
        this.ctx         = ctx;
        this.listener    = listener;
        this.cancelCheck = cancelCheck;
    }

    @Override public String getNome() { return NOME; }

    @Override
    public void executar(Connection conn) throws Exception {
        List<MigracaoStep> steps = buildSteps();
        int total = steps.size();
        log("[Excel] Iniciando " + total + " steps...");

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
                int ins = s != null ? s.inseridos : 0;
                int ign = s != null ? s.ignorados : 0;
                int err = s != null ? s.erros     : 0;
                log("[Step " + (i + 1) + "/" + total + "] " + nome
                    + " — OK. inseridos=" + ins + " ignorados=" + ign + " erros=" + err);

                if (err > 0) {
                    @SuppressWarnings("unchecked")
                    java.util.List<String> amostras =
                        (java.util.List<String>) ctx.get("amostraErros_" + nome);
                    if (amostras != null && !amostras.isEmpty()) {
                        log("[Step " + (i + 1) + "/" + total + "] " + nome
                            + " — Amostra dos primeiros " + amostras.size() + " erro(s):");
                        for (String em : amostras) log("    • " + em);
                    }
                }
                stepConcluido(nome, ins, ign, err, true);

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
        log("[Excel] Todos os steps concluídos. Controle retorna ao MigracaoEngine.");
    }

    private List<MigracaoStep> buildSteps() {
        List<MigracaoStep> steps = new ArrayList<>();

        // Produtos, clientes e/ou contas a receber podem vir na mesma geração (cada um opcional).
        List<?> produtos = ctx.get("excelRegistros");
        List<?> clientes = ctx.get("excelRegistrosCliente");
        List<?> fornecedores = ctx.get("excelRegistrosFornecedor");
        List<?> receber  = ctx.get("excelRegistrosReceber");
        List<?> pagar    = ctx.get("excelRegistrosPagar");
        boolean temProduto = produtos != null && !produtos.isEmpty();
        boolean temCliente = clientes != null && !clientes.isEmpty();
        boolean temReceber = receber  != null && !receber.isEmpty();
        boolean temFornecedor = fornecedores != null && !fornecedores.isEmpty();
        boolean temPagar      = pagar != null && !pagar.isEmpty();

        // O fornecedor vem primeiro: ele apaga e recria o cadastro, e tanto o produto quanto o
        // ExcelFornecedorNomeStep (que completa com os nomes soltos da planilha de produtos)
        // dependem do que ficou ali.
        if (temFornecedor) {
            steps.add(new ExcelFornecedorStep());
        }
        if (temProduto) {
            // Lookups (criam cadastros a partir dos valores distintos das linhas)
            steps.add(new ExcelNcmStep());
            steps.add(new ExcelCestStep());
            steps.add(new ExcelCategoriaStep());
            steps.add(new ExcelSubcategoriaStep());
            steps.add(new ExcelUnidadeStep());
            steps.add(new ExcelFabricanteStep());
            steps.add(new ExcelCstCfopStep());
            steps.add(new ExcelFornecedorNomeStep());
            steps.add(new ExcelProdutoStep());
        }
        if (temCliente) {
            steps.add(new ExcelClienteStep());
        }
        if (temReceber) {
            steps.add(new ExcelReceberStep());   // DEPOIS do cliente (liga por numero_cartao/nome)
        }
        if (temPagar) {
            steps.add(new ExcelPagarStep());     // DEPOIS do fornecedor (liga por codigo/nome)
        }
        // Ajustes finais (cópias próprias do Excel — isoladas). GrupoTributacao só p/ produtos.
        steps.add(new ExcelAjustePosStep());
        steps.add(new ExcelAjusteGeralStep());
        if (temProduto) steps.add(new ExcelGrupoTributacaoStep());
        return steps;
    }

    private boolean isCancelado() { return cancelCheck != null && cancelCheck.isCancelado(); }
    private void log(String msg) { if (listener != null) listener.onLog(msg); }
    private void stepInicio(String n, int a, int t) { if (listener != null) listener.onStepInicio(n, a, t); }
    private void stepConcluido(String n, int ins, int ign, int err, boolean ok) {
        if (listener != null) listener.onStepConcluido(n, ins, ign, err, ok);
    }
}

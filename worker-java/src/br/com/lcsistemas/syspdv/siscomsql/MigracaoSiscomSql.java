package br.com.lcsistemas.syspdv.siscomsql;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.siscomsql.step.*;
import br.com.lcsistemas.syspdv.step.*;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Estratégia de migração do <b>"SISCOM" em SQL Server 2000</b>.
 *
 * <p><b>Cuidado com o nome.</b> O cliente renomeou o banco para {@code siscom}, mas este
 * <b>não é</b> o SISCOM que o setor tem mapeado em DBF, Firebird, MySQL e Excel — aquele usa
 * as tabelas {@code produtos}, {@code clientes}, {@code fornece}, {@code receber} e
 * {@code pagar}, e <b>nenhum desses nomes aparece neste arquivo</b> (varrido em 19/11/2026).
 * Também não é o SIAC. O fabricante de verdade é desconhecido: as tabelas se chamam
 * {@code ESTO01}, {@code INT00x}, {@code ABA001}, e o {@code RECNUM} em quase todas denuncia
 * conversão de um sistema Clipper/DBF. O sistema atende posto de combustível ({@code BOMBA},
 * {@code TANQUE}, {@code ANT_LEIT_LMC}) além de varejo; esta loja é de peças de moto.
 *
 * <p><b>A origem é lida do arquivo, sem anexar banco.</b> O {@code .MDF} é versão 539
 * (SQL Server 2000) e nenhuma imagem disponível abre isso — ver
 * {@link br.com.lcsistemas.syspdv.mdf2000.BancoMdf}. O tipo de origem é {@code mdf2000}.
 *
 * <p>De-para das tabelas, medido na base real:
 * <pre>
 *   ESTO01 (113 colunas, 8.211 linhas) → produto
 *   INT003 ( 35 colunas,   195 linhas) → fornecedor
 *   INT008 ( 84 colunas,    15 linhas) → cliente   (1 é o balcão, não migra)
 *   REC003 ( 30 colunas,     0 linhas) → receber
 *   PAG002 ( 28 colunas,     0 linhas) → pagar
 * </pre>
 * Unidade, categoria, fabricante, NCM e CEST não têm tabela: saem dos valores distintos do
 * próprio produto.
 */
public class MigracaoSiscomSql implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoSiscomSql.class.getName());
    private static final String NOME = "MigracaoSiscomSql";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final CancelCheck cancelCheck;

    public MigracaoSiscomSql(MigracaoContext ctx, MigracaoEngine.ProgressListener listener,
                             CancelCheck cancelCheck) {
        this.ctx = ctx; this.listener = listener; this.cancelCheck = cancelCheck;
    }

    @Override public String getNome() { return NOME; }

    @Override
    public void executar(Connection conn) throws Exception {
        List<MigracaoStep> steps = buildSteps();
        int total = steps.size();
        log("[SISCOM-SQL] Iniciando " + total + " steps (MDF SQL Server 2000 → lc_sistemas)...");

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
        log("[SISCOM-SQL] Todos os steps concluídos. Controle retorna ao MigracaoEngine.");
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

        // O título precisa da contraparte, e o produto aponta o fornecedor da última compra.
        if (comReceber) comCliente    = true;
        if (comPagar)   comFornecedor = true;
        if (comProduto) comFornecedor = true;

        if (comProduto || sel.contains("UNIDADE"))    steps.add(new SiscomSqlUnidadeStep());
        if (comProduto || sel.contains("CATEGORIA"))  steps.add(new SiscomSqlCategoriaStep());
        if (comProduto || sel.contains("FABRICANTE")) steps.add(new SiscomSqlFabricanteStep());
        if (comProduto || sel.contains("NCM"))        steps.add(new SiscomSqlNcmStep());
        if (comProduto || sel.contains("CEST"))       steps.add(new SiscomSqlCestStep());

        if (comFornecedor)                            steps.add(new SiscomSqlFornecedorStep());
        if (comProduto)                               steps.add(new SiscomSqlProdutoStep());
        if (comCliente)                               steps.add(new SiscomSqlClienteStep());
        if (comReceber)                               steps.add(new SiscomSqlReceberStep());
        if (comPagar)                                 steps.add(new SiscomSqlPagarStep());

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

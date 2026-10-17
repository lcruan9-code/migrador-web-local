package br.com.lcsistemas.syspdv.solucaomendes;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.solucaomendes.step.SmCategoriaStep;
import br.com.lcsistemas.syspdv.solucaomendes.step.SmClienteStep;
import br.com.lcsistemas.syspdv.solucaomendes.step.SmFabricanteStep;
import br.com.lcsistemas.syspdv.solucaomendes.step.SmFornecedorStep;
import br.com.lcsistemas.syspdv.solucaomendes.step.SmNcmStep;
import br.com.lcsistemas.syspdv.solucaomendes.step.SmPagarStep;
import br.com.lcsistemas.syspdv.solucaomendes.step.SmProdutoStep;
import br.com.lcsistemas.syspdv.solucaomendes.step.SmReceberStep;
import br.com.lcsistemas.syspdv.solucaomendes.step.SmUnidadeStep;
import br.com.lcsistemas.syspdv.step.AjusteGeralStep;
import br.com.lcsistemas.syspdv.step.AjustePosMigracaoStep;
import br.com.lcsistemas.syspdv.step.GrupoTributacaoStep;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Estratégia de migração <b>SOLUÇÃO MENDES</b> — origem Firebird 2.5 (ODS 11.3, {@code .GDB}),
 * destino lc_sistemas.
 *
 * <p>Base de referência (out/2026): uma farmácia no interior do CE, arquivo de 80 MB com 222
 * tabelas — das quais <b>56 têm dado</b>; o resto é módulo que a loja não usa (petshop,
 * produção, consultório, MDF-e). O banco é {@code CHARACTER SET NONE}: o texto vem como foi
 * gravado pelo Delphi, em WIN-1252.
 *
 * <p>Estrutura:
 * <ul>
 *   <li>{@code PRODUTO} — 4.420 itens, cadastro plano (sem grade, sem tabela de códigos).
 *       O código de barras está no {@code PRO_REFERENCIA}, não no {@code PRO_EAN}, que vem
 *       vazio</li>
 *   <li>{@code ESTOQUE} — espelho por empresa; bate exatamente com o {@code PRO_QUANTIDADE}
 *       do cadastro, então o saldo sai de lá mesmo</li>
 *   <li>{@code GRUPOS} (4) — categoria. <b>Não há subcategoria</b>: {@code SUBGRUPOS},
 *       {@code GRUPOS1}, {@code FAMILIA} e {@code LINHA} estão vazias</li>
 *   <li>{@code PRODUTO.PRO_MARCA} (464) — fabricante, em texto; a {@code FABRIC} está vazia</li>
 *   <li>{@code UNIDADE} (13, 5 em uso) e {@code PRODUTO.NCM} (242)</li>
 *   <li>{@code CLIENTES} — cliente e fornecedor na mesma tabela, pelo {@code CLI_TIPO}
 *       ('1' cliente, '2' fornecedor). Cidade por <b>código IBGE</b> ({@code MUNI_CODIGO})</li>
 *   <li>{@code CONTAS} — receber e pagar juntos, separados pelo tipo do dono. <b>Vazia na base
 *       de referência</b>: a loja não usa o financeiro</li>
 * </ul>
 *
 * <p><b>O CEST não entra.</b> O produto não tem o campo e a tabela {@code CEST} da origem é
 * uma lista por NCM com 158 NCMs ambíguos — deduzir dali gravaria CEST errado na nota.
 *
 * <p>Isolado em {@code br.com.lcsistemas.syspdv.solucaomendes}.
 */
public class MigracaoSolucaoMendes implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoSolucaoMendes.class.getName());
    private static final String NOME = "MigracaoSolucaoMendes";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final CancelCheck cancelCheck;

    public MigracaoSolucaoMendes(MigracaoContext ctx,
                                 MigracaoEngine.ProgressListener listener,
                                 CancelCheck cancelCheck) {
        this.ctx = ctx; this.listener = listener; this.cancelCheck = cancelCheck;
    }

    @Override public String getNome() { return NOME; }

    @Override
    public void executar(Connection conn) throws Exception {
        List<MigracaoStep> steps = buildSteps();
        int total = steps.size();
        log("[MENDES] Iniciando " + total + " steps (SOLUÇÃO MENDES → lc_sistemas)...");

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
        log("[MENDES] Todos os steps concluídos. Controle retorna ao MigracaoEngine.");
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
        // O produto liga por id_fornecedor, o receber por cliente e o pagar por fornecedor.
        if (comProduto) comFornecedor = true;
        if (comReceber) comCliente = true;
        if (comPagar)   comFornecedor = true;

        if (comProduto || sel.contains("UNIDADE"))    steps.add(new SmUnidadeStep());
        if (comProduto || sel.contains("CATEGORIA"))  steps.add(new SmCategoriaStep());
        if (comProduto || sel.contains("FABRICANTE")) steps.add(new SmFabricanteStep());
        if (comProduto || sel.contains("NCM"))        steps.add(new SmNcmStep());
        if (comFornecedor)                            steps.add(new SmFornecedorStep());
        if (comProduto)                               steps.add(new SmProdutoStep());
        if (comCliente)                               steps.add(new SmClienteStep());
        if (comReceber)                               steps.add(new SmReceberStep());
        if (comPagar)                                 steps.add(new SmPagarStep());

        steps.add(new AjustePosMigracaoStep());
        steps.add(new AjusteGeralStep());
        if (comProduto || sel.contains("GRUPO_TRIBUTACAO")) steps.add(new GrupoTributacaoStep());

        return steps;
    }

    private boolean isCancelado() { return cancelCheck != null && cancelCheck.isCancelado(); }
    private void log(String msg) { LOG.info(msg); if (listener != null) listener.onLog(msg); }
    private void stepInicio(String n, int a, int t) { if (listener != null) listener.onStepInicio(n, a, t); }
    private void stepConcluido(String n, int ins, int ign, int err, boolean ok) {
        if (listener != null) listener.onStepConcluido(n, ins, ign, err, ok);
    }
}

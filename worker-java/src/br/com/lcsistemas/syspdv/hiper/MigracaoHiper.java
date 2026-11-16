package br.com.lcsistemas.syspdv.hiper;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.step.*;
import br.com.lcsistemas.syspdv.hiper.step.*;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Estratégia de migração HIPER — origem <b>SQL Server</b> (.BAK 2025, schema dbo),
 * destino lc_sistemas.
 *
 * <p>Tabelas origem: produto + produto_variacao (grade) + produto_sinonimo (código de barras) +
 * saldo_estoque (estoque somado), hierarquia_produto (categoria), marca_produto (fabricante),
 * produto.id_ncm (ncm), ncm.codigo_cest (cest), unidade_medida (unidade), entidade + pessoa_fisica/
 * pessoa_juridica (cliente/fornecedor) com endereço por IBGE (cidade.id_ibge). FKs do produto
 * resolvidas em memória pelos IDs de origem.
 *
 * <p><b>SEM contas a receber/pagar</b> (decisão: 0 em aberto neste backup; o script só previa pagar).
 * <b>estoque_2 descartado</b> (coluna custom fora do schema LC). Tributação por NCM via
 * GrupoTributacaoStep (o produto NÃO grava CST). Isolado em br.com.lcsistemas.syspdv.hiper.
 */
public class MigracaoHiper implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoHiper.class.getName());
    private static final String NOME = "MigracaoHiper";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final CancelCheck cancelCheck;

    public MigracaoHiper(MigracaoContext ctx,
                         MigracaoEngine.ProgressListener listener,
                         CancelCheck cancelCheck) {
        this.ctx = ctx; this.listener = listener; this.cancelCheck = cancelCheck;
    }

    @Override public String getNome() { return NOME; }

    @Override
    public void executar(Connection conn) throws Exception {
        List<MigracaoStep> steps = buildSteps();
        int total = steps.size();
        log("[HIPER] Iniciando " + total + " steps (HIPER SQL Server → lc_sistemas)...");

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
        log("[HIPER] Todos os steps concluídos. Controle retorna ao MigracaoEngine.");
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

        // FORNECEDOR é dependência do PRODUTO (produto.id_entidade_fornecedor → fornecedor.id)
        if (comProduto) comFornecedor = true;
        // RECEBER precisa do cliente migrado (id vem de cliente.numero_cartao);
        // PAGAR precisa do mapa que o FornecedorStep publica. Mesmas dependências que o
        // portal já declara em GRUPOS_TABELAS.requires.
        if (comReceber) comCliente = true;
        if (comPagar)   comFornecedor = true;

        // Cadastros/lookups derivados do produto (mapas para o ProdutoStep)
        if (comProduto || sel.contains("CATEGORIA"))  steps.add(new HiperCategoriaStep());
        if (comProduto || sel.contains("FABRICANTE")) steps.add(new HiperFabricanteStep());
        if (comProduto || sel.contains("UNIDADE"))    steps.add(new HiperUnidadeStep());
        if (comProduto || sel.contains("NCM"))        steps.add(new HiperNcmStep());
        if (comProduto || sel.contains("CEST"))       steps.add(new HiperCestStep());
        if (comFornecedor)                            steps.add(new HiperFornecedorStep());
        if (comProduto)                               steps.add(new HiperProdutoStep());
        if (comCliente)                               steps.add(new HiperClienteStep());
        // Financeiro: depois de cliente/fornecedor, que são a origem dos ids no LC
        // De onde vêm as contas: do banco, ou da planilha que o operador anexou ao job?
        //
        // O backup do Hiper pode chegar SEM o financeiro — o do COMERCIAL DIAS (16/11/2026)
        // veio com o cadastro inteiro e `documento_receber`/`documento_pagar` vazias, porque os
        // títulos ficam na nuvem do fabricante e o que o cliente exporta é a planilha da tela.
        // Nesse caso o operador sobe o .BAK + as duas planilhas, e quem grava os títulos são os
        // steps do Excel, que ligam ao cadastro PELO NOME e criam a contraparte que faltar.
        // Eles rodam DEPOIS de cliente e fornecedor, que é o que a lista abaixo já garante.
        boolean contasDaPlanilha = MigracaoEngine.contasDePlanilha(ctx);
        if (comReceber) {
            steps.add(contasDaPlanilha
                ? new br.com.lcsistemas.syspdv.excel.step.ExcelReceberStep()
                : new HiperReceberStep());
        }
        if (comPagar) {
            steps.add(contasDaPlanilha
                ? new br.com.lcsistemas.syspdv.excel.step.ExcelPagarStep()
                : new HiperPagarStep());
        }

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

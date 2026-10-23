package br.com.lcsistemas.syspdv.facilsistemas;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.facilsistemas.step.FsCategoriaStep;
import br.com.lcsistemas.syspdv.facilsistemas.step.FsCestStep;
import br.com.lcsistemas.syspdv.facilsistemas.step.FsClienteStep;
import br.com.lcsistemas.syspdv.facilsistemas.step.FsFabricanteStep;
import br.com.lcsistemas.syspdv.facilsistemas.step.FsFornecedorStep;
import br.com.lcsistemas.syspdv.facilsistemas.step.FsNcmStep;
import br.com.lcsistemas.syspdv.facilsistemas.step.FsPagarStep;
import br.com.lcsistemas.syspdv.facilsistemas.step.FsProdutoStep;
import br.com.lcsistemas.syspdv.facilsistemas.step.FsReceberStep;
import br.com.lcsistemas.syspdv.facilsistemas.step.FsSubcategoriaStep;
import br.com.lcsistemas.syspdv.facilsistemas.step.FsUnidadeStep;
import br.com.lcsistemas.syspdv.step.AjusteGeralStep;
import br.com.lcsistemas.syspdv.step.AjustePosMigracaoStep;
import br.com.lcsistemas.syspdv.step.GrupoTributacaoStep;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Estratégia de migração <b>FACIL SISTEMAS</b> &mdash; origem Firebird ({@code .fdb}), destino
 * lc_sistemas.
 *
 * <p>Base de referência (out/2026): Firebird <b>ODS 13.1</b> (engine 5.0), 474 MB, 591 tabelas
 * e 1,97 milhão de linhas, das quais a migração usa dez tabelas. Uma loja de bairro no
 * Espírito Santo, em operação desde maio de 2025: 5.973 produtos, 186 clientes, 203
 * fornecedores.
 *
 * <p>Cada cadastro auxiliar tem <b>tabela própria</b> na origem — {@code UNIDADES} (32),
 * {@code DEPARTAMENTOS} (3), {@code SUBGRUPOS} (6), {@code ALIQUOTAS} (13) — e o fabricante é
 * um fornecedor com a marca ligada ({@code FORNECEDOR_FABRICANTE &lt;&gt; 0}). Cidade e estado
 * não estão no cadastro: vêm <b>pelo CEP</b>, passando pela {@code LOCALIDADES} (70.612) até o
 * código IBGE.
 *
 * <p>Três coisas que esta base diz e o script do setor não previa:
 *
 * <ul>
 *   <li><b>O {@code CST_ID} tem três dígitos e o primeiro é a origem da mercadoria.</b> A
 *       própria tabela {@code CST} da origem nomeia {@code '100'} como "ESTRANGEIRA -
 *       IMPORTACAO DIRETA". O script só resolve o SIMPLES (tabela B, pelo {@code CSOSN_ID});
 *       aqui o regime vem do portal e cada um tem a sua tabela, como manda o contrato;</li>
 *   <li><b>fabricante e categoria nascem sem ninguém apontando.</b> Os 5.973 produtos têm
 *       {@code FABRICANTES_ID} nulo, e todos estão no departamento 1 (GERAL) — que é
 *       justamente o nome que o script exclui por genérico. É a cara da origem, não defeito;
 *       os steps registram isso no log;</li>
 *   <li><b>o contas a pagar não tem baixa nenhuma</b> — ver {@link FsPagarStep}, que mede e
 *       avisa antes de migrar.</li>
 * </ul>
 *
 * <p>Tudo que o script do setor faz NA ORIGEM (ALTER TABLE + UPDATE com JOIN) vira mapa em
 * memória; o banco do cliente não é alterado.
 *
 * <p>Isolado em {@code br.com.lcsistemas.syspdv.facilsistemas}.
 */
public class MigracaoFacilSistemas implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoFacilSistemas.class.getName());
    private static final String NOME = "MigracaoFacilSistemas";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final CancelCheck cancelCheck;

    public MigracaoFacilSistemas(MigracaoContext ctx,
                                 MigracaoEngine.ProgressListener listener,
                                 CancelCheck cancelCheck) {
        this.ctx = ctx; this.listener = listener; this.cancelCheck = cancelCheck;
    }

    @Override public String getNome() { return NOME; }

    @Override
    public void executar(Connection conn) throws Exception {
        List<MigracaoStep> steps = buildSteps();
        int total = steps.size();
        log("[FACIL] Iniciando " + total + " steps (FACIL SISTEMAS → lc_sistemas)...");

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
        log("[FACIL] Todos os steps concluídos. Controle retorna ao MigracaoEngine.");
    }

    /**
     * A lista de steps, respeitando o que o operador marcou na tela.
     *
     * <p>As dependências são de mapa em memória, não de banco: o produto precisa dos seis
     * cadastros auxiliares, o receber precisa do cliente e o pagar precisa do fornecedor.
     * O fabricante lê a {@code FORNECEDORES} direto na origem, então <b>não</b> depende do
     * {@link FsFornecedorStep} — migrar só produto não arrasta o cadastro de fornecedor.
     */
    private List<MigracaoStep> buildSteps() {
        Set<String> sel  = ctx.getConfig().getTabelasSelecionadas();
        boolean     tudo = !ctx.getConfig().temSelecao();
        List<MigracaoStep> steps = new ArrayList<MigracaoStep>();

        boolean comProduto    = tudo || sel.contains("PRODUTO");
        boolean comFornecedor = tudo || sel.contains("FORNECEDORES");
        boolean comCliente    = tudo || sel.contains("CLIENTE");
        boolean comReceber    = tudo || sel.contains("RECEBER");
        boolean comPagar      = tudo || sel.contains("PAGAR");
        if (comReceber) comCliente = true;
        if (comPagar)   comFornecedor = true;

        if (comProduto || sel.contains("UNIDADE"))      steps.add(new FsUnidadeStep());
        if (comProduto || sel.contains("CATEGORIA"))    steps.add(new FsCategoriaStep());
        if (comProduto || sel.contains("SUBCATEGORIA")) steps.add(new FsSubcategoriaStep());
        if (comProduto || sel.contains("FABRICANTE"))   steps.add(new FsFabricanteStep());
        if (comProduto || sel.contains("NCM"))          steps.add(new FsNcmStep());
        if (comProduto || sel.contains("CEST"))         steps.add(new FsCestStep());
        if (comFornecedor)                              steps.add(new FsFornecedorStep());
        if (comProduto)                                 steps.add(new FsProdutoStep());
        if (comCliente)                                 steps.add(new FsClienteStep());
        if (comReceber)                                 steps.add(new FsReceberStep());
        if (comPagar)                                   steps.add(new FsPagarStep());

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

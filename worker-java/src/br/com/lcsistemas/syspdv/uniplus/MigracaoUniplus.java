package br.com.lcsistemas.syspdv.uniplus;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.step.AjusteGeralStep;
import br.com.lcsistemas.syspdv.step.AjustePosMigracaoStep;
import br.com.lcsistemas.syspdv.step.GrupoTributacaoStep;
import br.com.lcsistemas.syspdv.uniplus.step.*;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Estratégia de migração <b>UNIPLUS</b> — origem PostgreSQL, destino {@code lc_sistemas}.
 *
 * <p>Tabelas usadas: {@code produto} (com preço e tributação dentro), {@code saldoestoque}
 * (estoque por filial), {@code hierarquia} (categoria), {@code entidade} (cliente E fornecedor,
 * separados pelas colunas {@code cliente} e {@code fornecedor}), {@code cidade} (IBGE) e
 * {@code produtoean} (código de barras alternativo).
 *
 * <p><b>O setor já migrou este sistema 17 vezes à mão</b> — é o campeão do catálogo. Os scripts
 * (`0 - SCRIPT NOVO.txt`, jul/2025, e `1 - SCRIPT - BANCO ORIGINAL.txt`) rodam sobre um staging
 * MySQL chamado `uniplus`; os nomes de coluna foram conferidos um a um contra o PostgreSQL em
 * 26/11/2026 e <b>batem todos</b>.
 *
 * <p><b>Quatro pontos em que este pacote NÃO segue o script</b>, cada um por uma medição:
 * <ol>
 *   <li><b>Tributação não sobrescreve.</b> O script resolve o SIMPLES e logo depois roda o NORMAL
 *       por cima; aqui o regime da tela escolhe. Ver {@link UniProdutoStep}.</li>
 *   <li><b>O {@code precominimovenda} não vira {@code preco_venda2}</b> — é piso de preço, e no
 *       {@code preco_venda2} o PDV venderia por ele. Ver {@link UniProdutoStep}.</li>
 *   <li><b>Cliente sai com filtro.</b> O script migra TODA entidade como cliente; aqui entra só
 *       quem a origem marcou com {@code cliente = 1}. Ver {@link UniClienteStep}.</li>
 *   <li><b>Fornecedor do produto pelo código</b> ({@code produto.idfornecedor}), não pelo nome
 *       (`fornecedor.razao_social`) como o script fazia — código não erra por grafia.</li>
 * </ol>
 * Além disso o telefone do fornecedor vai nos campos próprios, não só na observação.
 *
 * <p><b>Financeiro: mapeado a partir do banco, não do script.</b> Nenhum dos 4 scripts do setor
 * toca em receber ou pagar — o modelo saiu da estrutura e, sobretudo, dos <b>comentários que o
 * próprio UNIPLUS grava no catálogo</b> ({@code pg_description}): {@code financeiro.tipo} é
 * "P=Pagar; R=Receber", {@code status} é "A=Aberto; Q=Quitado; E=Excluído" e
 * {@code tipodocumentofinanceiro.acao} é "2=Receber; 3=Pagar". Ver {@link UniFinanceiroSql}.
 *
 * <p>Os dois steps existem ({@link UniReceberStep}, {@link UniPagarStep}), mas os grupos seguem
 * <b>bloqueados na tela do portal</b> enquanto não houver base que os prove: aqui os 9.963
 * títulos em aberto (R$ 308.570,38) são <b>todos</b> recebível de cartão ({@code acao = 20}, com
 * a CIELO e a CEF MATRIZ no lugar do devedor), não existe um único crediário, e não existe
 * nenhuma linha com {@code tipo = 'P'}. Cada step registra a sua limitação no javadoc.
 *
 * <p>Isolado em {@code br.com.lcsistemas.syspdv.uniplus}.
 */
public class MigracaoUniplus implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoUniplus.class.getName());
    private static final String NOME = "MigracaoUniplus";

    /** As tabelas sem as quais este pacote não tem o que ler. */
    private static final String[] EXIGIDAS = { "produto", "entidade", "hierarquia" };

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final CancelCheck cancelCheck;

    public MigracaoUniplus(MigracaoContext ctx,
                           MigracaoEngine.ProgressListener listener,
                           CancelCheck cancelCheck) {
        this.ctx = ctx; this.listener = listener; this.cancelCheck = cancelCheck;
    }

    @Override public String getNome() { return NOME; }

    @Override
    public void executar(Connection conn) throws Exception {
        conferirVariante();

        List<MigracaoStep> steps = buildSteps();
        int total = steps.size();
        log("[UNIPLUS] Iniciando " + total + " steps (PostgreSQL -> lc_sistemas)...");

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
        log("[UNIPLUS] Todos os steps concluídos. Controle retorna ao MigracaoEngine.");
    }

    /**
     * O UNIPLUS tem <b>duas variantes de schema</b>, e este pacote só sabe ler uma.
     *
     * <p>A pasta do setor tem um script inteiro para a outra
     * (`3 - UNIPLUS - TABELAS COM OUTRO TIPO DE NOME.txt`), onde as tabelas se chamam
     * {@code est_produto}, {@code est_ncm} e {@code est_departamento}, com colunas diferentes
     * ({@code cdncm}, {@code nmdepartamento}, {@code departamento_id}). Sem esta conferência, uma
     * base dessa variante passaria por todos os steps lendo tabela inexistente e o cliente
     * receberia uma migração vazia <b>sem nenhum aviso</b> — o erro de cada step viraria só
     * "0 inseridos".
     */
    private void conferirVariante() throws MigracaoException {
        Set<String> tabelas = new HashSet<String>();
        Statement st = null; ResultSet rs = null;
        try {
            st = ctx.getOrigemConn().createStatement();
            rs = st.executeQuery("SELECT LOWER(table_name) FROM information_schema.tables"
                + " WHERE table_schema = 'public'");
            while (rs.next()) tabelas.add(rs.getString(1));
        } catch (Exception e) {
            LOG.warning("[UNIPLUS] nao consegui listar as tabelas da origem: " + e.getMessage());
            return;   // sem a lista, deixa seguir: o step e' quem vai falhar com o erro real
        } finally {
            if (rs != null) try { rs.close(); } catch (Exception ignored) { }
            if (st != null) try { st.close(); } catch (Exception ignored) { }
        }

        List<String> faltando = new ArrayList<String>();
        for (String t : EXIGIDAS) if (!tabelas.contains(t)) faltando.add(t);
        if (faltando.isEmpty()) return;

        boolean variantEst = tabelas.contains("est_produto") || tabelas.contains("est_departamento");
        throw new MigracaoException(NOME,
            "Este banco nao e' a variante de UNIPLUS que o worker le. Faltam as tabelas "
            + faltando + "."
            + (variantEst
               ? " O banco tem 'est_produto'/'est_departamento': e' a variante com nomes 'est_',"
                 + " que ainda nao foi implementada (ver o script"
                 + " '3 - UNIPLUS - TABELAS COM OUTRO TIPO DE NOME.txt' do setor)."
               : " Confira se o backup e' mesmo de um UNIPLUS."));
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
        // o produto e o pagar ligam por id_fornecedor; o receber, por cliente
        if (comProduto || comPagar) comFornecedor = true;
        if (comReceber)             comCliente    = true;

        if (comFornecedor)                            steps.add(new UniFornecedorStep());
        if (comProduto || sel.contains("CATEGORIA"))  steps.add(new UniCategoriaStep());
        if (comProduto || sel.contains("UNIDADE"))    steps.add(new UniUnidadeStep());
        if (comProduto || sel.contains("NCM"))        steps.add(new UniNcmStep());
        if (comProduto || sel.contains("CEST"))       steps.add(new UniCestStep());
        if (comProduto)                               steps.add(new UniProdutoStep());
        if (comCliente)                               steps.add(new UniClienteStep());
        if (comReceber)                               steps.add(new UniReceberStep());
        if (comPagar)                                 steps.add(new UniPagarStep());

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

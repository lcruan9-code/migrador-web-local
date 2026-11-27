package br.com.lcsistemas.syspdv.sysala;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.step.AjusteGeralStep;
import br.com.lcsistemas.syspdv.step.AjustePosMigracaoStep;
import br.com.lcsistemas.syspdv.step.GrupoTributacaoStep;
import br.com.lcsistemas.syspdv.sysala.step.*;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Estratégia de migração <b>SYS ALA</b> (Web Systems Technology) — origem PostgreSQL 9.3,
 * destino {@code lc_sistemas}.
 *
 * <p><b>Sistema mapeado do zero: não existe script do setor.</b> Todo o de-para saiu da
 * estrutura do banco, das views que o próprio sistema define e de um relatório que o cliente
 * emitiu. O banco é {@code SYS_DADOS}, {@code client_encoding = LATIN1}, com 313 relações em
 * {@code public} e 230 tabelas com dados — das quais este pacote usa 14.
 *
 * <p><b>Atenção ao dialeto:</b> PostgreSQL <b>9.3</b>. A cláusula {@code FILTER} em agregado só
 * existe a partir da 9.4 e dá erro de sintaxe aqui; todo SQL deste pacote usa {@code CASE WHEN}.
 *
 * <p><b>O financeiro é lido pelas views da origem</b>, {@code sys_creceber_saldo_view} e
 * {@code sys_cpagar_saldo_view}, e não por SQL reescrito. Elas calculam o saldo
 * ({@code valor − Σ(baixas)}) e carregam quatro exclusões no {@code WHERE} — orçamento não
 * encerrado, cupom fiscal 65 e cupom comum conforme o {@code sys_setup}, e título avulso. Ler a
 * view faz o step concordar com o sistema por construção, em vez de ter uma segunda opinião
 * sobre o que está em aberto.
 *
 * <p><b>O receber está provado contra o cliente.</b> O relatório "Relação de Contas a Receber -
 * Vencidos/AVencer", emitido pelo próprio SYS ALA em 26/11/2026 16:01 sem nenhum filtro, fecha em
 * 7.560 títulos e R$ 1.066.741,91; o cruzamento título a título (cliente + vencimento + valor)
 * casou <b>7.560 de 7.560</b>. Ver {@link SysAlaReceberStep}, inclusive a armadilha da contagem
 * que coincide.
 *
 * <p><b>O pagar NÃO está provado, e isso é uma decisão consciente do operador.</b> Nesta base a
 * baixa de contas a pagar não existe: {@code sys_despesa} tem 0 linhas e {@code cpagar_status} é
 * NULL nos 17.289 títulos, contra <b>183.970 baixas no receber</b>. Sem baixa, a view devolve o
 * histórico inteiro (R$ 12.849.273,01) como dívida em aberto. O operador foi informado do número
 * e da consequência em 27/11/2026, confirmou que a loja tem contas a pagar de verdade e optou por
 * migrar assim mesmo — a limpeza do que já foi pago será feita no LC. O {@link SysAlaPagarStep}
 * detecta a ausência de baixa e <b>avisa no log da migração</b>, com quantidade e soma.
 *
 * <p><b>Uma empresa só.</b> {@code sys_empresa} tem 1 linha, {@code sys_emitente} está vazia, e
 * toda coluna de empresa nas tabelas de movimento tem um único valor distinto — não há multi-loja
 * neste backup.
 *
 * <p>Isolado em {@code br.com.lcsistemas.syspdv.sysala}.
 */
public class MigracaoSysAla implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoSysAla.class.getName());
    private static final String NOME = "MigracaoSysAla";

    /** As tabelas sem as quais este pacote não tem o que ler. */
    private static final String[] EXIGIDAS = { "sys_produto", "sys_cliente", "sys_fornecedor" };

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final CancelCheck cancelCheck;

    public MigracaoSysAla(MigracaoContext ctx,
                          MigracaoEngine.ProgressListener listener,
                          CancelCheck cancelCheck) {
        this.ctx = ctx; this.listener = listener; this.cancelCheck = cancelCheck;
    }

    @Override public String getNome() { return NOME; }

    @Override
    public void executar(Connection conn) throws Exception {
        conferirEstrutura();

        List<MigracaoStep> steps = buildSteps();
        int total = steps.size();
        log("[SYS ALA] Iniciando " + total + " steps (PostgreSQL -> lc_sistemas)...");

        for (int i = 0; i < total; i++) {
            if (isCancelado()) {
                throw new MigracaoException(NOME, "Cancelado no step " + (i + 1) + "/" + total);
            }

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
                    java.util.List<String> amostras =
                        (java.util.List<String>) ctx.get("amostraErros_" + nome);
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
        log("[SYS ALA] Todos os steps concluídos. Controle retorna ao MigracaoEngine.");
    }

    /**
     * O banco é mesmo um SYS ALA?
     *
     * <p>Sem esta conferência, um backup de outro sistema passaria por todos os steps lendo
     * tabela inexistente e o cliente receberia uma migração vazia <b>sem nenhum aviso</b> — cada
     * step viraria só "0 inseridos". A lição é do UNIPLUS, onde o mesmo fornecedor tem duas
     * variantes de schema.
     */
    private void conferirEstrutura() throws MigracaoException {
        Set<String> tabelas = new HashSet<String>();
        Statement st = null; ResultSet rs = null;
        try {
            st = ctx.getOrigemConn().createStatement();
            rs = st.executeQuery("SELECT LOWER(table_name) FROM information_schema.tables"
                + " WHERE table_schema = 'public'");
            while (rs.next()) tabelas.add(rs.getString(1));
        } catch (Exception e) {
            LOG.warning("[SYS ALA] nao consegui listar as tabelas da origem: " + e.getMessage());
            return;   // sem a lista, deixa seguir: o step e' quem vai falhar com o erro real
        } finally {
            if (rs != null) try { rs.close(); } catch (Exception ignored) { }
            if (st != null) try { st.close(); } catch (Exception ignored) { }
        }

        List<String> faltando = new ArrayList<String>();
        for (String t : EXIGIDAS) if (!tabelas.contains(t)) faltando.add(t);
        if (!faltando.isEmpty()) {
            throw new MigracaoException(NOME,
                "Este banco nao parece ser um SYS ALA: faltam as tabelas " + faltando
                + ". Confira se o backup e' mesmo do SYS ALA (Web Systems Technology).");
        }

        // As views sao o coracao do financeiro: sem elas o receber e o pagar sairiam vazios.
        for (String v : new String[]{ "sys_creceber_saldo_view", "sys_cpagar_saldo_view" }) {
            if (!tabelas.contains(v)) {
                LOG.warning("[SYS ALA] a view " + v + " nao existe nesta base — o financeiro"
                    + " correspondente vai falhar com erro de SQL, nao em silencio.");
            }
        }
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
        // o produto e o pagar ligam por fornecedor; o receber, por cliente
        if (comProduto || comPagar) comFornecedor = true;
        if (comReceber)             comCliente    = true;

        if (comFornecedor)                            steps.add(new SysAlaFornecedorStep());
        if (comProduto || sel.contains("CATEGORIA"))  steps.add(new SysAlaCategoriaStep());
        if (comProduto || sel.contains("UNIDADE"))    steps.add(new SysAlaUnidadeStep());
        if (comProduto || sel.contains("NCM"))        steps.add(new SysAlaNcmStep());
        if (comProduto || sel.contains("CEST"))       steps.add(new SysAlaCestStep());
        if (comProduto)                               steps.add(new SysAlaProdutoStep());
        if (comCliente)                               steps.add(new SysAlaClienteStep());
        if (comReceber)                               steps.add(new SysAlaReceberStep());
        if (comPagar)                                 steps.add(new SysAlaPagarStep());

        steps.add(new AjustePosMigracaoStep());
        steps.add(new AjusteGeralStep());
        if (comProduto || sel.contains("GRUPO_TRIBUTACAO")) steps.add(new GrupoTributacaoStep());

        return steps;
    }

    private boolean isCancelado() { return cancelCheck != null && cancelCheck.isCancelado(); }
    private void log(String msg) { if (listener != null) listener.onLog(msg); }
    private void stepInicio(String n, int a, int t) {
        if (listener != null) listener.onStepInicio(n, a, t);
    }
    private void stepConcluido(String n, int ins, int ign, int err, boolean ok) {
        if (listener != null) listener.onStepConcluido(n, ins, ign, err, ok);
    }
}

package br.com.lcsistemas.syspdv.imendes;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.imendes.step.*;
import br.com.lcsistemas.syspdv.step.AjusteGeralStep;
import br.com.lcsistemas.syspdv.step.AjustePosMigracaoStep;
import br.com.lcsistemas.syspdv.step.GrupoTributacaoStep;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Estratégia de migração <b>iMendes</b> — origem Firebird 3.0 (ODS 12), destino
 * {@code lc_sistemas}. <b>Multi-empresa: uma loja por banco.</b>
 *
 * <p>Sistema mapeado do zero, sem script do setor. O nome sai da tabela
 * {@code CONFIGURACOES_IMENDES}; o banco tem 629 tabelas e este pacote usa quatro
 * ({@code EMITENTE}, {@code ESTOQUE}, {@code EST_TRIBUTACAO}, {@code CLIENTES}).
 *
 * <p><b>O que torna este adapter diferente de todos os outros do worker:</b> ele roda os steps
 * de cadastro <b>uma vez por banco</b>, trocando a conexão de origem entre as voltas, e marca
 * no contexto de qual empresa é a volta. O resto do worker assume uma origem e
 * {@code id_empresa = 1}; aqui o cliente tem duas lojas, cada uma com seu banco e seu
 * {@code EMITENTE}, e as duas precisam existir separadas no LC — com o estoque de cada uma no
 * seu próprio {@code localestoque}.
 *
 * <p><b>A empresa 1 é a do arquivo principal</b>, que é o maior do pacote (o critério é do
 * descompactador). No caso que originou o pacote, ALZEMIR VARIEDADES (121 MB, 2.660 produtos)
 * ficou como empresa 1 e PARAISO INFANTIL (39 MB, 498) como empresa 2. O adapter
 * <b>loga o CNPJ de cada empresa na ordem em que as numerou</b>, para a conferência não
 * depender de abrir o banco.
 *
 * <p><b>Os steps de ajuste rodam UMA VEZ, no fim</b>, depois da última loja: eles varrem o
 * destino inteiro (zeram estoque negativo, corrigem GTIN, montam os grupos de tributação) e
 * rodá-los no meio faria a segunda loja desfazer o trabalho feito para a primeira.
 *
 * <p>O {@code AjusteEstoqueStep} compartilhado <b>não</b> entra: ele grava
 * {@code id_empresa = 1} fixo. Quem cuida do estoque aqui é o {@link ImendesEstoqueStep}.
 */
public class MigracaoImendes implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoImendes.class.getName());
    private static final String NOME = "MigracaoImendes";

    /** Tabelas sem as quais este pacote não tem o que ler. */
    private static final String[] EXIGIDAS = { "ESTOQUE", "CLIENTES", "EMITENTE" };

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final CancelCheck cancelCheck;

    public MigracaoImendes(MigracaoContext ctx,
                           MigracaoEngine.ProgressListener listener,
                           CancelCheck cancelCheck) {
        this.ctx = ctx; this.listener = listener; this.cancelCheck = cancelCheck;
    }

    @Override public String getNome() { return NOME; }

    @Override
    public void executar(Connection conn) throws Exception {
        conferirEstrutura(ctx.getOrigemConn());

        List<String> extras = ctx.getConfig().getArquivosExtras();
        int totalEmpresas = 1 + (extras == null ? 0 : extras.size());
        log("[IMENDES] " + totalEmpresas + " loja(s) neste pacote — uma empresa por banco.");

        Connection origemPrincipal = ctx.getOrigemConn();
        try {
            // ── Empresa 1: a conexão que o engine já abriu ────────────────────
            rodarLoja(1, origemPrincipal, totalEmpresas);

            // ── Empresas 2..N: abertas aqui, com o mesmo driver e charset ─────
            for (int i = 0; extras != null && i < extras.size(); i++) {
                if (isCancelado()) throw new MigracaoException(NOME, "Cancelado");
                int empresa = i + 2;
                String caminho = extras.get(i);
                log("[IMENDES] Abrindo a base da empresa " + empresa + ": "
                    + new java.io.File(caminho).getName());
                Connection outra = null;
                try {
                    outra = abrirFirebird(caminho);
                    conferirEstrutura(outra);
                    ctx.setOrigemConn(outra);
                    rodarLoja(empresa, outra, totalEmpresas);
                } finally {
                    ctx.setOrigemConn(origemPrincipal);   // o engine fecha só esta
                    if (outra != null) try { outra.close(); } catch (Exception ignored) { }
                }
            }

            // ── Ajustes finais: uma vez só, com todas as lojas já no destino ──
            rodarSteps(ajustesFinais(), "ajuste final");
            log("[IMENDES] Todas as lojas concluídas.");

        } finally {
            ctx.setOrigemConn(origemPrincipal);
        }
    }

    /** Os steps de cadastro de UMA loja, na ordem. */
    private void rodarLoja(int empresa, Connection origem, int total) throws Exception {
        ctx.put("imendesEmpresaAtual", Integer.valueOf(empresa));
        log("[IMENDES] ===== Loja " + empresa + "/" + total + " =====");
        rodarSteps(stepsDaLoja(), "loja " + empresa);
    }

    private List<MigracaoStep> stepsDaLoja() {
        Set<String> sel  = ctx.getConfig().getTabelasSelecionadas();
        boolean     tudo = !ctx.getConfig().temSelecao();
        List<MigracaoStep> steps = new ArrayList<MigracaoStep>();

        boolean comProduto = tudo || sel.contains("PRODUTO");
        boolean comCliente = tudo || sel.contains("CLIENTE");

        // A empresa SEMPRE entra: é ela que numera a loja e cria o localestoque, e sem isso
        // os steps seguintes não sabem em que empresa gravar.
        steps.add(new ImendesEmpresaStep());
        if (comProduto || sel.contains("NCM"))     steps.add(new ImendesNcmStep());
        if (comProduto || sel.contains("UNIDADE")) steps.add(new ImendesUnidadeStep());
        if (comProduto)                            steps.add(new ImendesProdutoStep());
        if (comCliente)                            steps.add(new ImendesClienteStep());
        // O estoque NÃO entra aqui: ele roda uma vez, no fim, DEPOIS do AjusteGeralStep —
        // que apaga e reescreve a estoquesaldo com id_empresa=1 fixo. Ver ImendesEstoqueStep.
        return steps;
    }

    private List<MigracaoStep> ajustesFinais() {
        Set<String> sel  = ctx.getConfig().getTabelasSelecionadas();
        boolean     tudo = !ctx.getConfig().temSelecao();
        List<MigracaoStep> steps = new ArrayList<MigracaoStep>();
        steps.add(new AjustePosMigracaoStep());
        steps.add(new AjusteGeralStep());
        // DEPOIS do ajuste geral, e não antes: ele reescreve estoquesaldo com empresa 1 fixa.
        if (tudo || sel.contains("PRODUTO") || sel.contains("ESTOQUE")
            || sel.contains("AJUSTE_ESTOQUE") || sel.contains("ESTOQUE_SALDO")) {
            steps.add(new ImendesEstoqueStep());
        }
        if (tudo || sel.contains("GRUPO_TRIBUTACAO")) steps.add(new GrupoTributacaoStep());
        return steps;
    }

    private void rodarSteps(List<MigracaoStep> steps, String rotulo) throws Exception {
        int total = steps.size();
        for (int i = 0; i < total; i++) {
            if (isCancelado()) throw new MigracaoException(NOME, "Cancelado em " + rotulo);

            MigracaoStep step = steps.get(i);
            String nome = step.getNome();
            stepInicio(nome, i + 1, total);
            log("[" + rotulo + "] [" + (i + 1) + "/" + total + "] " + nome + " — executando...");

            try {
                step.prepare(ctx);
                step.execute(ctx);
                ctx.getDestinoConn().commit();

                MigracaoContext.StepStats st = ctx.getStats().get(nome);
                int ins = st != null ? st.inseridos : 0;
                int ign = st != null ? st.ignorados : 0;
                int err = st != null ? st.erros     : 0;
                log("[" + rotulo + "] [" + (i + 1) + "/" + total + "] " + nome
                    + " — OK. inseridos=" + ins + " ignorados=" + ign + " erros=" + err);

                if (err > 0) {
                    @SuppressWarnings("unchecked")
                    List<String> amostras = (List<String>) ctx.get("amostraErros_" + nome);
                    if (amostras != null && !amostras.isEmpty()) {
                        log("[" + rotulo + "] " + nome + " — amostra dos primeiros "
                            + amostras.size() + " erro(s):");
                        for (String em : amostras) log("    • " + em);
                    }
                }
                stepConcluido(nome, ins, ign, err, true);

            } catch (MigracaoException e) {
                log("[" + rotulo + "] " + nome + " — FALHOU: " + e.getMessage());
                try { ctx.getDestinoConn().rollback(); } catch (Exception ignored) { }
                step.rollback(ctx);
                stepConcluido(nome, 0, 0, 0, false);
                step.cleanup(ctx);
                throw new MigracaoException(NOME,
                    "Migração interrompida em '" + nome + "' (" + rotulo + "): " + e.getMessage(), e);
            } finally {
                step.cleanup(ctx);
            }
        }
    }

    /**
     * Abre a base de uma loja extra.
     *
     * <p>Mesma URL que o engine monta para a principal — inclusive o {@code charSet=Cp1252},
     * sem o qual o texto legado vem trocado. O Firebird 3 aceita os três plugins de
     * autenticação porque a base pode ter sido criada em qualquer versão do servidor.
     */
    private Connection abrirFirebird(String caminho) throws Exception {
        Class.forName("org.firebirdsql.jdbc.FBDriver");
        String url = "jdbc:firebirdsql://" + ctx.getConfig().getFbHost() + ":"
            + ctx.getConfig().getFbPorta() + "/" + caminho
            + "?charSet=Cp1252&authPlugins=Srp256,Srp,Legacy_Auth&wireCrypt=Enabled";
        Connection c = DriverManager.getConnection(url,
            ctx.getConfig().getFbUsuario(), ctx.getConfig().getFbSenha());
        c.setAutoCommit(true);
        return c;
    }

    /**
     * O banco é mesmo um iMendes?
     *
     * <p>Sem esta conferência, um backup de outro sistema passaria por todos os steps lendo
     * tabela inexistente e o cliente receberia uma migração vazia <b>sem nenhum aviso</b>.
     * Vale para cada banco do pacote: numa migração de duas lojas, basta um arquivo errado
     * para a segunda empresa nascer sem nada.
     */
    private void conferirEstrutura(Connection origem) throws MigracaoException {
        Set<String> tabelas = new HashSet<String>();
        Statement st = null; ResultSet rs = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery("SELECT TRIM(RDB$RELATION_NAME) FROM RDB$RELATIONS"
                + " WHERE RDB$SYSTEM_FLAG = 0");
            while (rs.next()) tabelas.add(rs.getString(1).toUpperCase());
        } catch (Exception e) {
            LOG.warning("[IMENDES] nao consegui listar as tabelas da origem: " + e.getMessage());
            return;   // sem a lista, deixa seguir: o step e' quem falha com o erro real
        } finally {
            if (rs != null) try { rs.close(); } catch (Exception ignored) { }
            if (st != null) try { st.close(); } catch (Exception ignored) { }
        }

        List<String> faltando = new ArrayList<String>();
        for (String t : EXIGIDAS) if (!tabelas.contains(t)) faltando.add(t);
        if (!faltando.isEmpty()) {
            throw new MigracaoException(NOME,
                "Este banco nao parece ser um iMendes: faltam as tabelas " + faltando
                + ". Confira o conteudo do pacote enviado.");
        }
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

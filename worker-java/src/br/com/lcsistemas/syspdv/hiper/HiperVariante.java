package br.com.lcsistemas.syspdv.hiper;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Qual geração do HIPER é este backup — descoberta sondando o schema, não perguntando.
 *
 * <p><b>O problema.</b> Existem duas gerações do HIPER em campo e o mesmo sistema tem de
 * migrar as duas. A antiga quebrava com {@code Invalid column name 'excluido'} logo no
 * ProdutoStep (job 42bc2ae8, 16/09/2026), depois de já ter restaurado 549 MB e migrado
 * seis steps — o operador descobria no fim de um ciclo inteiro.
 *
 * <p><b>A diferença medida</b>, restaurando o backup do cliente e comparando as 14 tabelas
 * que os steps usam contra as 171 colunas reais:
 * <ul>
 *   <li>{@code excluido} — exclusão lógica; <b>não existe</b> em nenhuma das 14 na geração
 *       antiga. Sem a coluna não há o que filtrar: tudo que está lá é válido.</li>
 *   <li>{@code produto.codigo} — <b>não existe</b> na antiga, que só tem
 *       {@code referencia_interna_produto}.</li>
 * </ul>
 * Fora essas duas, os schemas batem: mesmas tabelas, mesmas colunas.
 *
 * <p><b>Por que sondar em vez de duplicar a estratégia.</b> Uma estratégia paralela custaria
 * 13 steps copiados para expressar "não filtre por uma coluna e troque outra" — e toda
 * correção futura do HIPER teria de ser feita em dois lugares, até alguém esquecer um. O
 * projeto já tem o idioma para isto no {@code StepBase} ({@code probeColumns}/{@code colExpr}),
 * criado para "quando o schema de origem varia entre clientes/dumps".
 *
 * <p>A sonda usa {@code SELECT * ... WHERE 1=0}: só metadata, zero linhas, e vale em qualquer
 * banco. Erro na sondagem é tratado como "coluna ausente" — o caminho conservador, porque
 * migrar sem filtrar traz registros a mais (visível e corrigível) enquanto filtrar por uma
 * coluna que não existe derruba o job inteiro.
 */
public final class HiperVariante {

    private static final Logger LOG = Logger.getLogger(HiperVariante.class.getName());

    /** Chave no contexto da migração; os steps leem daqui. */
    public static final String CHAVE = "hiperVariante";

    private final boolean temExcluido;
    private final boolean temCodigoProduto;

    private HiperVariante(boolean temExcluido, boolean temCodigoProduto) {
        this.temExcluido = temExcluido;
        this.temCodigoProduto = temCodigoProduto;
    }

    /** A origem marca exclusão lógica? Geração nova sim, antiga não. */
    public boolean temExcluido() { return temExcluido; }

    /** A origem tem {@code produto.codigo}? Geração nova sim, antiga não. */
    public boolean temCodigoProduto() { return temCodigoProduto; }

    /**
     * Fragmento de filtro por exclusão lógica, já com o conector pedido.
     *
     * <p>Devolve string vazia quando a coluna não existe — assim o SQL é montado de um jeito
     * só e não há dois caminhos para divergir.
     *
     * @param conector {@code "WHERE"} ou {@code "AND"}, conforme a posição na consulta
     * @param prefixo  alias da tabela com ponto ({@code "v."}), ou vazio
     */
    public String filtroExcluido(String conector, String prefixo) {
        if (!temExcluido) return "";
        return " " + conector + " " + prefixo + "excluido = 0 ";
    }

    /**
     * Expressão do código do produto.
     *
     * <p>Na geração antiga cai em {@code referencia_interna_produto}, que é o identificador
     * que o operador conhece naquele sistema. Sem isso o produto entraria sem código e o
     * cliente não reconheceria o próprio cadastro.
     *
     * <p><b>E, se esse campo estiver vazio, vale o {@code id_produto}</b> — MEDIDO no backup
     * do cliente de 16/12/2026 (geração antiga, 4.878 produtos): a
     * {@code referencia_interna_produto} está vazia em <b>7.342 das 7.355 linhas</b>, ou
     * seja, quase todo o cadastro ia para o LC sem código nenhum. O {@code id_produto} é o
     * que a própria tela do Hiper mostra como código do produto (o "4740" do MUCILON no
     * print do Ruan), então é ele o identificador que o operador reconhece.
     *
     * <p>O mesmo COALESCE vale na geração nova: onde {@code produto.codigo} está preenchido
     * nada muda (no backup de jul/2026 estava em 100% dos 12.211), e onde estiver vazio o
     * produto deixa de entrar sem código.
     */
    public String exprCodigoProduto() {
        String preferido = temCodigoProduto
            ? "CAST(p.codigo AS VARCHAR(60))"
            : "CAST(p.referencia_interna_produto AS VARCHAR(60))";
        return "COALESCE(NULLIF(LTRIM(RTRIM(" + preferido + ")), ''), "
             + "CAST(p.id_produto AS VARCHAR(60)))";
    }

    /**
     * Fábrica para teste: monta a variante sem precisar de banco.
     *
     * Existe para o smoke poder fixar as combinações — inclusive a MISTA, que nenhum
     * backup em mãos produz mas que o código precisa tratar sem quebrar.
     */
    static HiperVariante paraTeste(boolean temExcluido, boolean temCodigoProduto) {
        return new HiperVariante(temExcluido, temCodigoProduto);
    }

    /**
     * Sonda a origem uma vez e registra no log do job qual geração encontrou.
     *
     * <p><b>Uma sonda só, em {@code dbo.produto}.</b> O filtro por {@code excluido} também
     * é aplicado a {@code produto_variacao} e {@code saldo_estoque}, mas a coluna é uma
     * decisão de geração, não de tabela: na nova as três têm, na antiga nenhuma das 14 tem.
     * Sondar {@code produto} responde pelas três e evita três consultas para a mesma
     * resposta. Se algum dia aparecer um backup que misture, o {@code descricao()} já avisa
     * — e aí a sonda passa a ser por tabela.
     *
     * <p>O aviso sai em <b>WARNING</b> quando a geração não é a nova: só assim ele chega ao
     * log que o operador lê (o {@code CaptorDeCausas} repassa de WARNING para cima). Ele
     * precisa saber que o código veio de {@code referencia_interna_produto} e que nada foi
     * filtrado por exclusão lógica — isso muda como se confere o resultado. A geração nova
     * é o caminho normal e fica em INFO, no console.
     */
    public static HiperVariante detectar(Connection origem) {
        Set<String> cols = colunas(origem, "dbo.produto");
        boolean excluido = cols.contains("EXCLUIDO");
        boolean codigo   = cols.contains("CODIGO");

        HiperVariante v = new HiperVariante(excluido, codigo);
        String frase = "[HiperVariante] " + v.descricao();
        if (excluido && codigo) LOG.info(frase); else LOG.warning(frase);
        return v;
    }

    /** Frase para o log do job — o operador tem de saber qual geração foi detectada. */
    public String descricao() {
        if (temExcluido && temCodigoProduto) return "geração NOVA (tem excluido e produto.codigo)";
        if (!temExcluido && !temCodigoProduto) {
            return "geração ANTIGA (sem excluido, sem produto.codigo — código vem de referencia_interna_produto)";
        }
        // Combinação inesperada: não é nenhuma das duas conhecidas. Segue adaptado ao que
        // achou, mas registra — é o tipo de coisa que precisa aparecer antes de virar defeito.
        return "geração MISTA — excluido=" + temExcluido + ", produto.codigo=" + temCodigoProduto
             + " (não corresponde a nenhuma geração conhecida; seguindo pelo que foi sondado)";
    }

    /** Nomes de coluna (UPPERCASE) de uma tabela; vazio se não der para ler. */
    private static Set<String> colunas(Connection conn, String tabela) {
        Set<String> out = new LinkedHashSet<String>();
        Statement st = null; ResultSet rs = null;
        try {
            st = conn.createStatement();
            rs = st.executeQuery("SELECT * FROM " + tabela + " WHERE 1=0");
            ResultSetMetaData m = rs.getMetaData();
            for (int i = 1; i <= m.getColumnCount(); i++) out.add(m.getColumnName(i).toUpperCase());
        } catch (SQLException e) {
            LOG.warning("[HiperVariante] não consegui sondar " + tabela + ": " + e.getMessage());
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException ignored) {}
            if (st != null) try { st.close(); } catch (SQLException ignored) {}
        }
        return out;
    }
}

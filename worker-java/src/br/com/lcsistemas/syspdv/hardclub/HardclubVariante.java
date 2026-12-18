package br.com.lcsistemas.syspdv.hardclub;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.logging.Logger;

/**
 * As duas gerações do HARDCLUB, sondadas uma vez no começo da migração.
 *
 * <p>São dois caminhos para o mesmo sistema, e um backup de cliente só tem um deles:
 *
 * <ul>
 *   <li><b>Geração CUMBICA</b> (mercearia, 11 tabelas, medida em 14/12/2026): não tem a
 *       tabela {@code grupos}; o {@code COD_GRUPO} do produto não tem nome em lugar nenhum.
 *       Quem tem nome é o subgrupo ({@code sgrupos}, 48 linhas), e por isso <b>o subgrupo
 *       vira a categoria</b> do LC.</li>
 *   <li><b>Geração TIBURCIO</b> (Neofarma Drogaria, 17 tabelas, medida em 18/12/2026): é o
 *       contrário. {@code grupos} tem 13 nomes de verdade (MEDICAMENTOS, GENERICOS,
 *       PERFUMARIAS…) que cobrem <b>16.929 dos 16.930 produtos</b>, e {@code sgrupos} está
 *       <b>vazia</b> — os 42 {@code COD_SGRUPO} usados no {@code cadprod} não têm nome.
 *       Aqui <b>o grupo vira a categoria</b>.</li>
 * </ul>
 *
 * <p><b>O defeito que isto conserta</b> (relato da loja Tiburcio, 18/12/2026): o
 * {@code CategoriaStep} lia só {@code sgrupos}. Nesta geração ela está vazia, então nenhuma
 * categoria era criada e <b>todo o cadastro caía na categoria PADRAO</b> do LC. Não era um
 * produto ou outro: eram os 16.930.
 *
 * <p>Quando as duas tabelas tiverem nome, o grupo é a categoria e o subgrupo a subcategoria
 * — que é como o LC separa os dois níveis. Nenhum backup em mãos é assim, mas o código trata.
 *
 * <p>O {@code cadprod} também mudou: a geração nova <b>não tem {@code REFERENCIA}</b> e
 * ganhou campos da reforma tributária ({@code ALIQ_IBS}, {@code ALIQ_CBS}, {@code CSOSN},
 * {@code CST_INTERNO}…). Pedir uma coluna que não existe derruba o SELECT inteiro, e com ele
 * o produto — por isso {@link #exprReferencia()}.
 */
public final class HardclubVariante {

    private static final Logger LOG = Logger.getLogger(HardclubVariante.class.getName());

    /** Chave no contexto da migração. */
    public static final String CHAVE = "varianteHardclub";

    /**
     * Nome usado quando a sonda não acha quem tem {@code cadprod}.
     *
     * <p>É o mesmo que o {@code RegistroSistemas} manda o container criar — se os dois
     * saírem de sincronia, o fallback aponta para um banco vazio. Travado em
     * {@code HardclubRegrasTest}.
     */
    public static final String SCHEMA_FALLBACK = "cumbica";

    private final boolean grupoTemNome;
    private final boolean subgrupoTemNome;
    private final boolean temReferencia;
    private final String  schema;

    private HardclubVariante(boolean grupoTemNome, boolean subgrupoTemNome,
                             boolean temReferencia, String schema) {
        this.grupoTemNome    = grupoTemNome;
        this.subgrupoTemNome = subgrupoTemNome;
        this.temReferencia   = temReferencia;
        this.schema          = schema;
    }

    /** O schema em que o dump realmente caiu. */
    public String schema() { return schema; }

    /** A tabela {@code grupos} existe e tem pelo menos um nome preenchido? */
    public boolean grupoTemNome() { return grupoTemNome; }

    /** A tabela {@code sgrupos} tem pelo menos um nome preenchido? */
    public boolean subgrupoTemNome() { return subgrupoTemNome; }

    /** O {@code cadprod} tem a coluna {@code REFERENCIA}? */
    public boolean temReferencia() { return temReferencia; }

    /**
     * Qual coluna do {@code cadprod} decide a CATEGORIA do produto.
     *
     * <p>O grupo quando ele tem nome; senão o subgrupo, que é o caminho da geração CUMBICA.
     */
    public String colunaCategoria() {
        return grupoTemNome ? "COD_GRUPO" : "COD_SGRUPO";
    }

    /**
     * Expressão da referência no SELECT do produto.
     *
     * <p>Devolve uma constante vazia quando a coluna não existe — assim o SELECT continua
     * com a mesma lista de campos e o step não precisa de dois caminhos.
     */
    public String exprReferencia() {
        return temReferencia ? "REFERENCIA" : "'' AS REFERENCIA";
    }

    /**
     * Sonda o banco já restaurado.
     *
     * <p>Resolve o schema pelo catálogo, não por constante: o cabeçalho do dump diz o nome da
     * loja ("cumbica" na primeira, "tiburcio" nesta) e nada garante que ele continue igual —
     * quem nomeia o schema é o {@code GerenciadorMysqlDump}. Procurar quem tem {@code cadprod}
     * funciona nos dois casos e também se o dump trouxer o seu próprio {@code USE}.
     */
    public static HardclubVariante detectar(Connection or) {
        String schema = acharSchema(or);
        boolean grupo = temNome(or, schema, "grupos",  "DES_GRUPO");
        boolean sgrupo = temNome(or, schema, "sgrupos", "DES_SGRUPO");
        boolean ref = temColuna(or, schema, "cadprod", "REFERENCIA");

        HardclubVariante v = new HardclubVariante(grupo, sgrupo, ref, schema);
        LOG.info("[HardclubVariante] schema=" + schema + " · categoria vem de "
            + v.colunaCategoria() + " · cadprod.REFERENCIA=" + (ref ? "sim" : "NAO"));
        if (grupo && sgrupo) {
            LOG.warning("[HardclubVariante] grupos E sgrupos tem nome — a categoria sai do"
                + " GRUPO e o subgrupo se perde. Backup novo: vale mapear o subgrupo para a"
                + " subcategoria do LC antes de entregar.");
        }
        if (!grupo && !sgrupo) {
            LOG.warning("[HardclubVariante] nem grupos nem sgrupos tem nome — todo produto vai"
                + " cair na categoria PADRAO. Confira o backup antes de entregar.");
        }
        return v;
    }

    /** Fábrica para teste: monta a variante sem precisar de banco. */
    public static HardclubVariante paraTeste(boolean grupoTemNome, boolean subgrupoTemNome,
                                             boolean temReferencia) {
        return new HardclubVariante(grupoTemNome, subgrupoTemNome, temReferencia,
                                    SCHEMA_FALLBACK);
    }

    // ── sondas ──────────────────────────────────────────────────────────────

    private static String acharSchema(Connection or) {
        Statement st = null; ResultSet rs = null;
        try {
            st = or.createStatement();
            rs = st.executeQuery(
                "SELECT TABLE_SCHEMA, COUNT(*) AS n FROM INFORMATION_SCHEMA.TABLES "
                + "WHERE UPPER(TABLE_NAME) = 'CADPROD' "
                + "AND UPPER(TABLE_SCHEMA) NOT IN "
                + "('MYSQL','INFORMATION_SCHEMA','PERFORMANCE_SCHEMA','SYS') "
                + "GROUP BY TABLE_SCHEMA ORDER BY n DESC");
            if (rs.next()) return rs.getString(1);
        } catch (SQLException e) {
            LOG.warning("[HardclubVariante] acharSchema: " + e.getMessage());
        } finally { fecha(rs); fecha(st); }
        LOG.warning("[HardclubVariante] nao achei quem tem cadprod — usando '"
            + SCHEMA_FALLBACK + "'.");
        return SCHEMA_FALLBACK;
    }

    private static boolean temColuna(Connection or, String schema, String tabela, String coluna) {
        Statement st = null; ResultSet rs = null;
        try {
            st = or.createStatement();
            rs = st.executeQuery("SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS "
                + "WHERE UPPER(TABLE_SCHEMA) = UPPER('" + schema + "') "
                + "AND UPPER(TABLE_NAME) = UPPER('" + tabela + "') "
                + "AND UPPER(COLUMN_NAME) = UPPER('" + coluna + "')");
            return rs.next() && rs.getInt(1) > 0;
        } catch (SQLException e) {
            LOG.warning("[HardclubVariante] temColuna " + tabela + "." + coluna + ": " + e.getMessage());
            return false;
        } finally { fecha(rs); fecha(st); }
    }

    /** A tabela existe, tem a coluna e tem pelo menos uma linha com texto nela. */
    private static boolean temNome(Connection or, String schema, String tabela, String coluna) {
        if (!temColuna(or, schema, tabela, coluna)) return false;
        Statement st = null; ResultSet rs = null;
        try {
            st = or.createStatement();
            rs = st.executeQuery("SELECT COUNT(*) FROM " + schema + "." + tabela
                + " WHERE " + coluna + " IS NOT NULL AND LENGTH(TRIM(" + coluna + ")) > 0");
            return rs.next() && rs.getInt(1) > 0;
        } catch (SQLException e) {
            LOG.warning("[HardclubVariante] temNome " + tabela + ": " + e.getMessage());
            return false;
        } finally { fecha(rs); fecha(st); }
    }

    private static void fecha(AutoCloseable c) {
        if (c != null) try { c.close(); } catch (Exception ignored) { }
    }
}

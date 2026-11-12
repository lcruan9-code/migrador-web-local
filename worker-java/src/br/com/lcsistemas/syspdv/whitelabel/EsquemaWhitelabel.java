package br.com.lcsistemas.syspdv.whitelabel;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;

/**
 * O que ESTA base white-label tem — descoberto sondando o schema, não assumido pela marca.
 *
 * <p><b>O problema que resolve.</b> Os 27 scripts do padrão {@code cXXXXXX} usam a mesma
 * numeração de tabelas, mas não as mesmas colunas. Medindo os scripts: {@code precoatacado1}
 * aparece em 6 deles, {@code data_promocao} em 8, {@code preco_promocao} em 13,
 * {@code peso_liquido} em 17. O step de produto do ATHENAS fixava essa lista no SELECT — rodar
 * aquele SELECT numa base Mastersys quebraria em "Column unknown" antes da primeira linha.
 *
 * <p>Aqui as colunas entram na consulta por <b>projeção adaptativa</b>: cada campo vira
 * {@code coluna AS apelido} quando existe, e {@code CAST(NULL AS tipo) AS apelido} quando não
 * existe. O código que lê o ResultSet é sempre o mesmo, lê sempre pelo apelido, e uma coluna
 * ausente chega como nulo — que os steps já sabem tratar. Sem ramo por marca.
 *
 * <p>O CAST não é enfeite: em Firebird um {@code NULL} solto na lista do SELECT não tem tipo
 * definido e o driver recusa. É o mesmo motivo do {@code CAST(NULL AS DATE)} que já existia no
 * step de contas a pagar do ATHENAS.
 *
 * <p>Sondagem por {@code SELECT * ... WHERE 1=0}: só metadata, zero linhas, vale em qualquer
 * banco. Tabela que não responde é tratada como ausente — e o step correspondente é pulado com
 * a razão no log, em vez de derrubar a migração inteira.
 */
public final class EsquemaWhitelabel {

    private static final Logger LOG = Logger.getLogger(EsquemaWhitelabel.class.getName());

    /** Chave no contexto da migração; os steps leem daqui. */
    public static final String CHAVE = "esquemaWhitelabel";

    // Tabelas do padrão. A numeração é a mesma nas 27 marcas — conferida script a script.
    public static final String T_CLIENTE    = "C000007";
    public static final String T_FORNECEDOR = "C000009";
    public static final String T_GRUPO      = "C000017";
    public static final String T_SUBGRUPO   = "C000018";
    public static final String T_MARCA      = "C000019";
    public static final String T_PRODUTO    = "C000025";
    public static final String T_PAGAR      = "C000046";
    public static final String T_RECEBER    = "C000049";
    public static final String T_ESTOQUE    = "C000100";

    private static final String[] TODAS = {
        T_CLIENTE, T_FORNECEDOR, T_GRUPO, T_SUBGRUPO, T_MARCA,
        T_PRODUTO, T_PAGAR, T_RECEBER, T_ESTOQUE
    };

    private final Map<String, Set<String>> colunas = new LinkedHashMap<String, Set<String>>();
    /** Por tabela: NOME_EM_MAIUSCULA → grafia exata que o banco guardou. */
    private final Map<String, Map<String, String>> grafias = new LinkedHashMap<String, Map<String, String>>();
    private final String marca;

    /**
     * Esta origem exige identificador entre aspas?
     *
     * <p>Em Firebird o identificador criado sem aspas vira MAIÚSCULA e é encontrado sem aspas —
     * é o caso das 28 marcas que chegam em {@code .FDB}. Já o R3 Software / R3 Nucleo roda o
     * MESMO padrão {@code cXXXXXX} num <b>PostgreSQL</b> (medido 11/11/2026: base
     * {@code C3_NUCLEO}, servidor 8.4.22), e lá o DDL veio com aspas: a tabela se chama
     * literalmente {@code "C000025"} e a coluna {@code "CODIGO"}. Sem aspas o Postgres rebaixa
     * para minúscula e responde <i>relation "c000025" does not exist</i> — a sondagem acharia
     * que a base inteira está vazia e a migração sairia com zero linhas, sem erro visível.
     *
     * <p>Por isso o modo é <b>descoberto</b>, não configurado: tenta sem aspas (o que sempre
     * valeu) e só adota as aspas se a origem recusar. Base Postgres com nome em minúscula
     * responde ao primeiro teste e continua no caminho antigo.
     */
    private boolean comAspas;

    private EsquemaWhitelabel(String marca) { this.marca = marca; }

    /** Sonda a origem uma vez. Nunca lança: tabela ilegível conta como ausente. */
    public static EsquemaWhitelabel sondar(Connection origem, String marca) {
        EsquemaWhitelabel e = new EsquemaWhitelabel(marca);
        e.comAspas = precisaDeAspas(origem);
        if (e.comAspas) LOG.info("[Whitelabel] origem exige identificador entre aspas (padrão PostgreSQL com DDL citado).");
        for (String t : TODAS) e.ler(origem, t);
        String frase = "[Whitelabel] " + e.descricao();
        if (e.incompleto()) LOG.warning(frase); else LOG.info(frase);
        return e;
    }

    /**
     * Monta um esquema fixo, sem banco — existe para o smoke poder fixar as combinações de
     * colunas que as bases reais produzem, inclusive as que nenhum backup em mãos tem.
     */
    public static EsquemaWhitelabel paraTeste(Map<String, Set<String>> mapa) {
        return paraTeste(mapa, false);
    }

    /** Idem, podendo fixar o modo com aspas (o do R3 Software em PostgreSQL). */
    public static EsquemaWhitelabel paraTeste(Map<String, Set<String>> mapa, boolean comAspas) {
        EsquemaWhitelabel e = new EsquemaWhitelabel("teste");
        e.comAspas = comAspas;
        for (String t : TODAS) {
            Set<String> c = mapa.get(t);
            Set<String> up = new LinkedHashSet<String>();
            Map<String, String> g = new LinkedHashMap<String, String>();
            if (c != null) for (String x : c) {
                up.add(x.toUpperCase());
                g.put(x.toUpperCase(), comAspas ? x.toUpperCase() : x);
            }
            e.colunas.put(t, up);
            e.grafias.put(t, g);
        }
        return e;
    }

    public String marca() { return marca; }

    /** A tabela existe e foi possível ler suas colunas? */
    public boolean temTabela(String tabela) {
        Set<String> c = colunas.get(tabela);
        return c != null && !c.isEmpty();
    }

    /** A tabela tem esta coluna? */
    public boolean tem(String tabela, String coluna) {
        Set<String> c = colunas.get(tabela);
        return c != null && coluna != null && c.contains(coluna.toUpperCase());
    }

    /**
     * Primeiro candidato que existe na tabela, <b>pronto para entrar no SQL</b>; null se
     * nenhum existir. Sem aspas sai em minúsculas (como sempre saiu); com aspas sai na grafia
     * exata que o banco guardou, entre aspas.
     */
    public String qual(String tabela, String... candidatos) {
        for (String c : candidatos) if (tem(tabela, c)) return coluna(tabela, c);
        return null;
    }

    /**
     * O nome da tabela pronto para o {@code FROM}. Todo step passa por aqui em vez de usar a
     * constante {@code T_*} direto — é o único ponto que sabe se esta origem quer aspas.
     */
    public String tabela(String t) {
        return comAspas ? "\"" + t.toUpperCase() + "\"" : t;
    }

    /** Uma coluna conhecida, pronta para o SQL; null quando a tabela não a tem. */
    public String coluna(String tabela, String nome) {
        if (!tem(tabela, nome)) return null;
        if (!comAspas) return nome.toLowerCase();
        Map<String, String> g = grafias.get(tabela);
        String real = g != null ? g.get(nome.toUpperCase()) : null;
        return "\"" + (real != null ? real : nome.toUpperCase()) + "\"";
    }

    // ── Projeção adaptativa ──────────────────────────────────────────────────
    // Devolvem sempre "algo AS apelido", para o step ler pelo apelido e nunca precisar saber
    // qual candidato venceu.

    /** Campo de texto; ausente vira NULL tipado (o step lê "" via sCol). */
    public String texto(String tabela, String apelido, String... candidatos) {
        return projetar(tabela, apelido, "VARCHAR(1)", candidatos);
    }

    /** Campo numérico; ausente vira NULL tipado (o step lê 0 via getDouble). */
    public String numero(String tabela, String apelido, String... candidatos) {
        return projetar(tabela, apelido, "DOUBLE PRECISION", candidatos);
    }

    /** Campo de data; ausente vira NULL tipado (o step lê null via safeGetDate). */
    public String data(String tabela, String apelido, String... candidatos) {
        return projetar(tabela, apelido, "DATE", candidatos);
    }

    private String projetar(String tabela, String apelido, String tipo, String... candidatos) {
        String achado = qual(tabela, candidatos);
        return (achado != null ? achado : "CAST(NULL AS " + tipo + ")") + " AS " + apelido;
    }

    /** Junta as projeções numa lista de SELECT. */
    public static String lista(String... projecoes) {
        StringBuilder sb = new StringBuilder();
        for (String p : projecoes) {
            if (sb.length() > 0) sb.append(", ");
            sb.append(p);
        }
        return sb.toString();
    }

    /**
     * Frase para o log do job: o operador precisa saber o que a base tinha, porque é isso que
     * explica um step com ins=0. Sai em WARNING quando alguma tabela do padrão falta — é o
     * único nível que o CaptorDeCausas repassa ao log que ele lê.
     */
    public String descricao() {
        List<String> tem = new ArrayList<String>();
        List<String> falta = new ArrayList<String>();
        for (String t : TODAS) {
            if (temTabela(t)) tem.add(t); else falta.add(t);
        }
        StringBuilder sb = new StringBuilder();
        sb.append(marca).append(" — tabelas encontradas: ").append(tem.isEmpty() ? "NENHUMA" : juntar(tem));
        if (!falta.isEmpty()) sb.append("; ausentes nesta base: ").append(juntar(falta));
        return sb.toString();
    }

    /** true quando alguma tabela do padrão faltou — decide o nível do log. */
    public boolean incompleto() {
        for (String t : TODAS) if (!temTabela(t)) return true;
        return false;
    }

    private static String juntar(List<String> v) {
        StringBuilder sb = new StringBuilder();
        for (String s : v) {
            if (sb.length() > 0) sb.append(", ");
            sb.append(s);
        }
        return sb.toString();
    }

    private void ler(Connection conn, String tabela) {
        Set<String> out = new LinkedHashSet<String>();
        Map<String, String> grafia = new LinkedHashMap<String, String>();
        Statement st = null;
        ResultSet rs = null;
        try {
            st = conn.createStatement();
            rs = st.executeQuery("SELECT * FROM " + tabela(tabela) + " WHERE 1=0");
            ResultSetMetaData m = rs.getMetaData();
            for (int i = 1; i <= m.getColumnCount(); i++) {
                String nome = m.getColumnName(i);
                out.add(nome.toUpperCase());
                grafia.put(nome.toUpperCase(), nome);
            }
        } catch (SQLException e) {
            // Ausente é o caso normal aqui (o cliente não tem aquele módulo), não uma falha:
            // quem decide o que fazer com isso é o step, que sabe se consegue seguir sem.
            LOG.fine("[Whitelabel] " + tabela + " indisponível: " + e.getMessage());
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException ignored) {}
            if (st != null) try { st.close(); } catch (SQLException ignored) {}
        }
        colunas.put(tabela, out);
        grafias.put(tabela, grafia);
    }

    /**
     * Esta origem só responde com o identificador entre aspas?
     *
     * <p>Pergunta na ordem que não muda o que já funciona: varre as nove tabelas sem aspas e,
     * se <b>nenhuma</b> responder, tenta de novo com aspas. Se a segunda rodada achar alguma,
     * é uma base como a do R3 Software (PostgreSQL com DDL citado em maiúscula). Se nenhuma
     * das duas achar nada, devolve false e a descrição no log sai com "NENHUMA" — o mesmo
     * recado de antes, e o operador vê que o backup não é desse padrão.
     */
    private static boolean precisaDeAspas(Connection conn) {
        if (algumaResponde(conn, false)) return false;
        return algumaResponde(conn, true);
    }

    private static boolean algumaResponde(Connection conn, boolean comAspas) {
        for (String t : TODAS) {
            String ident = comAspas ? "\"" + t + "\"" : t;
            Statement st = null;
            ResultSet rs = null;
            try {
                st = conn.createStatement();
                rs = st.executeQuery("SELECT * FROM " + ident + " WHERE 1=0");
                return true;
            } catch (SQLException ignored) {
                // tabela ausente nesta base — segue para a próxima
            } finally {
                if (rs != null) try { rs.close(); } catch (SQLException ignored) {}
                if (st != null) try { st.close(); } catch (SQLException ignored) {}
            }
        }
        return false;
    }
}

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
    private final String marca;

    private EsquemaWhitelabel(String marca) { this.marca = marca; }

    /** Sonda a origem uma vez. Nunca lança: tabela ilegível conta como ausente. */
    public static EsquemaWhitelabel sondar(Connection origem, String marca) {
        EsquemaWhitelabel e = new EsquemaWhitelabel(marca);
        for (String t : TODAS) e.colunas.put(t, ler(origem, t));
        String frase = "[Whitelabel] " + e.descricao();
        if (e.incompleto()) LOG.warning(frase); else LOG.info(frase);
        return e;
    }

    /**
     * Monta um esquema fixo, sem banco — existe para o smoke poder fixar as combinações de
     * colunas que as bases reais produzem, inclusive as que nenhum backup em mãos tem.
     */
    public static EsquemaWhitelabel paraTeste(Map<String, Set<String>> mapa) {
        EsquemaWhitelabel e = new EsquemaWhitelabel("teste");
        for (String t : TODAS) {
            Set<String> c = mapa.get(t);
            Set<String> up = new LinkedHashSet<String>();
            if (c != null) for (String x : c) up.add(x.toUpperCase());
            e.colunas.put(t, up);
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

    /** Primeiro candidato que existe na tabela, em minúsculas; null se nenhum existir. */
    public String qual(String tabela, String... candidatos) {
        for (String c : candidatos) if (tem(tabela, c)) return c.toLowerCase();
        return null;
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

    private static Set<String> ler(Connection conn, String tabela) {
        Set<String> out = new LinkedHashSet<String>();
        Statement st = null;
        ResultSet rs = null;
        try {
            st = conn.createStatement();
            rs = st.executeQuery("SELECT * FROM " + tabela + " WHERE 1=0");
            ResultSetMetaData m = rs.getMetaData();
            for (int i = 1; i <= m.getColumnCount(); i++) out.add(m.getColumnName(i).toUpperCase());
        } catch (SQLException e) {
            // Ausente é o caso normal aqui (o cliente não tem aquele módulo), não uma falha:
            // quem decide o que fazer com isso é o step, que sabe se consegue seguir sem.
            LOG.fine("[Whitelabel] " + tabela + " indisponível: " + e.getMessage());
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException ignored) {}
            if (st != null) try { st.close(); } catch (SQLException ignored) {}
        }
        return out;
    }
}

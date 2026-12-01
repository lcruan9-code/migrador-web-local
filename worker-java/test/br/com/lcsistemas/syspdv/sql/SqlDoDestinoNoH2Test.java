package br.com.lcsistemas.syspdv.sql;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * TESTE DE GUARDA — todo SQL que o worker manda para o DESTINO é aceito pelo H2.
 *
 * <p><b>Por que ele existe.</b> O destino real do worker é um H2 em modo MySQL, mas o SQL foi
 * escrito ao longo dos anos pensando em MySQL. Quando uma função ou sintaxe só existe lá, o
 * comando morre — e, como quase todos saem por {@code execIgnore}, morre <b>em silêncio</b>.
 * Três casos chegaram ao cliente antes deste teste existir:
 *
 * <ul>
 *   <li>{@code TIME(NOW())} no INSERT da {@code ajusteestoque}: deixou essa tabela e a
 *       {@code estoque} VAZIAS em todas as migrações, e só a {@code estoquesaldo} chegou ao
 *       cliente;</li>
 *   <li>{@code CHAR(13,10)} no realocador de GTIN, que nunca realocou nada;</li>
 *   <li>{@code IF(SUBSTRING_INDEX(...))} na marcação de produto pesável, que nunca rodou.</li>
 * </ul>
 *
 * <p>O {@link DefeitoSql} faz a falha aparecer <b>quando acontece</b>; este teste faz ela não
 * chegar lá — pega antes do commit.
 *
 * <p><b>Como funciona.</b> Lê os fontes, junta os literais de cada expressão Java que começa
 * com uma palavra de SQL, fica só com os que mencionam {@code lc_sistemas} (o destino) e pede
 * ao H2 que PREPARE cada um. Preparar valida gramática e funções sem executar nada.
 *
 * <p><b>Só falha por DIALETO.</b> Erro de semântica — tabela ou coluna que não existe — é
 * ignorado de propósito: o extrator substitui as variáveis Java por valores neutros, então um
 * nome de coluna inventado é esperado e não diz nada sobre o SQL de verdade. O que não se pode
 * ignorar é função inexistente, erro de sintaxe e tipo desconhecido, que são sempre defeito.
 *
 * <p><b>Limites, para quem for mexer:</b> o extrator não resolve constantes Java (elas viram um
 * valor neutro) e não entende SQL montado por {@code StringBuilder} em laço. Ele cobre o
 * formato que esta base usa — concatenação de literais com {@code +} — e isso dá mais de 3.500
 * comandos. Se um SQL novo não for alcançado, o teste não o protege: a defesa dele continua
 * sendo o {@link DefeitoSql} em tempo de migração.
 */
class SqlDoDestinoNoH2Test {

    /** Palavras que começam um SQL. */
    private static final String[] INICIO = { "UPDATE ", "INSERT ", "DELETE ", "ALTER ", "SELECT " };

    /** Os códigos do H2 que são sempre defeito nosso — os mesmos do {@link DefeitoSql}. */
    private static final int H2_FUNCAO_INEXISTENTE = 90022;
    private static final int H2_SINTAXE            = 42001;
    private static final int H2_SINTAXE_GERAL      = 42000;
    private static final int H2_TIPO_DESCONHECIDO  = 50004;

    private static Connection destino;
    private static Path raizDosFontes;

    @BeforeAll
    static void montar() throws Exception {
        raizDosFontes = Paths.get("src");
        Assumptions.assumeTrue(Files.isDirectory(raizDosFontes),
            "fontes nao encontrados a partir de " + Paths.get(".").toAbsolutePath()
            + " — rode o teste pela raiz do worker-java");

        Class.forName("org.h2.Driver");
        destino = DriverManager.getConnection(
            "jdbc:h2:mem:guardasql;MODE=MySQL;DATABASE_TO_UPPER=FALSE;CASE_INSENSITIVE_IDENTIFIERS=TRUE",
            "sa", "");
        destino.createStatement().execute("CREATE SCHEMA IF NOT EXISTS lc_sistemas");
        destino.createStatement().execute("SET SCHEMA lc_sistemas");
        destino.createStatement().execute("SET REFERENTIAL_INTEGRITY FALSE");
        SqlFileRunner.runFromResource(destino,
            "/br/com/lcsistemas/syspdv/resource/banco_novo.sql",
            new SqlFileRunner.LogCallback() { @Override public void log(String m) { } });
    }

    @AfterAll
    static void fechar() throws Exception {
        if (destino != null) destino.close();
    }

    @Test
    void todoSqlDeDestinoEhAceitoPeloH2() throws Exception {
        Map<String, String> recusados = new LinkedHashMap<String, String>();
        int analisados = 0;

        try (Stream<Path> arquivos = Files.walk(raizDosFontes)) {
            for (Path p : (Iterable<Path>) arquivos
                    .filter(x -> x.toString().endsWith(".java"))::iterator) {
                String fonte = new String(Files.readAllBytes(p), StandardCharsets.UTF_8);
                for (String sql : extrair(fonte)) {
                    if (!sql.toLowerCase().contains("lc_sistemas")) continue;  // nao e' destino
                    analisados++;
                    String erro = dialetoRecusado(sql);
                    if (erro != null) {
                        recusados.put(p.getFileName() + " :: " + resumo(sql), erro);
                    }
                }
            }
        }

        assertTrue(analisados > 2000,
            "o extrator achou so' " + analisados + " comandos de destino; antes achava mais de"
            + " 3.500. Alguma coisa mudou no formato do codigo e o teste parou de enxergar o"
            + " que deveria proteger.");

        if (!recusados.isEmpty()) {
            StringBuilder msg = new StringBuilder();
            msg.append(recusados.size()).append(" comando(s) SQL que o destino H2 NAO aceita.")
               .append(" Eles morreriam em silencio na migracao (quase todos saem por")
               .append(" execIgnore). Troque por sintaxe que funcione em H2 e MySQL:\n");
            for (Map.Entry<String, String> e : recusados.entrySet()) {
                msg.append("\n  [").append(e.getValue()).append("] ").append(e.getKey());
            }
            org.junit.jupiter.api.Assertions.fail(msg.toString());
        }
    }

    /** null = o H2 aceitou, ou recusou por motivo que não é dialeto. */
    private static String dialetoRecusado(String sql) {
        PreparedStatement ps = null;
        try {
            ps = destino.prepareStatement(sql);
            return null;
        } catch (SQLException e) {
            int c = e.getErrorCode();
            if (c == H2_FUNCAO_INEXISTENTE) return "FUNCAO INEXISTENTE";
            if (c == H2_SINTAXE || c == H2_SINTAXE_GERAL) return "SINTAXE";
            if (c == H2_TIPO_DESCONHECIDO) return "TIPO DESCONHECIDO";
            return null;   // semantica (tabela/coluna) — esperado, ver o javadoc da classe
        } catch (Exception e) {
            return null;
        } finally {
            if (ps != null) try { ps.close(); } catch (Exception ignored) { }
        }
    }

    // =========================================================================
    //  Extrator: junta os literais de uma expressao Java que forma um SQL
    // =========================================================================

    static List<String> extrair(String fonte) {
        List<String> out = new ArrayList<String>();
        int i = 0;
        while (i < fonte.length()) {
            int ini = fonte.indexOf('"', i);
            if (ini < 0) break;
            int fim = fimDoLiteral(fonte, ini);
            if (fim < 0) { i = ini + 1; continue; }
            String primeiro = fonte.substring(ini + 1, fim);
            if (!comecaComSql(primeiro)) { i = fim + 1; continue; }

            StringBuilder sb = new StringBuilder(desescapar(primeiro));
            int j = fim + 1;
            while (j < fonte.length()) {
                int k = pularBrancoEComentario(fonte, j);
                if (k >= fonte.length() || fonte.charAt(k) != '+') break;
                k = pularBrancoEComentario(fonte, k + 1);
                if (k < fonte.length() && fonte.charAt(k) == '"') {
                    int f2 = fimDoLiteral(fonte, k);
                    if (f2 < 0) break;
                    sb.append(desescapar(fonte.substring(k + 1, f2)));
                    j = f2 + 1;
                } else {
                    int f2 = fimDaExpressao(fonte, k);
                    sb.append(substitutoPara(sb));
                    j = f2;
                    if (j < fonte.length() && fonte.charAt(j) == '+') continue;
                    break;
                }
            }
            out.add(sb.toString());
            i = Math.max(j, fim + 1);
        }
        return out;
    }

    /**
     * O que entra no lugar de uma variável Java.
     *
     * <p>O teste é de dialeto, então o valor não precisa fazer sentido — mas precisa caber na
     * GRAMÁTICA, senão o próprio substituto vira erro de sintaxe e esconde o defeito de
     * verdade. Foi o que aconteceu com {@code ALTER TABLE lc_sistemas.1}, que não é
     * identificador válido.
     */
    private static String substitutoPara(StringBuilder ate) {
        int n = ate.length();
        char ultimo = n > 0 ? ate.charAt(n - 1) : ' ';
        if (ultimo == '\'') return "x";
        if (ultimo == '.')  return "produto";
        // Logo depois de um parêntese aberto vem lista de colunas ou de valores — nos dois
        // casos um identificador serve, e um número não: `INSERT INTO produto(1)` é erro de
        // sintaxe, e o falso positivo esconderia o defeito de verdade.
        if (ultimo == '(')  return "id";
        String fim = ate.substring(Math.max(0, n - 14)).toUpperCase();
        if (fim.endsWith("TABLE ") || fim.endsWith("INTO ") || fim.endsWith("FROM ")
            || fim.endsWith("UPDATE ") || fim.endsWith("JOIN ")) return "produto";
        return "1";
    }

    /**
     * Anda para a frente pulando espaço em branco <b>e comentários Java</b>.
     *
     * <p>Sem isto, um {@code //} explicando o SQL no meio da concatenação cortava o comando ao
     * meio, e o pedaço truncado virava "erro de sintaxe" — ruído que escondia o defeito real.
     * Nesta base é comum comentar a lista de interrogações de um INSERT longo.
     */
    private static int pularBrancoEComentario(String s, int i) {
        while (i < s.length()) {
            char ch = s.charAt(i);
            if (Character.isWhitespace(ch)) { i++; continue; }
            if (ch == '/' && i + 1 < s.length()) {
                char p = s.charAt(i + 1);
                if (p == '/') {
                    int q = s.indexOf('\n', i);
                    if (q < 0) return s.length();
                    i = q + 1;
                    continue;
                }
                if (p == '*') {
                    int q = s.indexOf("*/", i + 2);
                    if (q < 0) return s.length();
                    i = q + 2;
                    continue;
                }
            }
            break;
        }
        return i;
    }

    /** Fim de uma subexpressão Java (até o próximo +, vírgula ou ; fora de parênteses). */
    private static int fimDaExpressao(String s, int i) {
        int nivel = 0;
        while (i < s.length()) {
            char ch = s.charAt(i);
            if (ch == '(') nivel++;
            else if (ch == ')') { if (nivel == 0) break; nivel--; }
            else if ((ch == '+' || ch == ',' || ch == ';') && nivel == 0) break;
            i++;
        }
        return i;
    }

    private static boolean comecaComSql(String lit) {
        String t = lit.trim().toUpperCase();
        for (String p : INICIO) if (t.startsWith(p)) return true;
        return false;
    }

    private static int fimDoLiteral(String s, int aspaInicial) {
        for (int i = aspaInicial + 1; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch == '\\') { i++; continue; }
            if (ch == '"')  return i;
            if (ch == '\n') return -1;
        }
        return -1;
    }

    private static String desescapar(String s) {
        return s.replace("\\\"", "\"").replace("\\n", " ")
                .replace("\\t", " ").replace("\\\\", "\\");
    }

    private static String resumo(String sql) {
        String s = sql.replaceAll("\\s+", " ").trim();
        return s.length() <= 150 ? s : s.substring(0, 150) + "...";
    }
}

package br.com.lcsistemas.syspdv.sql;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.logging.Logger;
import java.util.regex.Pattern;

/**
 * Utilitário para executar scripts SQL pesados (como o banco_novo.sql).
 * Suporta múltiplas instruções separadas por ponto-e-vírgula.
 */
public class SqlFileRunner {

    private static final Logger LOG = Logger.getLogger(SqlFileRunner.class.getName());

    /** Callback opcional para redirecionar logs de erro para a UI. */
    public interface LogCallback {
        void log(String msg);
    }

    // Remove atributos MySQL-específicos incompatíveis com H2 2.x
    private static final Pattern P_DOUBLE  = Pattern.compile("(?i)\\bdouble\\(\\d+,\\d+\\)");
    private static final Pattern P_FLOAT   = Pattern.compile("(?i)\\bfloat\\(\\d+,\\d+\\)");
    private static final Pattern P_INT_W   = Pattern.compile("(?i)\\b(tinyint|smallint|mediumint|int|bigint)\\(\\d+\\)");
    private static final Pattern P_CHARSET = Pattern.compile("(?i)\\s*(DEFAULT\\s+)?CHARSET\\s*=\\s*\\w+");
    private static final Pattern P_COLLATE = Pattern.compile("(?i)\\s*COLLATE\\s*=?\\s*\\w+");
    private static final Pattern P_ENGINE  = Pattern.compile("(?i)\\s*ENGINE\\s*=\\s*\\w+");
    private static final Pattern P_ROW_FMT = Pattern.compile("(?i)\\s*ROW_FORMAT\\s*=\\s*\\w+");
    private static final Pattern P_COMMENT  = Pattern.compile("(?i)\\s*COMMENT\\s*=\\s*'[^']*'");
    // AUTO_INCREMENT=N como opção de tabela (≠ coluna): remover pois H2 2.x não suporta
    private static final Pattern P_AI_SEED  = Pattern.compile("(?i)\\bAUTO_INCREMENT\\s*=\\s*\\d+");
    // CHARACTER SET em coluna (ex: varchar(30) CHARACTER SET utf8)
    private static final Pattern P_CHAR_SET = Pattern.compile("(?i)\\s*CHARACTER\\s+SET\\s+\\w+");
    // UNSIGNED / ZEROFILL em tipos numéricos
    private static final Pattern P_UNSIGNED  = Pattern.compile("(?i)\\b(UNSIGNED|ZEROFILL)\\b");
    // Tipos de texto MySQL não suportados no H2 2.x → CLOB / VARCHAR
    private static final Pattern P_LONGTEXT  = Pattern.compile("(?i)\\b(longtext|mediumtext)\\b");
    private static final Pattern P_TINYTEXT  = Pattern.compile("(?i)\\btinytext\\b");
    private static final Pattern P_LONGBLOB  = Pattern.compile("(?i)\\b(longblob|mediumblob)\\b");
    // MySQL aceita um literal datetime completo ("YYYY-MM-DD 00:00:00") em coluna DATE
    // (trunca a hora silenciosamente); H2 é estrito e rejeita com "Cannot parse DATE constant".
    // Visto na amostra: cliente.<data> e ncm.vigenciainicio/vigenciafim recebendo literais
    // "2019-09-25 00:00:00" / "2022-03-20 00:00:00" vindos do dump. Como o horário é sempre
    // meia-noite (00:00:00), remover o sufixo é seguro tanto para colunas DATE (elimina o erro)
    // quanto para colunas DATETIME/TIMESTAMP genuínas (H2 aceita 'YYYY-MM-DD' e assume
    // 00:00:00 por padrão, então o valor final é idêntico).
    private static final Pattern P_DATETIME_MIDNIGHT = Pattern.compile("(\\d{4}-\\d{2}-\\d{2}) 00:00:00");

    static String h2ify(String sql) {
        // mysqldump escapa strings com barra invertida (barra-aspassimples, \n, barra-barra,
        // ...); H2 só entende aspas duplicadas ('') como escape de aspas dentro de string,
        // então uma aspas simples escapada com barra invertida e não convertida fecha a
        // string literal cedo e desalinha o parser pro resto da instrução inteira. Ex real
        // (amostra PRODO Super Car, tabela produto): valor "BOMBA D\'AGUA" quebrava o parser
        // ~400KB depois, perto do fim do INSERT (erro de sintaxe reportado no fim do
        // statement, não no ponto real do problema). Desescapa ANTES de qualquer outra
        // transformação.
        sql = unescapeMysqlBackslashes(sql);
        // Backtick → aspas duplas: H2 2.x pode ter regressão com backtick em certos contextos
        sql = sql.replace('`', '"');
        sql = P_DOUBLE.matcher(sql).replaceAll("double");
        sql = P_FLOAT.matcher(sql).replaceAll("float");
        sql = P_INT_W.matcher(sql).replaceAll("$1");
        sql = P_LONGTEXT.matcher(sql).replaceAll("clob");
        sql = P_TINYTEXT.matcher(sql).replaceAll("varchar(255)");
        sql = P_LONGBLOB.matcher(sql).replaceAll("blob");
        sql = P_ENGINE.matcher(sql).replaceAll("");
        sql = P_AI_SEED.matcher(sql).replaceAll("");
        sql = P_CHARSET.matcher(sql).replaceAll("");
        sql = P_CHAR_SET.matcher(sql).replaceAll("");
        sql = P_COLLATE.matcher(sql).replaceAll("");
        sql = P_UNSIGNED.matcher(sql).replaceAll("");
        sql = P_ROW_FMT.matcher(sql).replaceAll("");
        sql = P_COMMENT.matcher(sql).replaceAll("");
        sql = P_DATETIME_MIDNIGHT.matcher(sql).replaceAll("$1");
        return sql.trim();
    }

    // Placeholder improvável nos dumps: caractere de controle ASCII 0x01 (SOH), usado para
    // isolar uma barra invertida literal (dupla no dump) antes de tratar \n / \r / \t / etc.
    private static final String BACKSLASH_PLACEHOLDER = String.valueOf((char) 1);

    /** Desescapa sequências de barra invertida do mysqldump (barra dupla, barra+aspas simples,
     *  barra+aspas duplas, \n, \r, \t, \0, \Z) para os literais reais que o parser SQL padrão
     *  (H2) espera dentro de strings delimitadas por aspas simples.
     *  Ordem importa: a barra dupla (barra invertida literal no dado original) precisa virar
     *  um placeholder ANTES de processar \n etc., senão uma sequência de barra literal seguida
     *  da letra "n" (sem ser escape de newline) seria confundida com o escape de newline depois
     *  que a primeira barra já tivesse sido consumida pela etapa anterior. */
    static String unescapeMysqlBackslashes(String sql) {
        if (sql.indexOf('\\') < 0) return sql; // fast path: maioria das instruções não tem barra
        sql = sql.replace("\\\\", BACKSLASH_PLACEHOLDER);
        sql = sql.replace("\\'", "''");
        sql = sql.replace("\\\"", "\"");
        sql = sql.replace("\\n", "\n");
        sql = sql.replace("\\r", "\r");
        sql = sql.replace("\\t", "\t");
        sql = sql.replace("\\0", " ");
        sql = sql.replace("\\Z", "");
        sql = sql.replace(BACKSLASH_PLACEHOLDER, "\\");
        return sql;
    }

    /**
     * Executa o script SQL contido em um InputStream.
     *
     * <p>Tratamento de comentários:
     * <ul>
     *   <li>{@code -- ...} e {@code #...} → ignorados como comentário de linha.</li>
     *   <li>{@code /* ... *\/} (bloco real) → ignorados.</li>
     *   <li>{@code /*! ... *\/;} (conditional comments MySQL, single-line) → tratados como
     *       skip igual a USE/SET@: não bloqueiam o acumulador {@code sb}.</li>
     * </ul>
     *
     * @param logCallback callback opcional para redirecionar logs para a UI (pode ser null)
     */
    public static void run(Connection conn, InputStream is, LogCallback logCallback) throws IOException, SQLException {
        int executados = 0, erros = 0, ignorados = 0;
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            String line;

            while ((line = reader.readLine()) != null) {
                String trimmed = line.trim();

                // Linhas vazias: ignorar sem afetar o buffer
                if (trimmed.isEmpty()) continue;

                // Comentários de linha (-- e #): ignorar
                if (trimmed.startsWith("--") || trimmed.startsWith("#")) continue;

                // Conditional comments MySQL (/*!...*/): single-line → tratar como skip
                // Ex: /*!40000 ALTER TABLE `x` DISABLE KEYS */;
                // Eles NÃO devem entrar no buffer sb; são pulados e contados como ignorados.
                if (trimmed.startsWith("/*!")) {
                    ignorados++;
                    continue;
                }

                // Comentários de bloco reais (/*...*/): ignorar
                if (trimmed.startsWith("/*")) continue;

                sb.append(line).append("\n");

                // Verifica se a instrução termina em ;
                if (trimmed.endsWith(";")) {
                    String sql = sb.toString().trim();
                    // Remove trailing ;
                    if (sql.endsWith(";")) sql = sql.substring(0, sql.length() - 1).trim();
                    if (!sql.isEmpty()) {
                        // Verifica apenas o prefixo para evitar replaceAll em strings de 62KB+
                        String sqlHead = sql.substring(0, Math.min(120, sql.length()))
                            .toUpperCase().replaceAll("\\s+", " ").trim();
                        String sqlHead200 = sql.substring(0, Math.min(200, sql.length())).toUpperCase();
                        // Ignora comandos MySQL que H2 não suporta ou que conflitam com o schema já configurado
                        boolean skip = sqlHead.startsWith("USE ")
                            || sqlHead.startsWith("CREATE DATABASE")
                            || sqlHead.startsWith("DROP DATABASE")
                            || sqlHead.startsWith("SET NAMES")
                            || sqlHead.startsWith("SET @")
                            || sqlHead.startsWith("SET @@")
                            || sqlHead.startsWith("LOCK TABLES")
                            || sqlHead.startsWith("UNLOCK TABLES")
                            // H2 2.x não suporta ALTER TABLE ... DISABLE/ENABLE KEYS
                            || sqlHead200.contains("DISABLE KEYS")
                            || sqlHead200.contains("ENABLE KEYS");
                        if (skip) {
                            ignorados++;
                        } else {
                            try (Statement st = conn.createStatement()) {
                                st.execute(h2ify(sql));
                                executados++;
                                // Log de progresso a cada 50 statements executados
                                if (logCallback != null && executados % 50 == 0) {
                                    logCallback.log("[Bootstrap] ... " + executados + " statements OK até agora");
                                }
                            } catch (SQLException e) {
                                erros++;
                                String errMsg = "[Bootstrap] ERRO #" + erros + ": "
                                    + e.getMessage().split("\n")[0]
                                    + " | SQL: " + sql.substring(0, Math.min(120, sql.length())).replace("\n", " ");
                                LOG.warning(errMsg);
                                if (logCallback != null) logCallback.log(errMsg);
                            }
                        }
                    }
                    sb.setLength(0);
                }
            }
        }

        // Conta tabelas criadas no schema lc_sistemas para diagnóstico
        int tabelasCriadas = 0;
        try {
            java.sql.ResultSet rs = conn.createStatement().executeQuery(
                "SELECT COUNT(*) FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_SCHEMA='LC_SISTEMAS' AND TABLE_TYPE='TABLE'");
            if (rs.next()) tabelasCriadas = rs.getInt(1);
            rs.close();
        } catch (Exception ignored) {}

        String resumo = "[Bootstrap] Concluido: " + executados + " executados, "
            + erros + " erros, " + ignorados + " ignorados | tabelas em lc_sistemas: " + tabelasCriadas;
        LOG.info(resumo);
        if (logCallback != null) logCallback.log(resumo);
    }

    /** Sobrecarga sem callback (compatibilidade com chamadas existentes). */
    public static void run(Connection conn, InputStream is) throws IOException, SQLException {
        run(conn, is, null);
    }

    /**
     * Helper para executar via recurso do classpath.
     * @param logCallback callback opcional para redirecionar erros do H2 para a UI (pode ser null)
     */
    public static void runFromResource(Connection conn, String resourcePath, LogCallback logCallback) throws IOException, SQLException {
        InputStream is = SqlFileRunner.class.getResourceAsStream(resourcePath);
        if (is == null) {
            File f = new File(resourcePath);
            if (f.exists()) is = new FileInputStream(f);
        }
        if (is != null) {
            run(conn, is, logCallback);
        } else {
            throw new FileNotFoundException("Script SQL nao encontrado: " + resourcePath);
        }
    }

    /** Sobrecarga sem callback. */
    public static void runFromResource(Connection conn, String resourcePath) throws IOException, SQLException {
        runFromResource(conn, resourcePath, null);
    }
}

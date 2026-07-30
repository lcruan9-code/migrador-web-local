package br.com.lcsistemas.syspdv.sql;

import br.com.lcsistemas.syspdv.config.MigracaoConfig;
import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.regex.Pattern;

/**
 * Teste closed-loop de fidelidade do XmlFileWriter contra a amostra da PRODO Super Car.
 *
 * Passos (mesma URL de flags da produção):
 *  1) H2 in-memory + CREATE SCHEMA lc_sistemas + SET SCHEMA;
 *  2) bootstrap banco_novo.sql via {@link SqlFileRunner#runFromResource} SEM QUALQUER
 *     alteração — o mesmo caminho de produção usado por {@code MigracaoEngine} em toda
 *     migração real. {@link SqlFileRunner} não é tocado por este harness em nenhum ponto;
 *  3) carrega o .sql da amostra (drop/recreate/populate das 16 tabelas migradas). Esse .sql é
 *     um dump de EXPORTAÇÃO (mysqldump) com duas peculiaridades de sintaxe que o H2 não entende
 *     nativamente: (a) apóstrofo escapado com barra invertida (padrão MySQL: {@code \'}), que o
 *     H2 não reconhece (só entende aspas duplicadas {@code ''}) — fecha a string cedo e
 *     desalinha o parser pro resto do INSERT gigante; (b) literal datetime completo
 *     ("YYYY-MM-DD 00:00:00") em coluna DATE, que MySQL aceita truncando a hora e o H2 rejeita
 *     estritamente. Como o worker em produção NUNCA lê um .sql de amostra — ele lê H2
 *     diretamente —, essa correção é uma necessidade EXCLUSIVA deste harness de teste. Por isso
 *     ela vive inteiramente aqui: {@link #executarAmostra} replica o laço linha-a-linha de
 *     {@link SqlFileRunner#run} (mesmas regras de comentário/skip/fim-de-instrução) só para
 *     poder aplicar a correção DEPOIS que cada instrução já foi delimitada por completo (nunca
 *     antes, senão um "\n" de escape virando quebra de linha real faria o leitor linha-a-linha
 *     tratar a linha em branco resultante como "linha vazia" e descartá-la, corrompendo texto
 *     como `fornecedor.observacao`). A limpeza de tipos MySQL→H2 (double(12,4), ENGINE=, etc.)
 *     continua delegada ao {@link SqlFileRunner#h2ify} inalterado;
 *  4) roda XmlFileWriter -> nosso XML.
 *
 * Uso:
 *   java -cp "bin;lib/*" br.com.lcsistemas.syspdv.sql.XmlDiffHarness <amostra.sql> <saida.xml>
 */
public class XmlDiffHarness {
    public static void main(String[] a) throws Exception {
        if (a.length < 2) {
            System.err.println("Uso: XmlDiffHarness <amostra.sql> <saida.xml>");
            System.exit(2);
        }
        String sampleSql = a[0];
        String outXml = a[1];
        String url = "jdbc:h2:mem:xmldiff;MODE=MySQL;DATABASE_TO_UPPER=FALSE;CASE_INSENSITIVE_IDENTIFIERS=TRUE;DB_CLOSE_DELAY=-1";
        try (Connection c = DriverManager.getConnection(url, "sa", "")) {
            c.createStatement().execute("CREATE SCHEMA IF NOT EXISTS lc_sistemas");
            c.createStatement().execute("SET SCHEMA lc_sistemas");
            // Bootstrap de produção, sem alteração nenhuma — mesmo caminho do MigracaoEngine real.
            SqlFileRunner.runFromResource(c, "/br/com/lcsistemas/syspdv/resource/banco_novo.sql", null);
            // Carga do .sql de amostra: parsing exclusivo do harness (ver javadoc da classe).
            try (InputStream is = new FileInputStream(sampleSql)) {
                executarAmostra(c, is);
            }
            Path out = Paths.get(outXml);
            new XmlFileWriter(out, new MigracaoConfig()).writeFromConnection(c);
            System.out.println("XML gerado: " + out.toAbsolutePath());
        }
    }

    // --- parsing exclusivo do harness de teste (NÃO existe em SqlFileRunner) ---
    //
    // Réplica do laço de SqlFileRunner.run(): mesma detecção de comentário/skip/fim-de-
    // instrução (";" no fim da linha), para que a delimitação de cada instrução completa
    // aconteça sobre o texto CRU do dump (com os escapes MySQL ainda intactos, sem quebras de
    // linha reais inseridas). Só depois de já ter a instrução completa isolada é que aplicamos
    // normalizarDumpMysqlParaH2 + SqlFileRunner.h2ify (nessa ordem) e executamos.

    private static void executarAmostra(Connection conn, InputStream is) throws IOException, SQLException {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                String trimmed = line.trim();
                if (trimmed.isEmpty()) continue;
                if (trimmed.startsWith("--") || trimmed.startsWith("#")) continue;
                if (trimmed.startsWith("/*!")) continue;
                if (trimmed.startsWith("/*")) continue;

                sb.append(line).append("\n");

                if (trimmed.endsWith(";")) {
                    String sql = sb.toString().trim();
                    if (sql.endsWith(";")) sql = sql.substring(0, sql.length() - 1).trim();
                    sb.setLength(0);
                    if (sql.isEmpty()) continue;

                    String sqlHead = sql.substring(0, Math.min(120, sql.length()))
                        .toUpperCase().replaceAll("\\s+", " ").trim();
                    String sqlHead200 = sql.substring(0, Math.min(200, sql.length())).toUpperCase();
                    boolean skip = sqlHead.startsWith("USE ")
                        || sqlHead.startsWith("CREATE DATABASE")
                        || sqlHead.startsWith("DROP DATABASE")
                        || sqlHead.startsWith("SET NAMES")
                        || sqlHead.startsWith("SET @")
                        || sqlHead.startsWith("SET @@")
                        || sqlHead.startsWith("LOCK TABLES")
                        || sqlHead.startsWith("UNLOCK TABLES")
                        || sqlHead200.contains("DISABLE KEYS")
                        || sqlHead200.contains("ENABLE KEYS");
                    if (skip) continue;

                    // Instrução completa isolada -> só agora normaliza os escapes MySQL do
                    // harness e delega o resto (tipos/ENGINE/CHARSET/etc.) ao h2ify inalterado.
                    String h2sql = SqlFileRunner.h2ify(normalizarDumpMysqlParaH2(sql));
                    try (Statement st = conn.createStatement()) {
                        st.execute(h2sql);
                    }
                }
            }
        }
    }

    /** Placeholder improvável no dump: caractere de controle ASCII 0x01 (SOH), usado para
     *  isolar uma barra invertida literal (dupla no dump) antes de tratar \n / \r / \t / etc. */
    private static final String BACKSLASH_PLACEHOLDER = String.valueOf((char) 1);

    /** MySQL aceita um literal datetime completo ("YYYY-MM-DD 00:00:00") em coluna DATE
     *  (trunca a hora silenciosamente); H2 é estrito e rejeita com "Cannot parse DATE constant".
     *  Visto na amostra: cliente.<data> e ncm.vigenciainicio/vigenciafim recebendo literais
     *  "2019-09-25 00:00:00" / "2022-03-20 00:00:00". Como o horário é sempre meia-noite,
     *  remover o sufixo é seguro (H2 assume 00:00:00 por padrão ao castar 'YYYY-MM-DD' para
     *  TIMESTAMP, então o valor final é idêntico para colunas DATETIME genuínas). */
    private static final Pattern P_DATETIME_MIDNIGHT = Pattern.compile("(\\d{4}-\\d{2}-\\d{2}) 00:00:00");

    /** Corrige, numa instrução SQL JÁ COMPLETA (delimitada por {@link #executarAmostra}), as
     *  duas peculiaridades de sintaxe do mysqldump que o H2 não entende (ver javadoc da classe
     *  e comentários das constantes acima). Chamado só para o dump de amostra deste harness —
     *  nunca para o bootstrap de produção (banco_novo.sql), que passa direto por
     *  {@link SqlFileRunner#runFromResource} sem qualquer alteração. */
    private static String normalizarDumpMysqlParaH2(String sqlCompleto) {
        String s = unescapeMysqlBackslashes(sqlCompleto);
        s = P_DATETIME_MIDNIGHT.matcher(s).replaceAll("$1");
        return s;
    }

    /** Desescapa sequências de barra invertida do mysqldump (barra dupla, barra+aspas simples,
     *  barra+aspas duplas, \n, \r, \t, \0, \Z) para os literais reais que o parser SQL padrão
     *  (H2) espera dentro de strings delimitadas por aspas simples. Ex. real (amostra PRODO
     *  Super Car, tabela produto): 'BOMBA D\'AGUA' — o \' não convertido fecha a string cedo e
     *  desalinha o parser pro resto do INSERT gigante.
     *  Ordem importa: a barra dupla (barra invertida literal no dado original) precisa virar
     *  um placeholder ANTES de processar \n etc., senão uma barra literal seguida da letra "n"
     *  (sem ser escape de newline) seria confundida com o escape de newline depois que a
     *  primeira barra já tivesse sido consumida.
     *  IMPORTANTE: só é seguro chamar isto sobre uma instrução SQL JÁ COMPLETA (delimitada
     *  pelas regras de fim-de-instrução) — chamar sobre o texto bruto do arquivo ANTES da
     *  delimitação introduz quebras de linha reais no meio de uma instrução ainda não separada
     *  em linhas, e o leitor linha-a-linha (que descarta "linhas vazias" sem afetar o buffer)
     *  acaba comendo quebras de linha que são DADO (ex.: `fornecedor.observacao` com "\n\n" no
     *  meio do texto), corrompendo o conteúdo. */
    private static String unescapeMysqlBackslashes(String sql) {
        if (sql.indexOf('\\') < 0) return sql;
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
}

package br.com.lcsistemas.syspdv.access;

import com.healthmarketscience.jackcess.Column;
import com.healthmarketscience.jackcess.DataType;
import com.healthmarketscience.jackcess.Database;
import com.healthmarketscience.jackcess.DatabaseBuilder;
import com.healthmarketscience.jackcess.Row;
import com.healthmarketscience.jackcess.Table;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Abre um banco Access (.mdb / .accdb) e o entrega como uma conexão JDBC comum.
 *
 * <p>O Access não tem driver JDBC no worker, e os steps da casa falam SQL. Em vez de inventar
 * um jeito novo de ler origem, este gerenciador faz o que o {@code GerenciadorMysqlDump} faz
 * com um dump: carrega as tabelas num banco de trabalho — aqui um H2 em memória, em modo
 * MySQL — e devolve a {@link Connection}. Dali para a frente o step não sabe que a origem era
 * Access: ele escreve {@code SELECT ... FROM bst.mercadorias} como escreveria contra o dump.
 *
 * <p><b>A extensão não decide nada.</b> O backup do BST SYSTEM sai do sistema do cliente com
 * nome {@code .sql} e conteúdo Access; o operador renomeava à mão. Quem identifica o formato
 * aqui é {@link #ehArquivoAccess(File)}, que lê a assinatura do cabeçalho.
 */
public final class GerenciadorAccess {

    private static final Logger LOG = Logger.getLogger(GerenciadorAccess.class.getName());

    /** A assinatura mora no byte 4 do cabeçalho, nas duas famílias do formato. */
    private static final int POSICAO_ASSINATURA = 4;
    private static final String JET = "Standard Jet DB";
    private static final String ACE = "Standard ACE DB";

    private GerenciadorAccess() { }

    /** Diz se o arquivo é um banco Access olhando o cabeçalho, não o nome. */
    public static boolean ehArquivoAccess(File arquivo) {
        if (arquivo == null || !arquivo.isFile() || arquivo.length() < 32) return false;
        RandomAccessFile raf = null;
        try {
            raf = new RandomAccessFile(arquivo, "r");
            byte[] buf = new byte[POSICAO_ASSINATURA + JET.length()];
            raf.readFully(buf);
            String marca = new String(buf, POSICAO_ASSINATURA, JET.length(), "ISO-8859-1");
            return JET.equals(marca) || ACE.equals(marca);
        } catch (IOException e) {
            return false;
        } finally {
            if (raf != null) try { raf.close(); } catch (IOException ignored) { }
        }
    }

    /**
     * Carrega o Access num H2 em memória e devolve a conexão já posicionada nele.
     *
     * @param arquivo o .mdb (ou o arquivo que, apesar do nome, é um .mdb)
     * @param schema  o schema onde as tabelas vão nascer (ex.: {@code bst})
     * @param tabelas quais tabelas carregar; vazio ou {@code null} carrega todas
     */
    public static Connection abrirComoH2(File arquivo, String schema, Collection<String> tabelas)
            throws SQLException, IOException {

        if (!ehArquivoAccess(arquivo)) {
            throw new IOException("O arquivo nao e um banco Access (assinatura do cabecalho nao confere): "
                + (arquivo == null ? "null" : arquivo.getName()));
        }
        String nomeSchema = sanear(schema);
        Database db = null;
        Connection con = null;
        try {
            db = new DatabaseBuilder(arquivo).setReadOnly(true).open();
            LOG.info("[Access] " + arquivo.getName() + " aberto: formato=" + db.getFileFormat()
                + " tabelas=" + db.getTableNames().size());

            con = DriverManager.getConnection(
                "jdbc:h2:mem:access_" + System.nanoTime() + ";MODE=MySQL;DB_CLOSE_DELAY=-1", "sa", "");
            con.setAutoCommit(true);
            exec(con, "CREATE SCHEMA IF NOT EXISTS " + citar(nomeSchema));

            for (String nome : escolher(db, tabelas)) {
                carregar(db.getTable(nome), con, nomeSchema);
            }
            return con;

        } catch (SQLException e) {
            fechar(con);
            throw e;
        } catch (IOException e) {
            fechar(con);
            throw e;
        } finally {
            if (db != null) try { db.close(); } catch (IOException ignored) { }
        }
    }

    /** As tabelas pedidas que existem, na ordem pedida; sem pedido, todas as do banco. */
    private static Set<String> escolher(Database db, Collection<String> pedidas) throws IOException {
        Set<String> existentes = db.getTableNames();
        if (pedidas == null || pedidas.isEmpty()) return new LinkedHashSet<String>(existentes);

        Set<String> escolhidas = new LinkedHashSet<String>();
        for (String p : pedidas) {
            String achada = null;
            for (String e : existentes) {
                if (e.equalsIgnoreCase(p)) { achada = e; break; }
            }
            if (achada == null) {
                // Tabela que o mapeamento le mas esta base nao tem. Nao e erro: o step que
                // depende dela tem que saber conviver com a ausencia.
                LOG.warning("[Access] tabela ausente nesta base: " + p);
            } else {
                escolhidas.add(achada);
            }
        }
        return escolhidas;
    }

    /** Cria a tabela no H2 com os tipos equivalentes e copia todas as linhas. */
    private static void carregar(Table tabela, Connection con, String schema)
            throws SQLException, IOException {

        String destino = citar(schema) + "." + citar(sanear(tabela.getName()));
        Map<String, DataType> colunas = new LinkedHashMap<String, DataType>();
        StringBuilder ddl = new StringBuilder("CREATE TABLE ").append(destino).append(" (");
        boolean primeira = true;
        for (Column c : tabela.getColumns()) {
            if (!primeira) ddl.append(", ");
            primeira = false;
            ddl.append(citar(sanear(c.getName()))).append(' ').append(tipoH2(c.getType()));
            colunas.put(c.getName(), c.getType());
        }
        ddl.append(')');
        exec(con, ddl.toString());

        StringBuilder sql = new StringBuilder("INSERT INTO ").append(destino).append(" VALUES (");
        for (int i = 0; i < colunas.size(); i++) sql.append(i == 0 ? "?" : ",?");
        sql.append(')');

        int linhas = 0;
        PreparedStatement pst = null;
        try {
            con.setAutoCommit(false);
            pst = con.prepareStatement(sql.toString());
            for (Row linha : tabela) {
                int i = 1;
                for (Map.Entry<String, DataType> col : colunas.entrySet()) {
                    por(pst, i++, linha.get(col.getKey()), col.getValue());
                }
                pst.addBatch();
                if (++linhas % 2000 == 0) pst.executeBatch();
            }
            pst.executeBatch();
            con.commit();
        } finally {
            if (pst != null) try { pst.close(); } catch (SQLException ignored) { }
            con.setAutoCommit(true);
        }
        LOG.info("[Access] " + destino + ": " + linhas + " linha(s)");
    }

    /** Põe o valor no lugar, já convertido para o tipo que a coluna do H2 espera. */
    private static void por(PreparedStatement pst, int i, Object valor, DataType tipo)
            throws SQLException {
        if (valor == null) { pst.setNull(i, java.sql.Types.NULL); return; }
        String alvo = tipoH2(tipo);
        if ("DOUBLE".equals(alvo)) {
            pst.setDouble(i, valor instanceof BigDecimal
                ? ((BigDecimal) valor).doubleValue()
                : ((Number) valor).doubleValue());
        } else if ("BIGINT".equals(alvo)) {
            pst.setLong(i, ((Number) valor).longValue());
        } else if ("BOOLEAN".equals(alvo)) {
            pst.setBoolean(i, Boolean.TRUE.equals(valor));
        } else if ("TIMESTAMP".equals(alvo)) {
            if (valor instanceof Date) {
                pst.setTimestamp(i, new Timestamp(((Date) valor).getTime()));
            } else if (valor instanceof java.time.LocalDateTime) {
                pst.setTimestamp(i, Timestamp.valueOf((java.time.LocalDateTime) valor));
            } else {
                pst.setString(i, String.valueOf(valor));
            }
        } else {
            pst.setString(i, texto(valor));
        }
    }

    /** Texto de verdade: um array de bytes vira hexadecimal em vez do endereço do objeto. */
    private static String texto(Object valor) {
        if (!(valor instanceof byte[])) return String.valueOf(valor);
        byte[] b = (byte[]) valor;
        StringBuilder sb = new StringBuilder(b.length * 2);
        for (int i = 0; i < b.length; i++) sb.append(String.format("%02X", Byte.valueOf(b[i])));
        return sb.toString();
    }

    /** O tipo do Access traduzido para o do H2. O que não se encaixa vira texto. */
    static String tipoH2(DataType tipo) {
        if (tipo == null) return "VARCHAR";
        switch (tipo) {
            case BYTE:
            case INT:
            case LONG:
                return "BIGINT";
            case FLOAT:
            case DOUBLE:
            case NUMERIC:
            case MONEY:
                return "DOUBLE";
            case BOOLEAN:
                return "BOOLEAN";
            case SHORT_DATE_TIME:
                return "TIMESTAMP";
            default:
                return "VARCHAR";
        }
    }

    /**
     * Protege o identificador com aspas, para que palavra reservada não derrube a criação.
     *
     * <p>A {@code clientes2} do BST tem uma coluna chamada {@code natural}, que é palavra
     * reservada no H2 — sem aspas o {@code CREATE TABLE} inteiro falha. Como o nome citado
     * vai em MAIÚSCULAS, o step continua escrevendo {@code SELECT codun} sem aspas: o H2
     * também passa o não-citado para maiúsculas antes de comparar.
     */
    static String citar(String nome) {
        return "\"" + nome.replace("\"", "\"\"") + "\"";
    }

    /** Nome seguro, em MAIÚSCULAS: letra ou _ na frente, só letra, dígito e _ no resto. */
    static String sanear(String nome) {
        if (nome == null || nome.trim().isEmpty()) return "COL";
        StringBuilder sb = new StringBuilder();
        char[] letras = nome.trim().toCharArray();
        for (int i = 0; i < letras.length; i++) {
            char c = letras[i];
            sb.append(Character.isLetterOrDigit(c) || c == '_' || c == '.' ? c : '_');
        }
        char inicio = sb.charAt(0);
        if (!Character.isLetter(inicio) && inicio != '_') sb.insert(0, '_');
        return sb.toString().toUpperCase();
    }

    private static void exec(Connection con, String sql) throws SQLException {
        Statement st = con.createStatement();
        try { st.execute(sql); } finally { st.close(); }
    }

    private static void fechar(Connection con) {
        if (con != null) try { con.close(); } catch (SQLException ignored) { }
    }

    /**
     * As tabelas que o mapeamento de cada sistema Access lê, pelo <b>schema</b> registrado
     * em {@code RegistroSistemas}.
     *
     * <p>Carregar só o necessário importa: o {@code .MDB} do SHOFICINA tem <b>114 tabelas</b>
     * e 144 mil linhas, e tudo isso iria para um H2 em memória sem nenhum step olhar.
     *
     * <p>Sistema novo que não se declare aqui cai na lista do BST, que era o comportamento
     * de antes — mas aí os SELECTs falham com "tabela não encontrada", que é um erro alto e
     * fácil de ler. É de propósito: melhor quebrar claro do que carregar o banco inteiro em
     * silêncio.
     */
    public static List<String> tabelasDoSistema(String schema) {
        if ("shoficina".equalsIgnoreCase(schema)) return tabelasDoShoficina();
        return tabelasDoBst();
    }

    /** As tabelas que o mapeamento do SHOFICINA lê (oficina mecânica). */
    public static List<String> tabelasDoShoficina() {
        List<String> t = new ArrayList<String>();
        t.add("itens");
        t.add("clientes");
        t.add("fornecedores");
        t.add("contas");
        return t;
    }

    /** As tabelas que o mapeamento do BST SYSTEM lê. */
    public static List<String> tabelasDoBst() {
        List<String> t = new ArrayList<String>();
        t.add("mercadorias");
        t.add("mercadorias2");
        t.add("mercadorias3");
        t.add("mercadorias4");
        t.add("fornecedores");
        t.add("clientes");
        t.add("clientes2");
        return t;
    }
}

package br.com.lcsistemas.syspdv.access;

import com.healthmarketscience.jackcess.ColumnBuilder;
import com.healthmarketscience.jackcess.DataType;
import com.healthmarketscience.jackcess.Database;
import com.healthmarketscience.jackcess.DatabaseBuilder;
import com.healthmarketscience.jackcess.Table;
import com.healthmarketscience.jackcess.TableBuilder;

import java.io.File;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;

/**
 * Prova que um banco Access vira origem SQL de verdade para os steps.
 *
 * <p>Monta um .mdb de mentira com as mesmas tabelas do BST SYSTEM, carrega pelo
 * {@link GerenciadorAccess} e consulta o resultado por SQL — inclusive um JOIN entre as duas
 * tabelas, que é como o {@code BstProdutoStep} lê o cadastro.
 *
 * <p>A base de teste é gravada em Jet 4 (V2000) porque o Jackcess <b>lê</b> Jet 3 mas não
 * <b>escreve</b>. A do cliente é Jet 3 (Access 97); as duas trazem a mesma assinatura
 * {@code Standard Jet DB} no cabeçalho, que é o que a detecção olha.
 *
 * <p>O caso que mais importa aqui é o último: <b>o mesmo arquivo renomeado para {@code .sql}
 * continua sendo reconhecido</b>. É assim que o backup do BST chega do cliente, e antes disso
 * o operador tinha de renomear à mão.
 *
 * <p>Roda sem banco e sem Docker.
 */
public class AccessOrigemSmoke {

    private static int falhas = 0;

    public static void main(String[] args) throws Exception {
        File pasta = new File(System.getProperty("java.io.tmpdir"), "smoke_access_" + System.nanoTime());
        if (!pasta.mkdirs()) throw new IllegalStateException("nao criei " + pasta);
        File mdb = new File(pasta, "base.mdb");
        try {
            montarBase(mdb);
            aAssinaturaDecideENaoAExtensao(mdb, pasta);
            asTabelasViramSqlConsultavel(mdb);
            oTipoDoAccessViraOTipoDoH2();
        } finally {
            apagar(pasta);
        }

        System.out.println(falhas == 0
            ? "\nSMOKE OK — Access lido como origem SQL conforme.\n"
            : "\nSMOKE FALHOU: " + falhas + " problema(s).\n");
        System.exit(falhas == 0 ? 0 : 1);
    }

    /** Duas tabelas no formato do BST: cadastro partido, ligado por codun. */
    private static void montarBase(File mdb) throws Exception {
        Database db = new DatabaseBuilder(mdb)
                .setFileFormat(Database.FileFormat.V2000).create();
        try {
            Table m = new TableBuilder("mercadorias")
                .addColumn(new ColumnBuilder("codun", DataType.TEXT))
                .addColumn(new ColumnBuilder("nomeun", DataType.TEXT))
                .addColumn(new ColumnBuilder("vendaun", DataType.MONEY))
                .addColumn(new ColumnBuilder("ST", DataType.TEXT))
                .addColumn(new ColumnBuilder("codigo", DataType.LONG))
                .toTable(db);
            m.addRow("7891234567895", "ARROZ TIPO 1 5KG", java.math.BigDecimal.valueOf(27.9), "500", 101);
            m.addRow("2000003", "BANANA PRATA KG", java.math.BigDecimal.valueOf(6.5), "", 102);

            Table m2 = new TableBuilder("mercadorias2")
                .addColumn(new ColumnBuilder("codun", DataType.TEXT))
                .addColumn(new ColumnBuilder("tipoun", DataType.TEXT))
                .addColumn(new ColumnBuilder("grupo", DataType.TEXT))
                .addColumn(new ColumnBuilder("quantmin", DataType.DOUBLE))
                .toTable(db);
            m2.addRow("7891234567895", "UN", "MERCEARIA", Double.valueOf(3.0));
            m2.addRow("2000003", "KG", "HORTIFRUTI", Double.valueOf(0.0));
        } finally {
            db.close();
        }
    }

    private static void aAssinaturaDecideENaoAExtensao(File mdb, File pasta) throws Exception {
        System.out.println("=== a assinatura do cabecalho decide, nao o nome do arquivo ===");
        check(GerenciadorAccess.ehArquivoAccess(mdb), ".mdb de verdade e' reconhecido");

        // O backup do BST chega exatamente assim: conteudo Access, nome .sql.
        File disfarcado = new File(pasta, "Backup RN.sql");
        copiar(mdb, disfarcado);
        check(GerenciadorAccess.ehArquivoAccess(disfarcado),
              "o mesmo arquivo com nome .sql continua sendo Access");

        Connection con = GerenciadorAccess.abrirComoH2(disfarcado, "bst",
                                                       GerenciadorAccess.tabelasDoBst());
        try {
            check(contar(con, "SELECT COUNT(*) FROM bst.mercadorias") == 2,
                  "o .sql disfarcado carregou as 2 linhas");
        } finally {
            con.close();
        }

        File texto = new File(pasta, "dump_de_verdade.sql");
        escrever(texto, "-- MySQL dump 10.13\nCREATE TABLE produto (id int);\n");
        check(!GerenciadorAccess.ehArquivoAccess(texto), "um .sql de texto nao passa por Access");
    }

    private static void asTabelasViramSqlConsultavel(File mdb) throws Exception {
        System.out.println("=== as tabelas viram SQL, com JOIN e tudo ===");
        Connection con = GerenciadorAccess.abrirComoH2(mdb, "bst", GerenciadorAccess.tabelasDoBst());
        try {
            check(contar(con, "SELECT COUNT(*) FROM bst.mercadorias") == 2, "mercadorias tem 2 linhas");
            check(contar(con, "SELECT COUNT(*) FROM bst.mercadorias2") == 2, "mercadorias2 tem 2 linhas");

            // E' este o SELECT que o BstProdutoStep faz.
            check(contar(con,
                "SELECT COUNT(*) FROM bst.mercadorias m "
              + "INNER JOIN bst.mercadorias2 m2 ON m2.codun = m.codun") == 2,
                "o JOIN por codun casa as duas tabelas");

            // A tabela que o mapeamento le mas esta base nao tem nao pode derrubar a carga.
            check(!temTabela(con, "MERCADORIAS3"), "mercadorias3 ausente nao virou tabela vazia");

            Statement st = con.createStatement();
            ResultSet rs = st.executeQuery(
                "SELECT nomeun, vendaun, ST FROM bst.mercadorias WHERE codun = '2000003'");
            check(rs.next(), "achou o produto de balanca");
            check("BANANA PRATA KG".equals(rs.getString("nomeun")), "o texto atravessou inteiro");
            check(Math.abs(rs.getDouble("vendaun") - 6.5) < 0.0001,
                  "o valor em MONEY virou 6.5 e nao um inteiro escalado");
            check("".equals(rs.getString("ST")), "o CST vazio continua vazio");
            rs.close(); st.close();
        } finally {
            con.close();
        }
    }

    private static void oTipoDoAccessViraOTipoDoH2() {
        System.out.println("=== de-para de tipos ===");
        check("DOUBLE".equals(GerenciadorAccess.tipoH2(DataType.MONEY)), "MONEY -> DOUBLE");
        check("DOUBLE".equals(GerenciadorAccess.tipoH2(DataType.DOUBLE)), "DOUBLE -> DOUBLE");
        check("BIGINT".equals(GerenciadorAccess.tipoH2(DataType.LONG)), "LONG -> BIGINT");
        check("VARCHAR".equals(GerenciadorAccess.tipoH2(DataType.TEXT)), "TEXT -> VARCHAR");
        check("VARCHAR".equals(GerenciadorAccess.tipoH2(DataType.MEMO)), "MEMO -> VARCHAR");
        check("TIMESTAMP".equals(GerenciadorAccess.tipoH2(DataType.SHORT_DATE_TIME)),
              "SHORT_DATE_TIME -> TIMESTAMP");
        check("VARCHAR".equals(GerenciadorAccess.tipoH2(null)), "tipo desconhecido vira texto");
        check("_1COLUNA".equals(GerenciadorAccess.sanear("1coluna")), "nome que comeca com digito ganha _");
        check("QTD_UN".equals(GerenciadorAccess.sanear("qtd un")), "espaco no nome vira _");
        // A clientes2 do BST tem uma coluna "natural" — palavra reservada no H2.
        check("\"NATURAL\"".equals(GerenciadorAccess.citar(GerenciadorAccess.sanear("natural"))),
              "palavra reservada sai citada");
    }

    // ── apoio ────────────────────────────────────────────────────────────────

    private static int contar(Connection con, String sql) throws Exception {
        Statement st = con.createStatement();
        try {
            ResultSet rs = st.executeQuery(sql);
            return rs.next() ? rs.getInt(1) : -1;
        } finally { st.close(); }
    }

    private static boolean temTabela(Connection con, String nome) throws Exception {
        return contar(con, "SELECT COUNT(*) FROM INFORMATION_SCHEMA.TABLES "
            + "WHERE UPPER(TABLE_SCHEMA) = 'BST' AND UPPER(TABLE_NAME) = '" + nome + "'") > 0;
    }

    private static void copiar(File de, File para) throws Exception {
        java.nio.file.Files.copy(de.toPath(), para.toPath(),
            java.nio.file.StandardCopyOption.REPLACE_EXISTING);
    }

    private static void escrever(File arquivo, String conteudo) throws Exception {
        java.io.OutputStream out = new java.io.FileOutputStream(arquivo);
        try { out.write(conteudo.getBytes("ISO-8859-1")); } finally { out.close(); }
    }

    private static void apagar(File alvo) {
        File[] filhos = alvo.listFiles();
        if (filhos != null) for (int i = 0; i < filhos.length; i++) apagar(filhos[i]);
        if (!alvo.delete()) alvo.deleteOnExit();
    }

    private static void check(boolean ok, String descricao) {
        System.out.println((ok ? "  [ok] " : "  [FALHOU] ") + descricao);
        if (!ok) falhas++;
    }
}

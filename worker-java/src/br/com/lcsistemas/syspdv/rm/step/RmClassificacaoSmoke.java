package br.com.lcsistemas.syspdv.rm.step;

import br.com.lcsistemas.syspdv.config.MigracaoConfig;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.sql.SqlFileRunner;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Prova que o RM passou a classificar o produto: categoria, subcategoria e fabricante.
 *
 * <p>Antes de 18/12/2026 o RM não tinha nenhum dos três steps e o {@code RmProdutoStep} não
 * gravava os campos: <b>todo produto migrado caía na categoria PADRAO do LC</b>, sem
 * subcategoria e sem fabricante. Este smoke monta uma origem {@code dbo} sintética e um
 * destino com o {@code banco_novo} real, roda os quatro steps de verdade e confere onde cada
 * produto foi parar.
 *
 * <p>Roda sem a base do cliente — o {@code _DadosRSV.mdf} veio sem o {@code .ldf} e não abre.
 */
public class RmClassificacaoSmoke {

    private static int falhas = 0;

    public static void main(String[] args) throws Exception {
        Connection origem = null, destino = null;
        try {
            origem = abrirOrigem();
            destino = abrirDestino();

            MigracaoConfig cfg = new MigracaoConfig();
            cfg.setRegimeTributario("SIMPLES");
            MigracaoContext ctx = new MigracaoContext(cfg);
            ctx.setOrigemConn(origem);
            ctx.setDestinoConn(destino);

            new RmCategoriaStep().execute(ctx);
            new RmSubcategoriaStep().execute(ctx);
            new RmFabricanteStep().execute(ctx);
            new RmProdutoStep().execute(ctx);

            System.out.println("=== cadastros criados ===");
            List<String> cats = coluna(destino, "SELECT nome FROM lc_sistemas.categoria ORDER BY id");
            List<String> subs = coluna(destino,
                "SELECT s.nome || ' @ ' || c.nome FROM lc_sistemas.subcategoria s "
                + "JOIN lc_sistemas.categoria c ON c.id = s.id_categoria ORDER BY s.id");
            List<String> fabs = coluna(destino, "SELECT nome FROM lc_sistemas.fabricante ORDER BY id");
            System.out.println("  categoria:    " + cats);
            System.out.println("  subcategoria: " + subs);
            System.out.println("  fabricante:   " + fabs);

            // FERRAMENTAS e LIMPEZA viram categoria; PADRAO nao se duplica.
            check(cats.size() == 3, "3 categorias: a de fabrica + FERRAMENTAS + LIMPEZA (veio "
                + cats.size() + ")");
            check(cats.contains("FERRAMENTAS") && cats.contains("LIMPEZA"),
                  "os nomes reais entraram");
            check(conta(cats, "PADRAO") == 1,
                  "o grupo escrito PADRAO na origem NAO vira uma segunda linha PADRAO");

            // O mesmo subgrupo sob dois grupos sao duas subcategorias distintas.
            check(subs.size() == 4, "4 subcategorias (veio " + subs.size() + ")");
            check(contemIgnorandoCaixa(subs, "MANUAL @ FERRAMENTAS")
                  && contemIgnorandoCaixa(subs, "MANUAL @ LIMPEZA"),
                  "MANUAL aparece sob FERRAMENTAS e sob LIMPEZA, separados");
            check(contemIgnorandoCaixa(subs, "SEM GRUPO @ PADRAO"),
                  "subgrupo cujo grupo esta vazio fica na categoria padrao, nao se perde");

            check(fabs.size() == 3, "3 fabricantes: o de fabrica + TRAMONTINA + YPE (veio "
                + fabs.size() + ")");

            System.out.println("\n=== onde cada produto foi parar ===");
            List<String[]> prods = produtos(destino);
            for (String[] p : prods) {
                System.out.printf("  %-26s cat=%-12s sub=%-10s fab=%-12s local=%s%n",
                    p[0], p[1], p[2], p[3], p[4]);
            }
            check(prods.size() == 7, "os 7 produtos migraram (veio " + prods.size() + ")");
            check(achou(prods, "MARTELO UNHA 27MM", "FERRAMENTAS", "MANUAL", "TRAMONTINA", "0016"),
                  "o produto com tudo preenchido casa nos tres eixos e na locacao");
            check(achou(prods, "RODO 60CM", "LIMPEZA", "MANUAL", "YPE", "SALAO"),
                  "MANUAL do outro grupo aponta para a OUTRA subcategoria");
            check(achou(prods, "PRODUTO SEM NADA", "", "", "", ""),
                  "produto sem classificacao continua migrando, com os campos nulos");
            check(achou(prods, "SO COM GRUPO", "FERRAMENTAS", "", "", ""),
                  "grupo sem subgrupo: categoria sim, subcategoria nao");
            check(achou(prods, "GRUPO PADRAO NA ORIGEM", "PADRAO", "", "TRAMONTINA", ""),
                  "grupo PADRAO da origem aponta para a linha 1, sem duplicar");
            check(achou(prods, "MARTELO BOLA", "FERRAMENTAS", "MANUAL", "TRAMONTINA", ""),
                  "' ferramentas ' cai na MESMA categoria que FERRAMENTAS, com a grafia mais usada");
            check(achou(prods, "ORFAO DE GRUPO", "", "SEM GRUPO", "", ""),
                  "subgrupo sem grupo migra pendurado na categoria padrao");

            int semCategoriaReal = 0;
            for (String[] p : prods) if (p[1].isEmpty() || "PADRAO".equals(p[1])) semCategoriaReal++;
            System.out.println("\n  sem categoria real: " + semCategoriaReal + " de " + prods.size()
                + " (antes deste conserto seriam os " + prods.size() + ")");

            System.out.println(falhas == 0
                ? "\nSMOKE OK - o RM classifica o produto.\n"
                : "\nSMOKE FALHOU: " + falhas + " problema(s).\n");
            System.exit(falhas == 0 ? 0 : 1);
        } finally {
            fechar(origem); fechar(destino);
        }
    }

    // ── origem sintética (schema dbo do RM) ─────────────────────────────────

    private static Connection abrirOrigem() throws SQLException {
        Connection c = DriverManager.getConnection(
            "jdbc:h2:mem:rmclassorig;MODE=MSSQLServer;DB_CLOSE_DELAY=-1", "sa", "");
        Statement st = c.createStatement();
        st.execute("CREATE SCHEMA IF NOT EXISTS dbo");
        // Só as colunas que o RmProdutoStep pede, com os nomes reais do RM.
        st.execute("CREATE TABLE dbo.tab_estoque ("
            + "codigobarrasestoque VARCHAR(50), codigoatacorigemestoque VARCHAR(50), "
            + "produtoestoque VARCHAR(60), datacadastroinfestoque TIMESTAMP, "
            + "pesoestoque DECIMAL(18,4), precocomprainfestoque DECIMAL(18,4), "
            + "qtdminimaestoque DECIMAL(18,4), saldoqtdestoque DECIMAL(18,4), "
            + "prcustoestoque DECIMAL(18,4), prvendavarejo1estoque DECIMAL(18,4), "
            + "prvendavarejo2estoque DECIMAL(18,4), prvendavarejo3estoque DECIMAL(18,4), "
            + "prvendavarejo4estoque DECIMAL(18,4), aliquotaicmsestoque DECIMAL(18,4), "
            + "situacaotrbpisestoque VARCHAR(20), situacaotrbconfinsestoque VARCHAR(20), "
            + "ncmshestoque VARCHAR(30), cestestoque VARCHAR(20), unidadeestoque VARCHAR(30), "
            + "fornecedorestoque VARCHAR(80), CSTICMSEstoque VARCHAR(10), "
            + "situacaotrbestoque VARCHAR(20), "
            + "GrupoEstoque VARCHAR(45), SubGrupoEstoque VARCHAR(45), MarcaEstoque VARCHAR(80), "
            + "LocacaoEstoque VARCHAR(80))");
        // nome | grupo | subgrupo | marca | locacao
        inserir(st, "MARTELO UNHA 27MM",       "FERRAMENTAS", "MANUAL",    "TRAMONTINA", "0016");
        inserir(st, "RODO 60CM",               "LIMPEZA",     "MANUAL",    "YPE",        "SALAO");
        inserir(st, "PRODUTO SEM NADA",        null,          null,        null,         null);
        inserir(st, "SO COM GRUPO",            "FERRAMENTAS", null,        null,         null);
        inserir(st, "GRUPO PADRAO NA ORIGEM",  "PADRAO",      null,        "TRAMONTINA", null);
        // subgrupo sem grupo: nao pode sumir, vai para a categoria padrao
        inserir(st, "ORFAO DE GRUPO",          "",            "SEM GRUPO", null,         null);
        // o mesmo grupo escrito com caixa/espaco diferentes NAO pode virar outra categoria
        inserir(st, "MARTELO BOLA",            " ferramentas ", "manual",  "Tramontina", null);
        st.close();
        return c;
    }

    private static void inserir(Statement st, String nome, String grupo, String sub,
                                String marca, String local) throws SQLException {
        st.execute("INSERT INTO dbo.tab_estoque (produtoestoque, GrupoEstoque, SubGrupoEstoque, "
            + "MarcaEstoque, LocacaoEstoque, saldoqtdestoque, prvendavarejo1estoque, "
            + "ncmshestoque, unidadeestoque, situacaotrbestoque) VALUES ("
            + txt(nome) + ", " + txt(grupo) + ", " + txt(sub) + ", " + txt(marca) + ", "
            + txt(local) + ", 1, 10, '84659900', 'UN', '102')");
    }

    private static String txt(String v) {
        return v == null ? "NULL" : "'" + v.replace("'", "''") + "'";
    }

    private static Connection abrirDestino() throws Exception {
        Connection c = DriverManager.getConnection(
            "jdbc:h2:mem:rmclassdest;MODE=MySQL;DATABASE_TO_UPPER=FALSE;"
            + "CASE_INSENSITIVE_IDENTIFIERS=TRUE;DB_CLOSE_DELAY=-1", "sa", "");
        Statement st = c.createStatement();
        st.execute("CREATE SCHEMA IF NOT EXISTS lc_sistemas");
        st.execute("SET SCHEMA lc_sistemas");
        SqlFileRunner.runFromResource(c, "/br/com/lcsistemas/syspdv/resource/banco_novo.sql", null);
        st.close();
        c.setAutoCommit(false);
        return c;
    }

    // ── apoio ───────────────────────────────────────────────────────────────

    private static List<String[]> produtos(Connection my) throws SQLException {
        List<String[]> out = new ArrayList<String[]>();
        Statement st = my.createStatement();
        ResultSet rs = st.executeQuery(
            "SELECT p.nome, COALESCE(c.nome,''), COALESCE(s.nome,''), COALESCE(f.nome,''), "
            + "COALESCE(p.local,'') FROM lc_sistemas.produto p "
            + "LEFT JOIN lc_sistemas.categoria c    ON c.id = p.id_categoria "
            + "LEFT JOIN lc_sistemas.subcategoria s ON s.id = p.id_subcategoria "
            + "LEFT JOIN lc_sistemas.fabricante f   ON f.id = p.id_fabricante "
            + "ORDER BY p.id");
        while (rs.next()) {
            out.add(new String[] { rs.getString(1), rs.getString(2), rs.getString(3),
                                   rs.getString(4), rs.getString(5) });
        }
        rs.close(); st.close();
        return out;
    }

    private static List<String> coluna(Connection my, String sql) throws SQLException {
        List<String> out = new ArrayList<String>();
        Statement st = my.createStatement();
        ResultSet rs = st.executeQuery(sql);
        while (rs.next()) out.add(rs.getString(1));
        rs.close(); st.close();
        return out;
    }

    private static boolean achou(List<String[]> prods, String nome, String cat, String sub,
                                 String fab, String local) {
        for (String[] p : prods) {
            if (!nome.equals(p[0])) continue;
            return cat.equalsIgnoreCase(p[1]) && sub.equalsIgnoreCase(p[2])
                && fab.equalsIgnoreCase(p[3]) && local.equalsIgnoreCase(p[4]);
        }
        return false;
    }

    private static boolean contemIgnorandoCaixa(List<String> xs, String v) {
        for (String x : xs) if (v.equalsIgnoreCase(x)) return true;
        return false;
    }

    private static int conta(List<String> xs, String v) {
        int n = 0;
        for (String x : xs) if (v.equals(x)) n++;
        return n;
    }

    private static void check(boolean cond, String msg) {
        System.out.println((cond ? "  ok    " : "  FALHA ") + msg);
        if (!cond) falhas++;
    }

    private static void fechar(Connection c) {
        if (c != null) { try { c.close(); } catch (SQLException ignored) { } }
    }
}

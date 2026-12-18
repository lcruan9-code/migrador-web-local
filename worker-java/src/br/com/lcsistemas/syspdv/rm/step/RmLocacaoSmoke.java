package br.com.lcsistemas.syspdv.rm.step;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Prova a sonda da LOCAÇÃO do RM SISTEMAS (o "local do produto" da tela de Estoque).
 *
 * <p>A mesma informação mora em três formas conforme a versão do RM, e a base de um
 * cliente só tem uma delas. O risco que este smoke cobre não é o campo sair vazio: é o
 * SELECT pedir uma coluna que não existe, falhar inteiro e levar junto o cadastro de
 * produtos — foi o que quase aconteceu no HARDCLUB com {@code cadprod.REFERENCIA}.
 *
 * <p>Roda sem a base do cliente: monta cada forma num H2 em modo SQL Server.
 */
public class RmLocacaoSmoke {

    private static int falhas = 0;

    public static void main(String[] args) throws Exception {
        // ── 1. FK para o cadastro: TAB_LOCACAO tem o nome que a tela mostra ──
        Connection c1 = abrir("rmFk");
        base(c1, "ID_LOCACAO INT", true);
        try (Statement st = c1.createStatement()) {
            st.execute("INSERT INTO dbo.TAB_LOCACAO VALUES (7,'SALAO'), (9,'0016')");
            st.execute("INSERT INTO dbo.tab_estoque VALUES ('BOMBA SUBMERSA 4AT3-17', 7)");
        }
        System.out.println("=== locacao por FK (TAB_LOCACAO) ===");
        check("CAST(loc.DESCRICAO AS VARCHAR(80))".equals(RmProdutoStep.exprLocal(c1)),
              "pega a DESCRICAO do cadastro, nao o id");
        check(RmProdutoStep.joinLocal(c1).contains("LEFT JOIN"),
              "entra o LEFT JOIN — produto sem locacao nao pode sumir do cadastro");
        check("SALAO".equals(rodar(c1)), "o produto da tela devolve SALAO");
        c1.close();

        // ── 2. texto direto em LocacaoEstoque ──
        Connection c2 = abrir("rmTexto");
        base(c2, "LocacaoEstoque VARCHAR(80)", false);
        try (Statement st = c2.createStatement()) {
            st.execute("INSERT INTO dbo.tab_estoque VALUES ('RT PISTONETE CARBURADOR', '0016')");
        }
        System.out.println("\n=== locacao como texto (LocacaoEstoque) ===");
        check("CAST(e.LocacaoEstoque AS VARCHAR(80))".equals(RmProdutoStep.exprLocal(c2)),
              "le a coluna de texto");
        check(RmProdutoStep.joinLocal(c2).isEmpty(), "sem cadastro, sem JOIN");
        check("0016".equals(rodar(c2)), "devolve 0016, como na tela");
        c2.close();

        // ── 3. nome antigo da coluna ──
        Connection c3 = abrir("rmAntigo");
        base(c3, "LocalizacaoEstoque VARCHAR(80)", false);
        try (Statement st = c3.createStatement()) {
            st.execute("INSERT INTO dbo.tab_estoque VALUES ('PECA QUALQUER', 'PRATELEIRA 3')");
        }
        System.out.println("\n=== nome antigo (LocalizacaoEstoque) ===");
        check("CAST(e.LocalizacaoEstoque AS VARCHAR(80))".equals(RmProdutoStep.exprLocal(c3)),
              "cai para o nome antigo");
        check("PRATELEIRA 3".equals(rodar(c3)), "devolve o texto da coluna antiga");
        c3.close();

        // ── 4. base sem nenhuma das tres: o SELECT NAO pode quebrar ──
        Connection c4 = abrir("rmNada");
        base(c4, "OUTRACOISA VARCHAR(10)", false);
        try (Statement st = c4.createStatement()) {
            st.execute("INSERT INTO dbo.tab_estoque VALUES ('PRODUTO SEM LOCACAO', 'x')");
        }
        System.out.println("\n=== base sem coluna de locacao ===");
        check("CAST('' AS VARCHAR(80))".equals(RmProdutoStep.exprLocal(c4)),
              "usa constante — pedir coluna inexistente derrubaria o cadastro inteiro");
        check("".equals(rodar(c4)), "o produto migra com o campo vazio, e migra");
        c4.close();

        // ── 5. ID_LOCACAO sem a tabela de cadastro: nao inventa JOIN ──
        Connection c5 = abrir("rmFkSemTabela");
        base(c5, "ID_LOCACAO INT", false);
        System.out.println("\n=== ID_LOCACAO sem TAB_LOCACAO ===");
        check(RmProdutoStep.joinLocal(c5).isEmpty(), "sem a tabela, nenhum JOIN");
        check("CAST('' AS VARCHAR(80))".equals(RmProdutoStep.exprLocal(c5)),
              "e o id sozinho nao vira nome de local");
        c5.close();

        System.out.println(falhas == 0
            ? "\nSMOKE OK - a locacao do RM e' sondada nas tres formas.\n"
            : "\nSMOKE FALHOU: " + falhas + " problema(s).\n");
        System.exit(falhas == 0 ? 0 : 1);
    }

    /** Roda o mesmo SELECT que o step monta e devolve a locação da primeira linha. */
    private static String rodar(Connection c) throws SQLException {
        String sql = "SELECT " + RmProdutoStep.exprLocal(c) + " AS LOCAL FROM dbo.tab_estoque e "
            + RmProdutoStep.joinLocal(c)
            + " WHERE LEN(LTRIM(RTRIM(ISNULL(e.produtoestoque,'')))) >= 1";
        Statement st = c.createStatement();
        try {
            ResultSet rs = st.executeQuery(sql);
            if (!rs.next()) return null;
            String v = rs.getString("LOCAL");
            return v == null ? "" : v.trim();
        } finally { st.close(); }
    }

    private static Connection abrir(String id) throws SQLException {
        return DriverManager.getConnection("jdbc:h2:mem:" + id
            + ";MODE=MSSQLServer;DATABASE_TO_UPPER=TRUE;DB_CLOSE_DELAY=-1", "sa", "");
    }

    private static void base(Connection c, String colLocal, boolean comCadastro) throws SQLException {
        Statement st = c.createStatement();
        st.execute("CREATE SCHEMA IF NOT EXISTS dbo");
        st.execute("CREATE TABLE dbo.tab_estoque (produtoestoque VARCHAR(60), " + colLocal + ")");
        if (comCadastro) {
            st.execute("CREATE TABLE dbo.TAB_LOCACAO (ID_LOCACAO INT, DESCRICAO VARCHAR(80))");
        }
        st.close();
    }

    private static void check(boolean cond, String msg) {
        System.out.println((cond ? "  ok    " : "  FALHA ") + msg);
        if (!cond) falhas++;
    }
}

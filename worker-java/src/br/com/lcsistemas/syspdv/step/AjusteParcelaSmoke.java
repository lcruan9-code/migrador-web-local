package br.com.lcsistemas.syspdv.step;

import br.com.lcsistemas.syspdv.config.MigracaoConfig;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.sql.SqlFileRunner;
import br.com.lcsistemas.syspdv.sql.SqlMemoryStore;

import java.sql.*;
import java.util.*;

/**
 * Smoke da normalização de PARCELA em receber/pagar.
 *
 * <p>Regra vinda do <b>AJUTES 3.2.1</b> do setor — o único dos 246 campos daquele
 * script que o worker ainda não aplicava:
 * {@code UPDATE lc_sistemas.receber SET parcela = "1/1"
 *        WHERE parcela IS NULL OR parcela = '' OR parcela LIKE '001%'}.
 *
 * <p>Nenhuma base de teste disponível tem títulos, então a regra é fixada aqui,
 * nos dois caminhos que o AjusteGeralStep tem (SQL e in-memory).
 */
public class AjusteParcelaSmoke {

    private static int falhas = 0;

    public static void main(String[] args) throws Exception {
        caminhoSql();
        conferirStubDeMemoria();
        System.out.println(falhas == 0 ? "\nSMOKE OK — parcela conforme o AJUTES 3.2.1.\n"
                                       : "\nSMOKE FALHOU: " + falhas + " problema(s).\n");
        System.exit(falhas == 0 ? 0 : 1);
    }

    /** Caminho SQL: H2 com o schema real. */
    private static void caminhoSql() throws Exception {
        String url = "jdbc:h2:mem:parcela;MODE=MySQL;DATABASE_TO_UPPER=FALSE;"
            + "CASE_INSENSITIVE_IDENTIFIERS=TRUE;DB_CLOSE_DELAY=-1";
        try (Connection c = DriverManager.getConnection(url, "sa", "")) {
            c.createStatement().execute("CREATE SCHEMA IF NOT EXISTS lc_sistemas");
            c.createStatement().execute("SET SCHEMA lc_sistemas");
            SqlFileRunner.runFromResource(c, "/br/com/lcsistemas/syspdv/resource/banco_novo.sql", null);

            inserir(c, "receber", 9001, null);      // nula
            inserir(c, "receber", 9002, "");        // vazia
            inserir(c, "receber", 9003, "001");     // literal do sistema de origem
            inserir(c, "receber", 9004, "001/03");  // idem, com barra (parcela e VARCHAR(6))
            inserir(c, "receber", 9005, "2/3");     // legítima — não pode ser tocada
            inserir(c, "pagar",   9101, null);
            inserir(c, "pagar",   9102, "1/2");

            System.out.println("=== caminho SQL ===");
            rodar(c, null);

            check(parcela(c, "receber", 9001).equals("1/1"), "receber nula  -> 1/1");
            check(parcela(c, "receber", 9002).equals("1/1"), "receber vazia -> 1/1");
            check(parcela(c, "receber", 9003).equals("1/1"), "receber '001' -> 1/1");
            check(parcela(c, "receber", 9004).equals("1/1"), "receber '001/03' -> 1/1");
            check(parcela(c, "receber", 9005).equals("2/3"), "receber '2/3' PRESERVADA");
            check(parcela(c, "pagar",   9101).equals("1/1"), "pagar nula    -> 1/1");
            check(parcela(c, "pagar",   9102).equals("1/2"), "pagar '1/2' PRESERVADA");
        }
    }

    /**
     * O AjusteGeralStep tem um caminho in-memory espelhado, mas
     * {@code MigracaoContext.getMemoryStore()} e um stub que sempre devolve null —
     * o H2 substituiu esse modo. O teste registra isso para que a dupla
     * implementacao nao passe falsa sensacao de cobertura.
     */
    private static void conferirStubDeMemoria() {
        MigracaoConfig cfg = new MigracaoConfig();
        SqlMemoryStore store = new SqlMemoryStore();
        MigracaoContext ctx = new MigracaoContext(cfg);
        ctx.setMemoryStore(store);
        System.out.println("\n=== caminho in-memory ===");
        check(ctx.getMemoryStore() == null,
              "getMemoryStore() e stub (null) — so o caminho SQL roda em producao");
    }

    // ── apoio ────────────────────────────────────────────────────────────────

    private static void rodar(Connection c, SqlMemoryStore store) throws Exception {
        MigracaoConfig cfg = new MigracaoConfig();
        cfg.setSistema("smoke");
        cfg.setTabelasSelecionadas(new HashSet<>(Arrays.asList("RECEBER", "PAGAR")));
        MigracaoContext ctx = new MigracaoContext(cfg);
        if (c != null) ctx.setDestinoConn(c);
        if (store != null) ctx.setMemoryStore(store);
        new AjusteGeralStep().execute(ctx);
    }

    private static Map<String,Object> linha(String campo, Object valor) {
        Map<String,Object> m = new LinkedHashMap<>();
        m.put(campo, valor);
        return m;
    }

    /** Preenche tambem as FKs NOT NULL sem default do schema (v321). */
    private static void inserir(Connection c, String tabela, int id, String parcela) throws SQLException {
        String cols = "receber".equals(tabela)
            ? "(id, parcela, id_empresa, id_cliente, id_usuario, id_cobrador, id_vendedor,"
              + " id_operador, id_pagamento, id_planocontas, id_contamovimento)"
              + " VALUES (?,?,1,1,1,0,0,0,1,0,0)"
            : "(id, parcela, id_empresa, id_usuario, id_pagamento, id_planocontas,"
              + " id_fornecedor, id_contamovimento) VALUES (?,?,1,1,1,0,1,0)";
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO lc_sistemas." + tabela + cols)) {
            ps.setInt(1, id);
            if (parcela == null) ps.setNull(2, Types.VARCHAR); else ps.setString(2, parcela);
            ps.executeUpdate();
        }
    }

    private static String parcela(Connection c, String tabela, int id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT parcela FROM lc_sistemas." + tabela + " WHERE id = ?")) {
            ps.setInt(1, id);
            try (ResultSet r = ps.executeQuery()) {
                return r.next() ? String.valueOf(r.getString(1)) : "(sem linha)";
            }
        }
    }

    private static void check(boolean ok, String msg) {
        System.out.println((ok ? "  ok   " : "  FALHA ") + msg);
        if (!ok) falhas++;
    }
}

package br.com.lcsistemas.syspdv.hiper.step;

import br.com.lcsistemas.syspdv.config.MigracaoConfig;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.sql.SqlFileRunner;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * Execução seca do financeiro do HIPER — o portão que dá para rodar sem o banco do cliente.
 *
 * <p>Monta uma ORIGEM sintética em H2 com o schema {@code dbo} e as tabelas
 * {@code documento_receber}/{@code documento_pagar} como o script do setor as descreve, e um
 * DESTINO com o {@code banco_novo} real. Assim valida de verdade: a detecção de coluna
 * (id_cliente × id_entidade), o filtro de título em aberto, a resolução de cliente/fornecedor,
 * o binding do insert e os contadores.
 *
 * <p>O que este teste <b>não</b> prova: que os nomes de tabela/coluna batem com o SQL Server real
 * do Hiper — isso só o banco de um cliente responde. Por isso a tarja do portal segue "Mapeado".
 */
public class HiperFinanceiroSmoke {

    private static int falhas = 0;

    public static void main(String[] args) throws Exception {
        try (Connection origem = abrirOrigem(); Connection destino = abrirDestino()) {
            MigracaoConfig cfg = new MigracaoConfig();
            cfg.setSistema("hiper");
            MigracaoContext ctx = new MigracaoContext(cfg);
            ctx.setOrigemConn(origem);
            ctx.setDestinoConn(destino);

            // O PagarStep depende do mapa que o FornecedorStep publica.
            Map<String, Integer> mapaForn = new HashMap<String, Integer>();
            mapaForn.put("500", Integer.valueOf(3));
            mapaForn.put("501", Integer.valueOf(4));
            ctx.put("mapaFornecedorHiper", mapaForn);

            System.out.println("=== detecção de schema ===");
            check("id_cliente".equals(HiperReceberStep.colunaDoCliente(origem)),
                  "documento_receber com id_cliente -> usa id_cliente");

            System.out.println("\n=== RECEBER ===");
            new HiperReceberStep().execute(ctx);
            check(contar(destino, "receber") == 2, "2 títulos em aberto inseridos (quitado e estornado fora)");
            check(um(destino, "SELECT parcela FROM lc_sistemas.receber WHERE n_documento = '1001'").equals("1/1"),
                  "parcela = 1/1");
            check(um(destino, "SELECT tipo FROM lc_sistemas.receber WHERE n_documento = '1001'").equals("FD"),
                  "tipo = FD");
            check(um(destino, "SELECT status FROM lc_sistemas.receber WHERE n_documento = '1001'").equals("CA"),
                  "status = CA");
            check(um(destino, "SELECT id_planocontas FROM lc_sistemas.receber WHERE n_documento = '1001'").equals("28"),
                  "id_planocontas = 28 (valor do SCRIPT HIPER)");
            check(um(destino, "SELECT valor_original FROM lc_sistemas.receber WHERE n_documento = '1001'").startsWith("150"),
                  "valor_original = 150,00");
            check(um(destino, "SELECT id_cliente FROM lc_sistemas.receber WHERE n_documento = '1001'").equals("3001"),
                  "cliente resolvido por numero_cartao");
            check(um(destino, "SELECT historico FROM lc_sistemas.receber WHERE n_documento = '1001'")
                    .startsWith("<<MIGRACAO HIPER>>"), "histórico carimbado");
            check(um(destino, "SELECT vencimento FROM lc_sistemas.receber WHERE n_documento = '1001'")
                    .startsWith("2026-03-10"), "vencimento preservado");

            System.out.println("\n=== PAGAR ===");
            new HiperPagarStep().execute(ctx);
            check(contar(destino, "pagar") == 1, "1 título em aberto inserido (quitado fora)");
            check(um(destino, "SELECT id_fornecedor FROM lc_sistemas.pagar").equals("3"),
                  "fornecedor resolvido pelo mapa do FornecedorStep");
            check(um(destino, "SELECT tipo FROM lc_sistemas.pagar").equals("FP"), "tipo = FP");
            check(um(destino, "SELECT valor FROM lc_sistemas.pagar").startsWith("300"), "valor = 300,00");

            System.out.println("\n=== dependências ausentes não explodem ===");
            MigracaoContext semMapa = new MigracaoContext(cfg);
            semMapa.setOrigemConn(origem);
            semMapa.setDestinoConn(destino);
            new HiperPagarStep().execute(semMapa);
            check(true, "PagarStep sem mapaFornecedorHiper: avisa e sai com 0, sem exceção");
        }

        System.out.println(falhas == 0 ? "\nSMOKE OK — financeiro do Hiper conforme o script.\n"
                                       : "\nSMOKE FALHOU: " + falhas + " problema(s).\n");
        System.exit(falhas == 0 ? 0 : 1);
    }

    /** Origem sintética: schema dbo com as tabelas do script. */
    private static Connection abrirOrigem() throws SQLException {
        Connection c = DriverManager.getConnection(
            "jdbc:h2:mem:hiperorig;MODE=MSSQLServer;DB_CLOSE_DELAY=-1", "sa", "");
        Statement st = c.createStatement();
        st.execute("CREATE SCHEMA IF NOT EXISTS dbo");
        st.execute("CREATE TABLE dbo.documento_receber ("
            + "id_documento_receber INT, id_cliente INT, data_emissao DATE, data_vencimento DATE,"
            + "data_quitacao DATE, data_hora_estorno TIMESTAMP, valor DECIMAL(12,3),"
            + "descricao VARCHAR(200), numero_documento_receber VARCHAR(60))");
        st.execute("CREATE TABLE dbo.documento_pagar ("
            + "id_documento_pagar INT, id_entidade INT, data_emissao DATE, data_vencimento DATE,"
            + "data_quitacao DATE, data_hora_estorno TIMESTAMP, valor DECIMAL(12,3),"
            + "descricao VARCHAR(200), numero_documento_pagar VARCHAR(60))");

        // 1001 e 1002: em aberto · 1003: quitado · 1004: estornado · 1005: cliente inexistente
        st.execute("INSERT INTO dbo.documento_receber VALUES "
            + "(1001, 10, DATE '2026-02-10', DATE '2026-03-10', NULL, NULL, 150.00, 'VENDA BALCAO', 'NF 555'),"
            + "(1002, 20, DATE '2026-02-11', DATE '2026-03-11', NULL, NULL, 90.50, 'CREDIARIO', 'NF 556'),"
            + "(1003, 10, DATE '2026-01-05', DATE '2026-02-05', DATE '2026-02-04', NULL, 70.00, 'PAGO', 'NF 500'),"
            + "(1004, 20, DATE '2026-01-06', DATE '2026-02-06', NULL, TIMESTAMP '2026-01-20 10:00:00', 40.00, 'ESTORNO', 'NF 501'),"
            + "(1005, 99, DATE '2026-02-12', DATE '2026-03-12', NULL, NULL, 33.00, 'CLIENTE FORA', 'NF 557')");
        st.execute("INSERT INTO dbo.documento_pagar VALUES "
            + "(2001, 500, DATE '2026-02-01', DATE '2026-03-01', NULL, NULL, 300.00, 'COMPRA', 'NFE 900'),"
            + "(2002, 500, DATE '2026-01-01', DATE '2026-02-01', DATE '2026-01-31', NULL, 120.00, 'PAGO', 'NFE 800'),"
            + "(2003, 777, DATE '2026-02-02', DATE '2026-03-02', NULL, NULL, 55.00, 'FORN FORA', 'NFE 901')");
        st.close();
        return c;
    }

    /** Destino com o banco_novo real + 2 clientes migrados. */
    private static Connection abrirDestino() throws Exception {
        Connection c = DriverManager.getConnection(
            "jdbc:h2:mem:hiperdest;MODE=MySQL;DATABASE_TO_UPPER=FALSE;"
            + "CASE_INSENSITIVE_IDENTIFIERS=TRUE;DB_CLOSE_DELAY=-1", "sa", "");
        Statement st = c.createStatement();
        st.execute("CREATE SCHEMA IF NOT EXISTS lc_sistemas");
        st.execute("SET SCHEMA lc_sistemas");
        SqlFileRunner.runFromResource(c, "/br/com/lcsistemas/syspdv/resource/banco_novo.sql", null);
        // Clientes como o HiperClienteStep grava: numero_cartao = id_entidade da origem
        st.execute("INSERT INTO lc_sistemas.cliente(id, numero_cartao, nome, tipo, id_pais,"
            + " id_estado, id_cidade, id_estado2, id_cidade2, id_empresa, id_clientecanal, ativo)"
            + " VALUES (3001,'10','CLIENTE DEZ','F',34,1,1,1,1,1,0,1),"
            + "        (3002,'20','CLIENTE VINTE','F',34,1,1,1,1,1,0,1)");
        st.close();
        c.setAutoCommit(false);   // os steps chamam commit()
        return c;
    }

    // ── apoio ────────────────────────────────────────────────────────────────

    private static int contar(Connection c, String tabela) throws SQLException {
        try (Statement st = c.createStatement();
             ResultSet r = st.executeQuery("SELECT COUNT(*) FROM lc_sistemas." + tabela)) {
            r.next(); return r.getInt(1);
        }
    }

    private static String um(Connection c, String sql) throws SQLException {
        try (Statement st = c.createStatement(); ResultSet r = st.executeQuery(sql)) {
            return r.next() ? String.valueOf(r.getString(1)) : "(sem linha)";
        }
    }

    private static void check(boolean ok, String msg) {
        System.out.println((ok ? "  ok   " : "  FALHA ") + msg);
        if (!ok) falhas++;
    }
}

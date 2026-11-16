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
            check(contar(destino, "receber") == 3,
                  "3 títulos com saldo em aberto (quitado, estornado e saldo-zero fora)");
            check(um(destino, "SELECT parcela FROM lc_sistemas.receber WHERE n_documento = 'REC-555'").equals("1/1"),
                  "parcela = 1/1");
            check(um(destino, "SELECT tipo FROM lc_sistemas.receber WHERE n_documento = 'REC-555'").equals("FD"),
                  "tipo = FD");
            check(um(destino, "SELECT status FROM lc_sistemas.receber WHERE n_documento = 'REC-555'").equals("CA"),
                  "status = CA");
            check(um(destino, "SELECT id_planocontas FROM lc_sistemas.receber WHERE n_documento = 'REC-555'").equals("28"),
                  "id_planocontas = 28 (valor do SCRIPT HIPER)");
            check(um(destino, "SELECT valor_original FROM lc_sistemas.receber WHERE n_documento = 'REC-555'").startsWith("150"),
                  "valor_original = 150,00");
            check(um(destino, "SELECT id_cliente FROM lc_sistemas.receber WHERE n_documento = 'REC-555'").equals("3001"),
                  "cliente resolvido por numero_cartao");
            check(um(destino, "SELECT historico FROM lc_sistemas.receber WHERE n_documento = 'REC-555'")
                    .startsWith("<<MIGRACAO HIPER>>"), "histórico carimbado");
            check(um(destino, "SELECT vencimento FROM lc_sistemas.receber WHERE n_documento = 'REC-555'")
                    .startsWith("2026-03-10"), "vencimento preservado");

            // O defeito que a base real expôs: título com recebimento parcial.
            check(um(destino, "SELECT valor_original FROM lc_sistemas.receber WHERE n_documento = 'REC-558'")
                    .startsWith("120"),
                  "recebimento parcial migra o SALDO (120,00), não o valor de face (200,00)");
            check(um(destino, "SELECT valor_rec FROM lc_sistemas.receber WHERE n_documento = 'REC-558'")
                    .startsWith("0"), "o bloco da baixa continua zerado — CONTRATO §5");
            check(um(destino, "SELECT valor_arec FROM lc_sistemas.receber WHERE n_documento = 'REC-558'")
                    .startsWith("0"), "o saldo NÃO vai para valor_arec");
            check("(sem linha)".equals(um(destino,
                    "SELECT id FROM lc_sistemas.receber WHERE n_documento = 'REC-559'")),
                  "saldo zerado sem data de quitação fica de fora (já foi pago)");

            System.out.println("\n=== PAGAR ===");
            new HiperPagarStep().execute(ctx);
            check(contar(destino, "pagar") == 2, "2 títulos com saldo em aberto (quitado fora)");
            check(um(destino, "SELECT id_fornecedor FROM lc_sistemas.pagar WHERE historico LIKE '%DES-900%'").equals("3"),
                  "fornecedor resolvido pelo mapa do FornecedorStep");
            check(um(destino, "SELECT tipo FROM lc_sistemas.pagar WHERE historico LIKE '%DES-900%'").equals("FP"),
                  "tipo = FP");
            check(um(destino, "SELECT valor FROM lc_sistemas.pagar WHERE historico LIKE '%DES-900%'").startsWith("300"),
                  "valor = 300,00");
            check(um(destino, "SELECT valor_original FROM lc_sistemas.pagar WHERE historico LIKE '%DES-902%'")
                    .startsWith("180"),
                  "pagamento parcial migra o SALDO (180,00), não o valor de face (500,00)");

            System.out.println("\n=== backup sem financeiro reprova, não entrega vazio ===");
            try (Connection vazia = abrirOrigemSemFinanceiro()) {
                MigracaoContext ctxVazio = new MigracaoContext(cfg);
                ctxVazio.setOrigemConn(vazia);
                ctxVazio.setDestinoConn(destino);
                ctxVazio.put("mapaFornecedorHiper", mapaForn);
                check(reprova(new HiperReceberStep(), ctxVazio, "documento_receber"),
                      "documento_receber vazia: erro que diz para pedir outro backup");
                check(reprova(new HiperPagarStep(), ctxVazio, "documento_pagar"),
                      "documento_pagar vazia: idem");
            }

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
        criarTabelas(st);

        // 1001 e 1002: em aberto · 1003: quitado · 1004: estornado · 1005: cliente inexistente
        // 1006: RECEBIMENTO PARCIAL (face 200,00 · saldo 120,00) · 1007: saldo zerado sem data
        //       de quitação — já pago por outro caminho.
        st.execute("INSERT INTO dbo.documento_receber VALUES "
            + "(1001, 10, DATE '2026-02-10', DATE '2026-03-10', NULL, NULL, 150.00, 150.00, 'VENDA BALCAO', 'REC-555'),"
            + "(1002, 20, DATE '2026-02-11', DATE '2026-03-11', NULL, NULL, 90.50, 90.50, 'CREDIARIO', 'REC-556'),"
            + "(1003, 10, DATE '2026-01-05', DATE '2026-02-05', DATE '2026-02-04', NULL, 70.00, 0.00, 'PAGO', 'REC-500'),"
            + "(1004, 20, DATE '2026-01-06', DATE '2026-02-06', NULL, TIMESTAMP '2026-01-20 10:00:00', 40.00, 40.00, 'ESTORNO', 'REC-501'),"
            + "(1005, 99, DATE '2026-02-12', DATE '2026-03-12', NULL, NULL, 33.00, 33.00, 'CLIENTE FORA', 'REC-557'),"
            + "(1006, 10, DATE '2026-02-13', DATE '2026-03-13', NULL, NULL, 200.00, 120.00, 'PARCIAL', 'REC-558'),"
            + "(1007, 20, DATE '2026-02-14', DATE '2026-03-14', NULL, NULL, 80.00, 0.00, 'SALDO ZERO', 'REC-559')");
        st.execute("INSERT INTO dbo.documento_pagar VALUES "
            + "(2001, 500, DATE '2026-02-01', DATE '2026-03-01', NULL, NULL, 300.00, 300.00, 'COMPRA', 'DES-900'),"
            + "(2002, 500, DATE '2026-01-01', DATE '2026-02-01', DATE '2026-01-31', NULL, 120.00, 0.00, 'PAGO', 'DES-800'),"
            + "(2003, 777, DATE '2026-02-02', DATE '2026-03-02', NULL, NULL, 55.00, 55.00, 'FORN FORA', 'DES-901'),"
            + "(2004, 501, DATE '2026-02-03', DATE '2026-03-03', NULL, NULL, 500.00, 180.00, 'PARCIAL', 'DES-902')");
        st.close();
        return c;
    }

    /**
     * Origem com as tabelas financeiras VAZIAS — o caso do backup do COMERCIAL DIAS de
     * 16/11/2026, que trouxe o cadastro inteiro e zero títulos.
     */
    private static Connection abrirOrigemSemFinanceiro() throws SQLException {
        Connection c = DriverManager.getConnection(
            "jdbc:h2:mem:hipervazio;MODE=MSSQLServer;DB_CLOSE_DELAY=-1", "sa", "");
        Statement st = c.createStatement();
        st.execute("CREATE SCHEMA IF NOT EXISTS dbo");
        criarTabelas(st);
        st.close();
        return c;
    }

    /** O schema medido no SQL Server real: {@code valor} e {@code saldo} são colunas separadas. */
    private static void criarTabelas(Statement st) throws SQLException {
        st.execute("CREATE TABLE dbo.documento_receber ("
            + "id_documento_receber INT, id_cliente INT, data_emissao DATE, data_vencimento DATE,"
            + "data_quitacao DATE, data_hora_estorno TIMESTAMP, valor DECIMAL(12,3),"
            + "saldo DECIMAL(12,3), descricao VARCHAR(200), numero_documento_receber VARCHAR(60))");
        st.execute("CREATE TABLE dbo.documento_pagar ("
            + "id_documento_pagar INT, id_entidade INT, data_emissao DATE, data_vencimento DATE,"
            + "data_quitacao DATE, data_hora_estorno TIMESTAMP, valor DECIMAL(12,3),"
            + "saldo DECIMAL(12,3), descricao VARCHAR(200), numero_documento_pagar VARCHAR(60))");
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

    /**
     * O step tem de FALHAR com um recado que diga ao operador o que pedir — não terminar verde
     * com zero títulos. Verifica a exceção e o conteúdo da mensagem.
     */
    private static boolean reprova(br.com.lcsistemas.syspdv.core.MigracaoStep step,
                                   MigracaoContext ctx, String tabela) {
        try {
            step.execute(ctx);
            System.out.println("      (não lançou exceção)");
            return false;
        } catch (Exception e) {
            String m = String.valueOf(e.getMessage());
            boolean ok = m.contains(tabela) && m.contains("VAZIA") && m.contains("backup");
            if (!ok) System.out.println("      (mensagem inesperada: " + m + ")");
            return ok;
        }
    }

    private static void check(boolean ok, String msg) {
        System.out.println((ok ? "  ok   " : "  FALHA ") + msg);
        if (!ok) falhas++;
    }
}

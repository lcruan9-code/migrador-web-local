package br.com.lcsistemas.syspdv.step.ajuste;

import br.com.lcsistemas.syspdv.config.MigracaoConfig;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.sql.SqlFileRunner;
import br.com.lcsistemas.syspdv.step.AjusteGeralStep;

import java.sql.*;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Guarda de PARIDADE entre os dois caminhos de ajuste do destino.
 *
 * <p>A maioria dos sistemas roda o {@link AjusteGeralStep} consolidado, mas as origens
 * <b>SYSPDV</b> e <b>HOST/HOTLINE</b> rodam os ajustes granulares ({@link AjusteProdutoStep} e
 * companhia). Quando uma coluna nova entra só no consolidado, esses dois caminhos entregam
 * produto com campo nulo — foi assim que {@code pode_saneamento_fiscal} chegou nulo no cliente.
 *
 * <p>O teste sobe DOIS bancos H2 com o schema real, insere o MESMO produto cru nos dois,
 * roda um step em cada e falha se existir coluna que o consolidado preenche e o granular
 * deixa nula. Também confere o bootstrap do {@code banco_novo.sql} (contagem de tabelas).
 *
 * <p>Uso: {@code java -cp "bin;lib/*" br.com.lcsistemas.syspdv.step.ajuste.AjusteParidadeSmoke}
 */
public class AjusteParidadeSmoke {

    private static int falhas = 0;

    /** Quantas tabelas o {@code banco_novo.sql} cria. Subir junto com o espelho do schema. */
    private static final int TABELAS_DO_SCHEMA = 240;

    public static void main(String[] args) throws Exception {
        System.out.println("=== bootstrap do schema (banco_novo.sql) ===");
        try (Connection a = novoH2("paridade_geral");
             Connection b = novoH2("paridade_granular")) {

            // Eram 235 até a v3.2.1 do LC; a 3.2.1_17 (03/11/2026) trouxe ctedocantdoc,
            // ctedocantemi e lcpaynsu. O número fica travado de propósito: schema que
            // bootstrapa com menos tabela do que devia é bootstrap que falhou pela metade,
            // e sem esta linha isso passa despercebido.
            check(contaTabelas(a) == TABELAS_DO_SCHEMA,
                  "schema com " + TABELAS_DO_SCHEMA + " tabelas (H2 A): " + contaTabelas(a));
            check(contaTabelas(a) == contaTabelas(b), "os dois bancos bootstraparam igual");

            inserirProdutoCru(a);
            inserirProdutoCru(b);

            System.out.println("=== rodando os dois caminhos de ajuste ===");
            new AjusteGeralStep().execute(ctx(a));
            new AjusteProdutoStep().execute(ctx(b));

            Map<String, String> geral    = lerProduto(a);
            Map<String, String> granular = lerProduto(b);

            check("S".equals(geral.get("pode_saneamento_fiscal")),
                  "AjusteGeralStep: pode_saneamento_fiscal = S (veio " + geral.get("pode_saneamento_fiscal") + ")");
            check("S".equals(granular.get("pode_saneamento_fiscal")),
                  "AjusteProdutoStep: pode_saneamento_fiscal = S (veio " + granular.get("pode_saneamento_fiscal") + ")");

            // Coluna nova do espelho v3.2.1_18. Vai 'N', e NAO 'S' como as irmas: o
            // fornecedor do produto migrado veio do sistema antigo e nao deve ser trocado
            // sozinho pela rotina de compra do LC (decisao do Ruan, 06/11/2026). O valor
            // esta travado aqui de proposito — 'S' por engano ligaria o comportamento em
            // todo cadastro migrado, nos 70+ sistemas de uma vez.
            check("N".equals(geral.get("pode_atualizar_fornecedor")),
                  "AjusteGeralStep: pode_atualizar_fornecedor = N (veio "
                  + geral.get("pode_atualizar_fornecedor") + ")");
            check("N".equals(granular.get("pode_atualizar_fornecedor")),
                  "AjusteProdutoStep: pode_atualizar_fornecedor = N (veio "
                  + granular.get("pode_atualizar_fornecedor") + ")");

            List<String> soNoGeral = new ArrayList<>();
            for (Map.Entry<String, String> e : geral.entrySet()) {
                if (e.getValue() != null && granular.get(e.getKey()) == null) soNoGeral.add(e.getKey());
            }
            check(soNoGeral.isEmpty(), "nenhuma coluna preenchida só pelo consolidado" +
                  (soNoGeral.isEmpty() ? "" : " — pendentes no granular: " + soNoGeral));
        }
        System.out.println(falhas == 0 ? "\nSMOKE OK\n" : "\nSMOKE FALHOU: " + falhas + " problema(s).\n");
        System.exit(falhas == 0 ? 0 : 1);
    }

    // ── Infra ─────────────────────────────────────────────────────────────────

    private static Connection novoH2(String nome) throws Exception {
        Connection c = DriverManager.getConnection("jdbc:h2:mem:" + nome
            + ";MODE=MySQL;DATABASE_TO_UPPER=FALSE;CASE_INSENSITIVE_IDENTIFIERS=TRUE;DB_CLOSE_DELAY=-1", "sa", "");
        c.createStatement().execute("CREATE SCHEMA IF NOT EXISTS lc_sistemas");
        c.createStatement().execute("SET SCHEMA lc_sistemas");
        SqlFileRunner.runFromResource(c, "/br/com/lcsistemas/syspdv/resource/banco_novo.sql", null);
        return c;
    }

    private static MigracaoContext ctx(Connection destino) {
        MigracaoConfig cfg = new MigracaoConfig();
        cfg.setSistema("smoke");
        MigracaoContext ctx = new MigracaoContext(cfg);
        ctx.setDestinoConn(destino);
        return ctx;
    }

    /** Produto "cru": só o obrigatório preenchido — todo o resto fica nulo de propósito. */
    private static void inserirProdutoCru(Connection c) throws SQLException {
        try (Statement st = c.createStatement()) {
            st.execute("INSERT INTO lc_sistemas.produto(id, id_empresa, nome, estoque) "
                     + "VALUES (900001, 1, 'PRODUTO SMOKE', 3.500)");
        }
    }

    private static Map<String, String> lerProduto(Connection c) throws SQLException {
        Map<String, String> out = new LinkedHashMap<>();
        try (Statement st = c.createStatement();
             ResultSet r = st.executeQuery("SELECT * FROM lc_sistemas.produto WHERE id = 900001")) {
            ResultSetMetaData md = r.getMetaData();
            if (!r.next()) { check(false, "produto do smoke desapareceu"); return out; }
            for (int i = 1; i <= md.getColumnCount(); i++) {
                out.put(md.getColumnLabel(i).toLowerCase(), r.getString(i));
            }
        }
        return out;
    }

    private static int contaTabelas(Connection c) throws SQLException {
        try (Statement st = c.createStatement();
             ResultSet r = st.executeQuery("SELECT COUNT(*) FROM INFORMATION_SCHEMA.TABLES "
                 + "WHERE TABLE_TYPE = 'BASE TABLE' AND UPPER(TABLE_SCHEMA) = 'LC_SISTEMAS'")) {
            r.next();
            return r.getInt(1);
        }
    }

    private static void check(boolean ok, String msg) {
        System.out.println((ok ? "  ok   " : "  FALHA ") + msg);
        if (!ok) falhas++;
    }
}

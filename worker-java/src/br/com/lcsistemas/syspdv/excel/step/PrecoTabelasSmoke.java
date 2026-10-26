package br.com.lcsistemas.syspdv.excel.step;

import br.com.lcsistemas.syspdv.config.MigracaoConfig;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.sql.SqlFileRunner;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * As quatro tabelas de preço do modo planilha chegam inteiras ao destino.
 *
 * <p><b>O defeito que isto trava</b> (26/10/2026): havia uma regra de "preço duplicado" que
 * zerava {@code preco_venda2/3/4} quando o valor era igual ao {@code preco_venda} ou a outra
 * tabela. O sintoma na mão do operador era "subo quatro preços e o 2 não vai, só o 3" — o
 * caso em que o preço 2 da planilha era igual ao preço de venda.
 *
 * <p>A regra faz sentido migrando de BANCO, onde muitos sistemas preenchem as quatro tabelas
 * com o mesmo número por padrão. No modo PLANILHA não: a coluna só chega aqui porque o
 * operador a <b>mapeou</b> na tela. Dado deliberado não se descarta em silêncio.
 *
 * <p>Roda o caminho real — {@code ExcelProdutoStep} e depois {@code ExcelAjusteGeralStep} —
 * sobre um H2 com o schema de produção, porque o defeito morava no ajuste e não no INSERT.
 */
public class PrecoTabelasSmoke {

    static int falhas = 0;

    public static void main(String[] args) throws Exception {
        Class.forName("org.h2.Driver");
        try (Connection my = DriverManager.getConnection("jdbc:h2:mem:precotabelas;MODE=MySQL;"
                + "DATABASE_TO_UPPER=FALSE;CASE_INSENSITIVE_IDENTIFIERS=TRUE;DB_CLOSE_DELAY=-1",
                "sa", "")) {
            my.setAutoCommit(false);
            my.createStatement().execute("CREATE SCHEMA IF NOT EXISTS lc_sistemas");
            my.createStatement().execute("SET SCHEMA lc_sistemas");
            SqlFileRunner.runFromResource(my,
                    "/br/com/lcsistemas/syspdv/resource/banco_novo.sql", null);
            my.commit();

            List<Map<String, String>> regs = new ArrayList<>();
            regs.add(produto("TODOS DIFERENTES", "10,00", "9,00",  "8,00", "7,00"));
            regs.add(produto("P2 IGUAL AO 1",    "10,00", "10,00", "8,00", "7,00"));
            regs.add(produto("P2 IGUAL AO P3",   "10,00", "9,00",  "9,00", "7,00"));
            regs.add(produto("SO O SEGUNDO",     "10,00", "9,00",  "",     ""));

            MigracaoConfig cfg = new MigracaoConfig();
            cfg.setRegimeTributario("SIMPLES");
            MigracaoContext ctx = new MigracaoContext(cfg);
            ctx.setDestinoConn(my);
            ctx.put("excelRegistros", regs);

            new ExcelUnidadeStep().execute(ctx);
            new ExcelProdutoStep().execute(ctx);
            my.commit();
            new ExcelAjusteGeralStep().execute(ctx);
            my.commit();

            Map<String, double[]> fim = new LinkedHashMap<>();
            try (Statement st = my.createStatement();
                 ResultSet rs = st.executeQuery("SELECT nome, preco_venda, preco_venda2, "
                         + "preco_venda3, preco_venda4 FROM lc_sistemas.produto")) {
                while (rs.next()) {
                    fim.put(rs.getString(1), new double[]{
                            rs.getDouble(2), rs.getDouble(3), rs.getDouble(4), rs.getDouble(5) });
                }
            }

            check(fim.size() == 4, "os 4 produtos entraram");
            conferir(fim, "TODOS DIFERENTES", 10, 9, 8, 7);
            // O coracao do defeito: preco 2 igual ao preco de venda NAO pode sumir.
            conferir(fim, "P2 IGUAL AO 1",    10, 10, 8, 7);
            conferir(fim, "P2 IGUAL AO P3",   10, 9,  9, 7);
            // O que o operador NAO mapeou continua zerado — isso e' o esperado.
            conferir(fim, "SO O SEGUNDO",     10, 9,  0, 0);

            System.out.println(falhas == 0
                    ? "\nSMOKE OK - as 4 tabelas de preco da planilha chegam inteiras.\n"
                    : "\nSMOKE FALHOU: " + falhas + " problema(s).\n");
            System.exit(falhas == 0 ? 0 : 1);
        }
    }

    private static Map<String, String> produto(String nome, String v,
                                               String p2, String p3, String p4) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("nome", nome);
        m.put("codigo", String.valueOf(Math.abs(nome.hashCode())));
        m.put("preco_custo", "1,00");
        m.put("preco_venda", v);
        m.put("preco_venda2", p2);
        m.put("preco_venda3", p3);
        m.put("preco_venda4", p4);
        m.put("estoque", "10");
        m.put("unidade", "UN");
        return m;
    }

    private static void conferir(Map<String, double[]> fim, String nome,
                                 double v, double p2, double p3, double p4) {
        double[] r = fim.get(nome);
        if (r == null) { check(false, nome + ": produto nao encontrado"); return; }
        check(igual(r[0], v) && igual(r[1], p2) && igual(r[2], p3) && igual(r[3], p4),
                nome + ": venda=" + v + " p2=" + p2 + " p3=" + p3 + " p4=" + p4
                      + "  (veio " + r[0] + " / " + r[1] + " / " + r[2] + " / " + r[3] + ")");
    }

    private static boolean igual(double a, double b) { return Math.abs(a - b) < 0.0001; }

    private static void check(boolean ok, String msg) {
        System.out.println((ok ? "  ok   " : "FALHA ") + msg);
        if (!ok) falhas++;
    }
}

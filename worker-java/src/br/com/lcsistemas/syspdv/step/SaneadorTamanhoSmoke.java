package br.com.lcsistemas.syspdv.step;

import br.com.lcsistemas.syspdv.sql.SqlFileRunner;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;

/**
 * Smoke do saneamento de tamanho de campo.
 *
 * <p>Caso real (job 48215651, SYSPDV): {@code cliente.rg} recebeu
 * {@code '0000000000000000000'} (19 caracteres) numa coluna VARCHAR(17) e o
 * banco rejeitou o cadastro inteiro — dois clientes ficaram fora da migração
 * por causa de um campo secundário. Aqui provamos que o registro ENTRA e que o
 * valor é ajustado, não silenciado.
 */
public class SaneadorTamanhoSmoke {

    private static int falhas = 0;

    public static void main(String[] args) throws Exception {
        ajusteDoValor();
        parsingDoInsert();
        insertRealNoH2();
        System.out.println(falhas == 0 ? "\nSMOKE OK — valores longos sao ajustados, nao rejeitados.\n"
                                       : "\nSMOKE FALHOU: " + falhas + " problema(s).\n");
        System.exit(falhas == 0 ? 0 : 1);
    }

    // ── 1. escada de degradação ───────────────────────────────────────────────

    private static void ajusteDoValor() {
        System.out.println("=== ajuste do valor ===");
        check("ABC".equals(SaneadorTamanho.ajustar("ABC", 17)), "valor que ja cabe fica intacto");
        check("".equals(SaneadorTamanho.ajustar("0000000000000000000", 17)),
              "RG so' de zeros (19) -> vazio (padding nao e' informacao)");
        check("12345678901234567".equals(SaneadorTamanho.ajustar("123.456.789.012.345.67", 17)),
              "documento com pontuacao -> so' digitos");
        check("12345678901234567".equals(SaneadorTamanho.ajustar("0012345678901234567", 17)),
              "zeros a esquerda removidos antes de cortar");
        check("JOAO DA SILVA".equals(SaneadorTamanho.ajustar("JOAO   DA    SILVA", 13)),
              "espaco duplicado colapsado");
        check("JOAO DA S".equals(SaneadorTamanho.ajustar("JOAO DA SILVA", 9)),
              "ultimo caso: corta");
        check(SaneadorTamanho.ajustar(null, 5) == null, "null continua null");
        check("12345678901234567".equals(SaneadorTamanho.ajustar("123456789012345678", 17)),
              "numero sem zeros/pontos e' cortado (nunca perde a linha)");
    }

    // ── 2. mapeamento "?" -> coluna ───────────────────────────────────────────

    private static void parsingDoInsert() {
        System.out.println("\n=== parsing do INSERT ===");
        SaneadorTamanho.Insert ins = SaneadorTamanho.parseInsert(
            "INSERT INTO lc_sistemas.cliente(nome,rg,ie,id_pais,id_empresa) VALUES (?,?,?,34,1)");
        check(ins != null, "INSERT reconhecido");
        if (ins == null) return;
        check("lc_sistemas.cliente".equals(ins.tabela), "tabela = lc_sistemas.cliente");
        check("nome".equals(ins.colunaPorParametro.get(1)), "?1 -> nome");
        check("rg".equals(ins.colunaPorParametro.get(2)),   "?2 -> rg");
        check("ie".equals(ins.colunaPorParametro.get(3)),   "?3 -> ie");
        check(ins.colunaPorParametro.get(4) == null, "literais do fim nao viram parametro");

        check(SaneadorTamanho.parseInsert("UPDATE lc_sistemas.cliente SET nome=?") == null,
              "UPDATE nao e' tocado");
    }

    // ── 3. INSERT de verdade contra o schema real ─────────────────────────────

    private static void insertRealNoH2() throws Exception {
        System.out.println("\n=== INSERT real (H2 + banco_novo.sql) ===");
        SaneadorTamanho.limparCaches();
        String url = "jdbc:h2:mem:saneador;MODE=MySQL;DATABASE_TO_UPPER=FALSE;"
                   + "CASE_INSENSITIVE_IDENTIFIERS=TRUE;DB_CLOSE_DELAY=-1";
        try (Connection c = DriverManager.getConnection(url, "sa", "")) {
            c.createStatement().execute("CREATE SCHEMA IF NOT EXISTS lc_sistemas");
            c.createStatement().execute("SET SCHEMA lc_sistemas");
            SqlFileRunner.runFromResource(c, "/br/com/lcsistemas/syspdv/resource/banco_novo.sql", null);

            String sql = "INSERT INTO lc_sistemas.cliente(id,nome,razao_social,rg,tipo,"
                       + "id_cidade,id_cidade2,id_estado,id_estado2,id_pais,id_clientecanal,id_empresa)"
                       + " VALUES (?,?,?,?,?,?,?,?,?,34,0,1)";
            PreparedStatement cru = c.prepareStatement(sql);
            PreparedStatement pst = SaneadorTamanho.envolver(c, cru, sql, "SmokeStep");
            check(pst != cru, "statement envolvido pelo saneador");

            pst.setInt(1, 90001);
            pst.setString(2, "CLIENTE COM RG GIGANTE");
            pst.setString(3, "CLIENTE COM RG GIGANTE");
            pst.setString(4, "0000000000000000000");   // 19 chars, coluna e' VARCHAR(17)
            pst.setString(5, "F");
            pst.setInt(6, 1); pst.setInt(7, 1); pst.setInt(8, 5); pst.setInt(9, 5);
            int n = pst.executeUpdate();               // antes: SQLException, cliente perdido
            check(n == 1, "cliente inserido (registro MANTIDO)");
            pst.close();

            try (Statement st = c.createStatement();
                 ResultSet rs = st.executeQuery("SELECT rg, nome FROM lc_sistemas.cliente WHERE id = 90001")) {
                check(rs.next(), "cliente encontrado no destino");
                check("".equals(rs.getString(1)), "rg ajustado para vazio (era so' zeros)");
                check("CLIENTE COM RG GIGANTE".equals(rs.getString(2)), "demais campos preservados");
            }

            // o ajuste tem que aparecer no log do step — tratado, nao escondido
            SaneadorTamanho.resumir("SmokeStep");
            System.out.println("  (a linha acima com 'Saneamento:' e' o aviso no log do portal)");
        }
    }

    // ── util ──────────────────────────────────────────────────────────────────

    private static void check(boolean ok, String descricao) {
        System.out.println((ok ? "  [OK]   " : "  [FALHA] ") + descricao);
        if (!ok) falhas++;
    }
}

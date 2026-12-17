package br.com.lcsistemas.syspdv.hiper.step;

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
 * Execução seca do {@link HiperProdutoStep} — prova a regra "um produto por código de
 * barras" sem precisar do SQL Server do cliente.
 *
 * <p>Monta uma ORIGEM sintética em H2 com o schema {@code dbo} do HIPER (produto,
 * produto_variacao, produto_sinonimo, saldo_estoque, unidade_medida) e um DESTINO com o
 * {@code banco_novo} real, roda o step de verdade e confere o que entrou em
 * {@code lc_sistemas.produto}. Mesmo padrão do {@link HiperFinanceiroSmoke}.
 *
 * <p>REGRA DO RUAN, 17/12/2026: o produto do HIPER com mais de um código de barras vira um
 * produto do LC por código de barras, com o <b>mesmo estoque</b> em cada. O caso do relato é
 * o 4740 MUCILON MULTICEREAIS NESTLE SACHE 360G, com 7891000035832 e 7891000356890.
 *
 * <p>O que este smoke <b>não</b> prova: os números do backup de um cliente — só o banco real
 * responde quantos produtos ganham linha a mais.
 */
public class HiperProdutoBarrasSmoke {

    private static int falhas = 0;

    public static void main(String[] args) throws Exception {
        Connection origem = null, destino = null;
        try {
            origem  = abrirOrigem();
            destino = abrirDestino();

            MigracaoConfig cfg = new MigracaoConfig();
            cfg.setSistema("hiper");
            MigracaoContext ctx = new MigracaoContext(cfg);
            ctx.setOrigemConn(origem);
            ctx.setDestinoConn(destino);

            new HiperProdutoStep().execute(ctx);

            List<String[]> linhas = lerProdutos(destino);
            System.out.println("=== o que entrou em lc_sistemas.produto ===");
            for (String[] l : linhas) {
                System.out.printf("  codigo=%-6s barras=%-15s estoque=%-10s nome=%s%n",
                                  l[0], l[1], l[2], l[3]);
            }

            System.out.println("\n=== conferencias ===");
            // 4740 tem 2 EANs validos + o codigo interno "4740": 2 linhas, nao 1 nem 3.
            List<String[]> mucilon = so(linhas, "4740");
            check(mucilon.size() == 2, "MUCILON virou 2 produtos, um por EAN (veio " + mucilon.size() + ")");
            check(temBarras(mucilon, "7891000035832"), "MUCILON tem a linha do 7891000035832");
            check(temBarras(mucilon, "7891000356890"), "MUCILON tem a linha do 7891000356890");
            check(!temBarras(mucilon, "4740"), "o codigo interno 4740 NAO virou produto");
            // "estoque igual em cada" — decisao do Ruan; a soma no destino fica maior que a
            // da origem de proposito.
            check(mucilon.size() == 2
                  && mucilon.get(0)[2].equals(mucilon.get(1)[2])
                  && Double.parseDouble(mucilon.get(0)[2]) == 7.0,
                  "as 2 linhas do MUCILON levam o MESMO estoque da origem (7)");
            check(mucilon.size() == 2 && mucilon.get(0)[3].equals(mucilon.get(1)[3]),
                  "as 2 linhas do MUCILON tem o mesmo nome");

            // Produto com um EAN so' continua com uma linha.
            check(so(linhas, "10310").size() == 1, "produto de 1 EAN continua com 1 linha");
            check(temBarras(so(linhas, "10310"), "7896557308187"), "e' o EAN, nao o codigo interno");

            // Sem nenhum GTIN valido: 1 linha. O corretor do AjusteGeral decide o campo.
            check(so(linhas, "900").size() == 1, "produto sem GTIN valido continua com 1 linha");

            // EAN com digito verificador errado nao pode criar produto repetido.
            List<String[]> dvErrado = so(linhas, "901");
            check(dvErrado.size() == 1, "EAN com DV errado nao gera 2a linha (veio " + dvErrado.size() + ")");
            check(temBarras(dvErrado, "7891000035832"), "ficou o EAN valido, nao o de DV errado");

            // Produto sem sinonimo nenhum nao pode sumir.
            check(so(linhas, "902").size() == 1, "produto sem codigo de barras nao sumiu");

            // Produto sem codigo e sem referencia cai no id_produto — ver HiperVariante.
            check(so(linhas, "6").size() == 1, "produto sem codigo nem referencia recebeu o id_produto");

            // O mesmo GTIN com e sem zero de enchimento e' UM codigo de barras.
            List<String[]> tucupi = so(linhas, "7363");
            check(tucupi.size() == 1,
                  "GTIN com e sem zero a esquerda gera UMA linha (veio " + tucupi.size() + ")");

            // 7 produtos na origem, um deles (o MUCILON) com 2 EANs: 2+1+1+1+1+1+1.
            check(linhas.size() == 8, "total de linhas = 8 (veio " + linhas.size() + ")");

            System.out.println(falhas == 0
                ? "\nSMOKE OK - um produto por codigo de barras, estoque igual em cada.\n"
                : "\nSMOKE FALHOU: " + falhas + " problema(s).\n");
            System.exit(falhas == 0 ? 0 : 1);
        } finally {
            fechar(origem); fechar(destino);
        }
    }

    // ── origem sintética (schema dbo do HIPER) ──────────────────────────────

    private static Connection abrirOrigem() throws SQLException {
        Connection c = DriverManager.getConnection(
            "jdbc:h2:mem:hiperprodorig;MODE=MSSQLServer;DB_CLOSE_DELAY=-1", "sa", "");
        Statement st = c.createStatement();
        st.execute("CREATE SCHEMA IF NOT EXISTS dbo");
        st.execute("CREATE TABLE dbo.produto ("
            + "id_produto INT, codigo VARCHAR(30), nome VARCHAR(200), situacao INT, "
            + "preco_custo DECIMAL(18,4), preco_aquisicao DECIMAL(18,4), "
            + "preco_venda DECIMAL(18,4), preco_minimo_venda DECIMAL(18,4), "
            + "id_hierarquia_produto INT, id_marca_produto INT, id_unidade_medida INT, "
            + "id_ncm VARCHAR(30), id_entidade_fornecedor INT, "
            + "referencia_interna_produto VARCHAR(60), data_hora_cadastro TIMESTAMP)");
        st.execute("CREATE TABLE dbo.produto_variacao ("
            + "id_produto INT, id_variacao INT, nome VARCHAR(60), nome_variacao_b VARCHAR(60), "
            + "referencia_interna_variacao VARCHAR(60), id_item_tabela_variacao_a INT, excluido INT)");
        st.execute("CREATE TABLE dbo.produto_sinonimo ("
            + "id_produto INT, id_variacao INT, codigo_barras VARCHAR(45), excluido INT)");
        st.execute("CREATE TABLE dbo.saldo_estoque ("
            + "id_produto INT, id_variacao INT, id_endereco_estoque INT, "
            + "quantidade DECIMAL(18,4), excluido INT)");
        st.execute("CREATE TABLE dbo.unidade_medida ("
            + "id_unidade_medida INT, sigla VARCHAR(10), nome VARCHAR(40), unidade_medida_pesavel INT)");

        st.execute("INSERT INTO dbo.unidade_medida VALUES (1,'UN','UNIDADE',0), (16,'KG','QUILO',1)");

        // 4740 MUCILON: o caso do relato — 2 EANs + o codigo interno como sinonimo.
        // 10310 BONECA: 1 EAN + codigo interno (o caso de 18/09/2026).
        // 900: so' codigo interno, nenhum GTIN.
        // 901: 1 EAN valido + 1 EAN com digito verificador errado.
        // 902: nenhum sinonimo.
        st.execute("INSERT INTO dbo.produto VALUES "
            + "(1, '4740',  'MUCILON MULTICEREAIS NESTLE SACHE 360G', 1, 10.0, 11.0, 19.90, 18.0, 1, 1, 1, '1901.10.10', NULL, 'REF4740', NULL),"
            + "(2, '10310', 'BONECA MANDINHA NA BANHEIRA',            1,  5.0,  6.0, 49.90, 45.0, 1, 1, 1, '9503.00.10', NULL, '',        NULL),"
            + "(3, '900',   'PRODUTO SEM EAN',                        1,  1.0,  1.0,  2.50,  2.0, 1, 1, 1, '1901.10.10', NULL, '',        NULL),"
            + "(4, '901',   'PRODUTO COM EAN TORTO',                  1,  1.0,  1.0,  3.50,  3.0, 1, 1, 1, '1901.10.10', NULL, '',        NULL),"
            + "(5, '902',   'PRODUTO SEM SINONIMO',                   1,  1.0,  1.0,  4.50,  4.0, 1, 1, 1, '1901.10.10', NULL, '',        NULL),"
            // codigo E referencia vazios: no backup de 16/12/2026 isso era 7.342 de 7.355
            // linhas, todas indo para o LC sem codigo. Agora cai no id_produto (= 6).
            + "(6, '',      'PRODUTO SEM CODIGO NENHUM',              1,  1.0,  1.0,  6.50,  6.0, 1, 1, 1, '1901.10.10', NULL, '',        NULL),"
            // O mesmo UPC-A com e sem zero de enchimento: e' UM codigo de barras, nao dois.
            // Caso real do produto 7363 (MOLHO DE TUCUPI) no backup de 16/12/2026.
            + "(7, '7363',  'MOLHO DE TUCUPI 330ML PAI DEGUA',        1,  1.0,  1.0,  7.50,  7.0, 1, 1, 1, '1901.10.10', NULL, '',        NULL)");
        st.execute("INSERT INTO dbo.produto_variacao VALUES "
            + "(1, 10, 'Diversos', NULL, NULL, NULL, 0),"
            + "(2, 20, 'Diversos', NULL, NULL, NULL, 0),"
            + "(3, 30, 'Diversos', NULL, NULL, NULL, 0),"
            + "(4, 40, 'Diversos', NULL, NULL, NULL, 0),"
            + "(5, 50, 'Diversos', NULL, NULL, NULL, 0),"
            + "(6, 60, 'Diversos', NULL, NULL, NULL, 0),"
            + "(7, 70, 'Diversos', NULL, NULL, NULL, 0)");
        // O codigo interno vem ANTES do EAN de proposito: era assim que o produto ia para o
        // LC com o codigo interno no campo de barras (relato de 18/09/2026).
        st.execute("INSERT INTO dbo.produto_sinonimo VALUES "
            + "(1, 10, '4740',          0),"
            + "(1, 10, '7891000035832', 0),"
            + "(1, 10, '7891000356890', 0),"
            + "(2, 20, '10310',         0),"
            + "(2, 20, '7896557308187', 0),"
            + "(3, 30, '900',           0),"
            + "(4, 40, '7891000035833', 0),"   // digito verificador errado
            + "(4, 40, '7891000035832', 0),"
            + "(7, 70, '0619205609668', 0),"
            + "(7, 70, '619205609668',  0),"
            + "(7, 70, '7363',          0)");
        st.execute("INSERT INTO dbo.saldo_estoque VALUES "
            + "(1, 10, 2, 7.0,  0),"
            + "(2, 20, 2, 3.0,  0),"
            + "(3, 30, 2, 1.0,  0),"
            + "(4, 40, 2, 2.0,  0),"
            + "(5, 50, 2, 5.0,  0),"
            + "(6, 60, 2, 6.0,  0),"
            + "(7, 70, 2, 9.0,  0)");
        st.close();
        return c;
    }

    private static Connection abrirDestino() throws Exception {
        Connection c = DriverManager.getConnection(
            "jdbc:h2:mem:hiperproddest;MODE=MySQL;DATABASE_TO_UPPER=FALSE;"
            + "CASE_INSENSITIVE_IDENTIFIERS=TRUE;DB_CLOSE_DELAY=-1", "sa", "");
        Statement st = c.createStatement();
        st.execute("CREATE SCHEMA IF NOT EXISTS lc_sistemas");
        st.execute("SET SCHEMA lc_sistemas");
        SqlFileRunner.runFromResource(c, "/br/com/lcsistemas/syspdv/resource/banco_novo.sql", null);
        st.close();
        c.setAutoCommit(false);   // os steps chamam commit()
        return c;
    }

    // ── apoio ───────────────────────────────────────────────────────────────

    private static List<String[]> lerProdutos(Connection my) throws SQLException {
        List<String[]> out = new ArrayList<String[]>();
        Statement st = my.createStatement();
        ResultSet rs = st.executeQuery(
            "SELECT codigo, codigo_barras, estoque, nome FROM lc_sistemas.produto ORDER BY id");
        while (rs.next()) {
            out.add(new String[] { str(rs.getString(1)), str(rs.getString(2)),
                                   String.valueOf(rs.getDouble(3)), str(rs.getString(4)) });
        }
        rs.close(); st.close();
        return out;
    }

    private static List<String[]> so(List<String[]> linhas, String codigo) {
        List<String[]> out = new ArrayList<String[]>();
        for (String[] l : linhas) if (codigo.equals(l[0])) out.add(l);
        return out;
    }

    private static boolean temBarras(List<String[]> linhas, String barras) {
        for (String[] l : linhas) if (barras.equals(l[1])) return true;
        return false;
    }

    private static String str(String v) { return v == null ? "" : v; }

    private static void check(boolean cond, String msg) {
        System.out.println((cond ? "  ok    " : "  FALHA ") + msg);
        if (!cond) falhas++;
    }

    private static void fechar(Connection c) {
        if (c != null) try { c.close(); } catch (SQLException ignored) {}
    }
}

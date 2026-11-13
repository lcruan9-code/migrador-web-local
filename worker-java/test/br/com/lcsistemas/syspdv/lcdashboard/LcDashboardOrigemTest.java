package br.com.lcsistemas.syspdv.lcdashboard;

import br.com.lcsistemas.syspdv.config.RegistroSistemas;
import br.com.lcsistemas.syspdv.lcdashboard.step.LdProdutoStep;
import br.com.lcsistemas.syspdv.sql.SqlFileRunner;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * O que o LC DASHBOARD tem de diferente — e que falha em silêncio se alguém desfizer.
 *
 * <p>Medições da base de referência {@code db_23012} (13/11/2026): 645 produtos, todos com
 * {@code ativo='1'}, {@code id_unidade=1} e <b>{@code produto.estoque} zerado</b>; 625 linhas
 * em {@code saldoproduto}, uma empresa, somando <b>6.498 unidades</b>; categoria, subcategoria
 * e fabricante com <b>uma linha só, a 'PADRAO'</b>; nenhuma coluna fiscal.
 */
class LcDashboardOrigemTest {

    private static Connection h2;

    @BeforeAll
    static void montarDestino() throws Exception {
        Class.forName("org.h2.Driver");
        h2 = DriverManager.getConnection(
            "jdbc:h2:mem:lcdashboard;MODE=MySQL;DATABASE_TO_LOWER=TRUE;"
            + "CASE_INSENSITIVE_IDENTIFIERS=TRUE;DB_CLOSE_DELAY=-1", "sa", "");
        try (Statement s = h2.createStatement()) {
            s.execute("CREATE SCHEMA IF NOT EXISTS lc_sistemas");
            s.execute("SET SCHEMA lc_sistemas");
        }
        SqlFileRunner.runFromResource(h2, "/br/com/lcsistemas/syspdv/resource/banco_novo.sql", m -> { });
        h2.commit();
    }

    @AfterAll
    static void fechar() throws Exception {
        if (h2 != null) h2.close();
    }

    /**
     * A trava que impede a perda silenciosa do estoque.
     *
     * <p>O cliente entrega SEIS dumps, um por tabela, e o {@code Descompactador} devolve só o
     * maior — o do produto. Sem {@code dumpPorTabela}, o {@code saldoproduto.sql} nunca seria
     * restaurado e a migração entregaria 645 produtos com saldo zero, sem erro nenhum.
     */
    @Test
    void o_sistema_declara_que_o_dump_vem_partido_por_tabela() {
        RegistroSistemas.Origem o = RegistroSistemas.origem("lcdashboard");
        assertEquals("mysqldump", o.tipo, "a origem é dump MySQL restaurado em container");
        assertEquals("lc_dashboard", o.database,
            "o schema é NOSSO: o banco da origem carrega o código do cliente (db_23012)");
        assertTrue(o.dumpPorTabela,
            "sem isto o saldoproduto.sql não é restaurado e o estoque some sem erro");
    }

    /** E os vizinhos de um dump só não podem mudar de comportamento por causa disso. */
    @Test
    void os_outros_sistemas_mysqldump_continuam_de_arquivo_unico() {
        for (String s : new String[] { "sti3", "sysonpdv", "herasistemas", "quicksys",
                                       "ourofarmavsm", "i9amazon", "supermarket" }) {
            assertFalse(RegistroSistemas.origem(s).dumpPorTabela,
                        s + " entrega um dump só — restaurar os vizinhos mudaria o que já funciona");
        }
    }

    /**
     * O INSERT do produto contra o schema real. O SQL é String: coluna errada ou {@code ?} a
     * mais compila e só estoura na casa do cliente, derrubando a entidade inteira.
     */
    @Test
    void o_insert_do_produto_cabe_no_schema_real() throws Exception {
        try (PreparedStatement pst = h2.prepareStatement(LdProdutoStep.SQL_INSERT)) {
            pst.setString(1, "000123");          // codigo
            pst.setString(2, "REF-1");           // referencia
            pst.setString(3, "7891000315507");   // codigo_barras
            pst.setString(4, "ARROZ TIPO 1 5KG");
            pst.setString(5, "");                // descricao
            pst.setObject(6, null);              // id_categoria -> ajuste geral põe 1
            pst.setObject(7, null);              // id_fabricante
            pst.setInt(8, 1);                    // id_unidade (UN)
            pst.setObject(9, null);              // id_subcategoria
            for (int i = 10; i <= 20; i++) pst.setDouble(i, 0.0);
            pst.setDouble(13, 24.50);            // preco_venda
            pst.setDouble(21, 37.0);             // estoque — vem do saldoproduto
            pst.setDouble(22, 0.0);
            pst.setDouble(23, 0.0);
            pst.setString(24, "1");              // ativo
            pst.setInt(25, 15);                  // id_cst (CSOSN 102)
            pst.setInt(26, 289);                 // id_cfop
            pst.executeUpdate();
        }

        try (Statement s = h2.createStatement();
             ResultSet r = s.executeQuery(
                 "SELECT nome, preco_venda, estoque, id_unidade, id_cst, id_cfop, id_empresa, "
                 + "id_categoria FROM lc_sistemas.produto ORDER BY id DESC LIMIT 1")) {
            assertTrue(r.next(), "a linha tem de ter entrado");
            assertEquals("ARROZ TIPO 1 5KG", r.getString("nome"));
            assertEquals(24.50, r.getDouble("preco_venda"), 0.0001);
            assertEquals(37.0, r.getDouble("estoque"), 0.0001, "o saldo entra como estoque");
            assertEquals(1, r.getInt("id_unidade"));
            assertEquals(15, r.getInt("id_cst"));
            assertEquals(289, r.getInt("id_cfop"));
            assertEquals(1, r.getInt("id_empresa"), "id_empresa é literal 1 no INSERT");
            r.getInt("id_categoria");
            assertTrue(r.wasNull(), "sem de-para o campo fica NULO e o ajuste geral põe o padrão");
        }
    }

    /**
     * O CST sai do <b>regime do portal</b>, não de um default fixo (contrato, seção 5).
     *
     * <p>A origem não tem nenhuma coluna fiscal. Deixar nulo faria o {@code AjusteGeralStep}
     * preencher 15, que é CSOSN <b>102 — tabela B, Simples Nacional</b>: certo no Simples e
     * errado no Normal, onde o produto receberia um CSOSN do Simples. Este teste trava os dois
     * ids contra o seed de verdade.
     */
    @Test
    void o_cst_do_regime_existe_no_seed_e_sao_tabelas_diferentes() throws Exception {
        assertEquals(15, idDoCst("102", "B"), "SIMPLES → CSOSN 102 é o id 15");
        assertEquals(1,  idDoCst("00",  "A"), "NORMAL → CST 00 é o id 1");
    }

    private static int idDoCst(String codigo, String tabela) throws Exception {
        try (PreparedStatement p = h2.prepareStatement(
                 "SELECT id FROM lc_sistemas.cst WHERE TRIM(codigotributario) = ? AND tabela = ?")) {
            p.setString(1, codigo);
            p.setString(2, tabela);
            try (ResultSet r = p.executeQuery()) {
                assertTrue(r.next(), "CST " + codigo + " da tabela " + tabela + " tem de existir no seed");
                return r.getInt(1);
            }
        }
    }
}

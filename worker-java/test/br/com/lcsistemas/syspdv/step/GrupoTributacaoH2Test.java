package br.com.lcsistemas.syspdv.step;

import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * O SQL do grupo de tributação tem que rodar <b>no H2</b>, que é o destino de verdade.
 *
 * <p>O worker não escreve num MySQL: ele monta o resultado num <b>H2 embutido em modo MySQL</b>
 * e exporta um {@code .sql} que o cliente importa depois. Os dois não aceitam a mesma coisa.
 *
 * <p>Em 15/10/2026 esta consulta foi reescrita como {@code UPDATE ... JOIN ... SET}, que é
 * válido no MySQL e o H2 recusa com {@code Syntax error; expected "SET"}. Passou no build, nos
 * 508 testes e nos 21 smokes — porque nenhum deles executava o SQL — e derrubou o último passo
 * de <b>todos</b> os sistemas em produção, no SGBR de um cliente.
 *
 * <p>Este teste roda a string real do step contra um H2 real. É barato e fecha esse buraco.
 */
class GrupoTributacaoH2Test {

    /** Mesmo modo que o {@code MigracaoEngine} usa para montar o resultado. */
    private static final String URL =
        "jdbc:h2:mem:gt_teste;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1";

    @Test
    void o_update_do_grupo_roda_no_h2_e_liga_o_produto() throws Exception {
        try (Connection c = DriverManager.getConnection(URL, "sa", "");
             Statement st = c.createStatement()) {

            st.execute("CREATE SCHEMA IF NOT EXISTS lc_sistemas");
            st.execute("CREATE TABLE lc_sistemas.produto ("
                     + " id INT PRIMARY KEY, id_grupotributacao INT)");
            st.execute("CREATE TABLE lc_sistemas.grupotributacao ("
                     + " id INT PRIMARY KEY, nome VARCHAR(200))");
            st.execute("CREATE TEMPORARY TABLE TRIBUTACAO ("
                     + " id INT AUTO_INCREMENT PRIMARY KEY, nome VARCHAR(200), id_produto INT)");

            st.execute("INSERT INTO lc_sistemas.produto (id, id_grupotributacao) "
                     + "VALUES (1, NULL), (2, NULL), (3, NULL)");
            st.execute("INSERT INTO lc_sistemas.grupotributacao (id, nome) "
                     + "VALUES (10, 'GRUPO A'), (11, 'GRUPO B')");
            // O produto 3 fica de fora da TRIBUTACAO de proposito: nao pode ser tocado.
            st.execute("INSERT INTO TRIBUTACAO (nome, id_produto) "
                     + "VALUES ('GRUPO A', 1), ('GRUPO B', 2)");

            // É AQUI que o teste vive: a string real do step, contra o banco real.
            st.executeUpdate(GrupoTributacaoStep.SQL_LIGAR_GRUPO);

            assertEquals(10, grupoDe(st, 1), "produto 1 devia apontar para o GRUPO A");
            assertEquals(11, grupoDe(st, 2), "produto 2 devia apontar para o GRUPO B");
            assertEquals(0, grupoDe(st, 3), "produto fora da TRIBUTACAO nao pode ser alterado");

            st.execute("DROP TABLE lc_sistemas.produto");
            st.execute("DROP TABLE lc_sistemas.grupotributacao");
            st.execute("DROP TABLE TRIBUTACAO");
        }
    }

    /** @return o grupo do produto, ou 0 quando está nulo */
    private static int grupoDe(Statement st, int idProduto) throws Exception {
        try (ResultSet rs = st.executeQuery(
                "SELECT IFNULL(id_grupotributacao, 0) FROM lc_sistemas.produto WHERE id = " + idProduto)) {
            rs.next();
            return rs.getInt(1);
        }
    }
}

package br.com.lcsistemas.syspdv.unificador;

import br.com.lcsistemas.syspdv.unificador.modelo.PreviaDedup;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIf;

import java.sql.Connection;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@EnabledIf("br.com.lcsistemas.syspdv.unificador.TestBanco#disponivel")
class PreviaDedupCalculadorTest {

    private static final String MATRIZ = "unitest_prev_matriz";
    private static final String FILIAL = "unitest_prev_f1";

    private Connection conn;

    @BeforeEach
    void montar() throws Exception {
        conn = TestBanco.abrir();
        try (Statement st = conn.createStatement()) {
            for (String s : new String[]{MATRIZ, FILIAL}) {
                st.execute("DROP DATABASE IF EXISTS " + s);
                st.execute("CREATE DATABASE " + s + " DEFAULT CHARACTER SET latin1");
                st.execute("CREATE TABLE " + s + ".produto (id INT PRIMARY KEY, "
                        + "codigo_barras VARCHAR(20), nome VARCHAR(250))");
                st.execute("CREATE TABLE " + s + ".cliente (id INT PRIMARY KEY, "
                        + "cpf_cnpj VARCHAR(20), nome VARCHAR(100))");
                st.execute("CREATE TABLE " + s + ".fornecedor (id INT PRIMARY KEY, "
                        + "cnpj_cpf VARCHAR(20), nome VARCHAR(100))");
            }

            st.execute("INSERT INTO " + MATRIZ + ".produto VALUES "
                    + "(1,'7891','MARTELO'),(2,'','SERROTE'),(3,'7893','ALICATE')");
            st.execute("INSERT INTO " + MATRIZ + ".cliente VALUES "
                    + "(1,'00000000000','CLIENTE FINAL'),(2,'00051010267','JOAO')");
            st.execute("INSERT INTO " + MATRIZ + ".fornecedor VALUES "
                    + "(1,'00.000.000/0000-00','PADRAO'),(2,'16.595.887/0001-48','ACME')");

            // filial: 1 casa por barras, 1 casa so por nome, 1 e novo
            st.execute("INSERT INTO " + FILIAL + ".produto VALUES "
                    + "(10,'7891','MARTELO CABO MADEIRA'),(11,'','SERROTE'),(12,'','FURADEIRA')");
            st.execute("INSERT INTO " + FILIAL + ".cliente VALUES "
                    + "(10,'00000000000','SAIDAS'),(11,'00051010267','JOAO'),(12,'11144477735','MARIA')");
            st.execute("INSERT INTO " + FILIAL + ".fornecedor VALUES "
                    + "(10,'00.000.000/0000-00','PADRAO'),(11,'16.595.887/0001-48','ACME')");
        }
    }

    @AfterEach
    void limpar() throws Exception {
        try (Statement st = conn.createStatement()) {
            st.execute("DROP DATABASE IF EXISTS " + MATRIZ);
            st.execute("DROP DATABASE IF EXISTS " + FILIAL);
        }
        conn.close();
    }

    @Test
    void conta_produto_que_casa_por_barras() throws Exception {
        assertEquals(1, new PreviaDedupCalculador(conn)
                .calcular(MATRIZ, FILIAL, 10).getProdutoPorBarras());
    }

    @Test
    void conta_produto_que_casa_so_por_nome() throws Exception {
        assertEquals(1, new PreviaDedupCalculador(conn)
                .calcular(MATRIZ, FILIAL, 10).getProdutoSoPorNome());
    }

    @Test
    void conta_produto_novo() throws Exception {
        assertEquals(1, new PreviaDedupCalculador(conn)
                .calcular(MATRIZ, FILIAL, 10).getProdutoNovo());
    }

    @Test
    void amostra_mostra_o_par_que_casaria_so_por_nome() throws Exception {
        PreviaDedup p = new PreviaDedupCalculador(conn).calcular(MATRIZ, FILIAL, 10);

        assertEquals(1, p.getAmostraNome().size());
        assertEquals("SERROTE", p.getAmostraNome().get(0).getNomeOrigem());
        assertEquals(11, p.getAmostraNome().get(0).getIdOrigem());
        assertEquals(2,  p.getAmostraNome().get(0).getIdDestino());
    }

    @Test
    void cpf_zerado_nao_casa_cliente() throws Exception {
        PreviaDedup p = new PreviaDedupCalculador(conn).calcular(MATRIZ, FILIAL, 10);

        // So JOAO casa. SAIDAS (cpf zerado) e MARIA (novo) nao.
        assertEquals(1, p.getClientePorDocumento());
        assertEquals(2, p.getClienteNovo());
    }

    @Test
    void cnpj_zerado_nao_casa_fornecedor() throws Exception {
        // So ACME casa por CNPJ. PADRAO tem CNPJ zerado dos dois lados.
        assertEquals(1, new PreviaDedupCalculador(conn)
                .calcular(MATRIZ, FILIAL, 10).getFornecedorPorDocumento());
    }

    @Test
    void casa_cliente_com_mascara_diferente_entre_matriz_e_filial() throws Exception {
        // Medido em bancos LC reais 2026-09-03: mesma coluna, mascaras diferentes.
        try (Statement st = conn.createStatement()) {
            st.execute("INSERT INTO " + MATRIZ + ".cliente VALUES "
                    + "(3,'16595887000148','MASCARA MATRIZ')");
            st.execute("INSERT INTO " + FILIAL + ".cliente VALUES "
                    + "(13,'16.595.887/0001-48','MASCARA FILIAL')");
        }

        PreviaDedup p = new PreviaDedupCalculador(conn).calcular(MATRIZ, FILIAL, 10);

        // JOAO (ja existente) + o par com mascaras diferentes = 2.
        assertEquals(2, p.getClientePorDocumento());
    }

    @Test
    void casa_fornecedor_com_mascara_diferente_entre_matriz_e_filial() throws Exception {
        // Medido em bancos LC reais 2026-09-03: mesma coluna, mascaras diferentes.
        try (Statement st = conn.createStatement()) {
            st.execute("INSERT INTO " + MATRIZ + ".fornecedor VALUES "
                    + "(3,'11222333000181','MASCARA MATRIZ')");
            st.execute("INSERT INTO " + FILIAL + ".fornecedor VALUES "
                    + "(12,'11.222.333/0001-81','MASCARA FILIAL')");
        }

        PreviaDedup p = new PreviaDedupCalculador(conn).calcular(MATRIZ, FILIAL, 10);

        // ACME (ja existente) + o par com mascaras diferentes = 2.
        assertEquals(2, p.getFornecedorPorDocumento());
    }

    @Test
    void amostra_respeita_o_limite() throws Exception {
        assertTrue(new PreviaDedupCalculador(conn)
                .calcular(MATRIZ, FILIAL, 0).getAmostraNome().isEmpty());
    }
}

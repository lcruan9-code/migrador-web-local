package br.com.lcsistemas.syspdv.unificador;

import br.com.lcsistemas.syspdv.unificador.modelo.DumpInspecionado;
import br.com.lcsistemas.syspdv.unificador.modelo.EmpresaEncontrada;
import br.com.lcsistemas.syspdv.unificador.modelo.EstadoEmpresa;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIf;

import java.sql.Connection;
import java.sql.Statement;

import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@EnabledIf("br.com.lcsistemas.syspdv.unificador.TestBanco#disponivel")
class InspetorDumpTest {

    private static final String SCHEMA = "unitest_insp";

    private Connection conn;

    @BeforeEach
    void montarSchema() throws Exception {
        conn = TestBanco.abrir();
        try (Statement st = conn.createStatement()) {
            st.execute("DROP DATABASE IF EXISTS " + SCHEMA);
            st.execute("CREATE DATABASE " + SCHEMA + " DEFAULT CHARACTER SET latin1");
            st.execute("USE " + SCHEMA);

            st.execute("CREATE TABLE empresa (id INT PRIMARY KEY, razao_social VARCHAR(100), cnpj VARCHAR(20))");
            st.execute("INSERT INTO empresa VALUES (1,'MDV COMERCIAL LTDA','16.595.887/0001-48')");
            st.execute("INSERT INTO empresa VALUES (2,'MDV COMERCIAL LTDA','16.595.887/0002-29')");

            st.execute("CREATE TABLE localestoque (id INT PRIMARY KEY, id_empresa INT, nome VARCHAR(50), ativo TINYINT)");
            st.execute("INSERT INTO localestoque VALUES (1,1,'LOJA',1)");
            st.execute("INSERT INTO localestoque VALUES (2,1,'FILIAL',0)");
            st.execute("INSERT INTO localestoque VALUES (3,2,'LOJA',1)");

            // empresa 1 com movimento; empresa 2 sem nada
            st.execute("CREATE TABLE produto (id INT PRIMARY KEY, id_empresa INT)");
            st.execute("INSERT INTO produto VALUES (1,1),(2,1),(3,1)");
            st.execute("CREATE TABLE estoquesaldo (id INT PRIMARY KEY, id_empresa INT)");
            st.execute("INSERT INTO estoquesaldo VALUES (1,1),(2,1)");
            st.execute("CREATE TABLE receber (id INT PRIMARY KEY, id_empresa INT)");
            st.execute("INSERT INTO receber VALUES (1,1)");
            st.execute("CREATE TABLE pagar (id INT PRIMARY KEY, id_empresa INT)");
            st.execute("CREATE TABLE venda (id INT PRIMARY KEY, id_empresa INT)");
        }
    }

    @AfterEach
    void limpar() throws Exception {
        try (Statement st = conn.createStatement()) {
            st.execute("DROP DATABASE IF EXISTS " + SCHEMA);
        }
        conn.close();
    }

    @Test
    void le_as_duas_empresas_do_schema() throws Exception {
        DumpInspecionado d = new InspetorDump(conn).inspecionar(SCHEMA, "matriz", "matriz.sql");

        assertEquals(2, d.getEmpresas().size());
        assertEquals("matriz", d.getPapel());
        assertEquals(SCHEMA, d.getSchema());
    }

    @Test
    void empresa_com_movimento_sai_como_em_uso() throws Exception {
        DumpInspecionado d = new InspetorDump(conn).inspecionar(SCHEMA, "matriz", "matriz.sql");

        EmpresaEncontrada um = d.getEmpresas().get(0);
        assertEquals(1, um.getId());
        assertEquals(EstadoEmpresa.EM_USO, um.getEstado());
        assertEquals(3, um.getProdutos());
        assertEquals(2, um.getSaldos());
        assertEquals(1, um.getReceber());
        assertEquals(6, um.getTotalMovimento());
    }

    @Test
    void empresa_sem_movimento_sai_como_cadastrada_vazia() throws Exception {
        DumpInspecionado d = new InspetorDump(conn).inspecionar(SCHEMA, "matriz", "matriz.sql");

        EmpresaEncontrada dois = d.getEmpresas().get(1);
        assertEquals(2, dois.getId());
        assertEquals(EstadoEmpresa.CADASTRADA_VAZIA, dois.getEstado());
        assertEquals(0, dois.getTotalMovimento());
    }

    @Test
    void le_os_locais_com_o_flag_ativo() throws Exception {
        DumpInspecionado d = new InspetorDump(conn).inspecionar(SCHEMA, "matriz", "matriz.sql");

        assertEquals(3, d.getLocais().size());
        assertTrue(d.localAtivoDaEmpresa(2).isPresent());
        assertEquals(3, d.localAtivoDaEmpresa(2).get().getId());
    }

    @Test
    void erro_real_na_tabela_de_movimento_propaga_em_vez_de_virar_zero() throws Exception {
        // A tabela `venda` existe, mas sem a coluna id_empresa: o WHERE gera um erro
        // real (42S22 "Unknown column"), diferente de "tabela ausente" (42S02).
        // Esse caso NAO pode virar "empresa sem movimento".
        try (Statement st = conn.createStatement()) {
            st.execute("DROP TABLE " + SCHEMA + ".venda");
            st.execute("CREATE TABLE " + SCHEMA + ".venda (id INT PRIMARY KEY)");
        }

        InspetorDump inspetor = new InspetorDump(conn);
        assertThrows(SQLException.class,
                () -> inspetor.inspecionar(SCHEMA, "matriz", "matriz.sql"));
    }

    @Test
    void tabela_de_movimento_ausente_conta_como_zero() throws Exception {
        try (Statement st = conn.createStatement()) {
            st.execute("DROP TABLE " + SCHEMA + ".venda");
        }

        DumpInspecionado d = new InspetorDump(conn).inspecionar(SCHEMA, "matriz", "matriz.sql");

        assertEquals(0, d.getEmpresas().get(0).getVendas());
        assertEquals(6, d.getEmpresas().get(0).getTotalMovimento());
    }
}

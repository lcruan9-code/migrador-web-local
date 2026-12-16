package br.com.lcsistemas.syspdv.step;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code tipo_fornecedor} na entrega: nenhum fornecedor pode sair com 'SEL', vazio ou NULL.
 *
 * <p><b>O defeito que este teste existe para travar</b> (relatado pelo operador em
 * 16/12/2026): o ajuste era {@code WHERE tipo_fornecedor IS NULL}. Só que <b>'SEL' não é
 * NULL</b> — é o placeholder "SELECIONE" do LC, e vem nas duas linhas que o próprio
 * {@code banco_novo.sql} semeia na tabela ({@code id 1 PADRAO} e {@code id 2 AJUSTE DE
 * ESTOQUE}, conferidas nos dois schemas: o do repo e o v321_19_30_11). O ajuste passava por
 * cima delas e o 'SEL' chegava assim no {@code .sql} entregue ao cliente.
 *
 * <p>É a mesma armadilha do {@code ie_indicador}: <b>vazio não é NULL</b>. Aqui são três
 * estados de "não preenchido" — NULL, branco e 'SEL'.
 *
 * <p><b>Por que em H2 e não só em unidade.</b> O destino é H2 em modo MySQL, não MySQL
 * (CONTRATO_MIGRACAO seção 1). Um WHERE com {@code TRIM}/{@code UPPER} que o MySQL aceita
 * pode não rodar lá, e o ajuste sai por {@code execIgnore} — morreria calado, deixando o
 * 'SEL' na entrega outra vez, sem erro nenhum no log. Este teste roda o WHERE de produção
 * contra o H2 de verdade e confere o conteúdo final, não "rodou sem exceção".
 */
@DisplayName("tipo_fornecedor nao sai 'SEL' nem vazio na entrega")
class TipoFornecedorH2Test {

    private static Connection h2;

    @BeforeAll
    static void montarDestino() throws Exception {
        Class.forName("org.h2.Driver");
        h2 = DriverManager.getConnection(
            "jdbc:h2:mem:tipofornecedor;MODE=MySQL;DATABASE_TO_LOWER=TRUE;"
            + "CASE_INSENSITIVE_IDENTIFIERS=TRUE;DB_CLOSE_DELAY=-1", "sa", "");
        try (Statement s = h2.createStatement()) {
            s.execute("CREATE SCHEMA IF NOT EXISTS lc_sistemas");
            // varchar(30) DEFAULT NULL — igual ao banco_novo.sql
            s.execute("CREATE TABLE lc_sistemas.fornecedor ("
                + "id INT PRIMARY KEY, nome VARCHAR(80), tipo_fornecedor VARCHAR(30) DEFAULT NULL)");
        }
    }

    @AfterAll
    static void fechar() throws Exception {
        if (h2 != null) h2.close();
    }

    @BeforeEach
    void semear() throws Exception {
        try (Statement s = h2.createStatement()) {
            s.execute("DELETE FROM lc_sistemas.fornecedor");
            // As duas linhas de fabrica, copiadas do banco_novo.sql tal como estao la.
            s.execute("INSERT INTO lc_sistemas.fornecedor VALUES (1,'PADRAO','SEL')");
            s.execute("INSERT INTO lc_sistemas.fornecedor VALUES (2,'AJUSTE DE ESTOQUE','SEL')");
            // Os outros estados de "nao preenchido" que aparecem vindos da origem.
            s.execute("INSERT INTO lc_sistemas.fornecedor VALUES (3,'FORN NULO',NULL)");
            s.execute("INSERT INTO lc_sistemas.fornecedor VALUES (4,'FORN VAZIO','')");
            s.execute("INSERT INTO lc_sistemas.fornecedor VALUES (5,'FORN BRANCO','   ')");
            s.execute("INSERT INTO lc_sistemas.fornecedor VALUES (6,'FORN SEL MINUSCULO','sel')");
            // Um tipo de verdade: NAO pode ser tocado.
            s.execute("INSERT INTO lc_sistemas.fornecedor VALUES (7,'FORN OK','Industria')");
        }
    }

    /** O WHERE de producao, rodado contra o H2 de verdade. */
    private int rodarAjuste() throws Exception {
        try (Statement s = h2.createStatement()) {
            return s.executeUpdate("UPDATE lc_sistemas.fornecedor SET tipo_fornecedor = 'Outros' "
                + "WHERE " + StepBase.TIPO_FORNECEDOR_VAZIO);
        }
    }

    @Test
    void nenhum_fornecedor_sai_com_sel_vazio_ou_nulo() throws Exception {
        int mexidos = rodarAjuste();
        assertEquals(6, mexidos,
            "devia corrigir as 6 linhas nao preenchidas (2 'SEL' de fabrica, nulo, vazio, "
            + "branco e 'sel' minusculo) e deixar a 'Industria' em paz");

        List<String> errados = new ArrayList<String>();
        try (Statement s = h2.createStatement();
             ResultSet rs = s.executeQuery(
                 "SELECT id, nome, tipo_fornecedor FROM lc_sistemas.fornecedor "
                 + "WHERE tipo_fornecedor IS NULL OR TRIM(tipo_fornecedor) = '' "
                 + "OR UPPER(TRIM(tipo_fornecedor)) = 'SEL' ORDER BY id")) {
            while (rs.next()) {
                errados.add("id=" + rs.getInt(1) + " " + rs.getString(2)
                          + " -> " + rs.getString(3));
            }
        }
        assertTrue(errados.isEmpty(), "sobrou fornecedor nao preenchido na entrega: " + errados);
    }

    /** O ajuste nao pode atropelar um tipo que a origem informou de verdade. */
    @Test
    void tipo_de_verdade_nao_e_sobrescrito() throws Exception {
        rodarAjuste();
        try (Statement s = h2.createStatement();
             ResultSet rs = s.executeQuery(
                 "SELECT tipo_fornecedor FROM lc_sistemas.fornecedor WHERE id = 7")) {
            assertTrue(rs.next());
            assertEquals("Industria", rs.getString(1));
        }
    }

    /** Rodar duas vezes nao pode mudar nada na segunda — o ajuste e' idempotente. */
    @Test
    void rodar_de_novo_nao_mexe_em_nada() throws Exception {
        rodarAjuste();
        assertEquals(0, rodarAjuste(), "a segunda passada nao devia ter o que corrigir");
    }

    // ── A mesma regra no caminho em memoria (StepBase.tipoFornecedor) ────────────────

    @Test
    void helper_trata_os_tres_estados_de_nao_preenchido() {
        assertEquals("Outros", StepBase.tipoFornecedor(null));
        assertEquals("Outros", StepBase.tipoFornecedor(""));
        assertEquals("Outros", StepBase.tipoFornecedor("   "));
        assertEquals("Outros", StepBase.tipoFornecedor("SEL"));
        assertEquals("Outros", StepBase.tipoFornecedor("sel"),  "minusculo tambem e placeholder");
        assertEquals("Outros", StepBase.tipoFornecedor(" SEL "), "com espaco tambem");
        assertEquals("Industria", StepBase.tipoFornecedor("Industria"));
        assertEquals("Industria", StepBase.tipoFornecedor("  Industria  "), "espaco sai");
    }
}

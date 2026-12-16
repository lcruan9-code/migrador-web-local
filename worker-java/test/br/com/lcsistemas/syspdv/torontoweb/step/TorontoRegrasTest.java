package br.com.lcsistemas.syspdv.torontoweb.step;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** As regras do TORONTO WEB que, se alguém "arrumar", quebram a migração em silêncio. */
@DisplayName("TORONTO WEB: regras da origem")
class TorontoRegrasTest {

    private static Connection h2;

    @BeforeAll
    static void montar() throws Exception {
        Class.forName("org.h2.Driver");
        h2 = DriverManager.getConnection(
            "jdbc:h2:mem:torontoregras;MODE=MySQL;DATABASE_TO_LOWER=TRUE;"
            + "CASE_INSENSITIVE_IDENTIFIERS=TRUE;DB_CLOSE_DELAY=-1", "sa", "");
        try (Statement s = h2.createStatement()) {
            s.execute("CREATE SCHEMA IF NOT EXISTS lc_sistemas");
            s.execute("CREATE TABLE lc_sistemas.cst ("
                + "id INT PRIMARY KEY, codigotributario VARCHAR(5), tabela VARCHAR(1))");
            // Como o LC semeia: tabela A = CST (regime NORMAL), B = CSOSN (SIMPLES).
            s.execute("INSERT INTO lc_sistemas.cst VALUES (1,'00','A')");
            s.execute("INSERT INTO lc_sistemas.cst VALUES (2,'60','A')");
            s.execute("INSERT INTO lc_sistemas.cst VALUES (3,'102','B')");
            s.execute("INSERT INTO lc_sistemas.cst VALUES (4,'500','B')");
        }
    }

    @AfterAll
    static void fechar() throws Exception { if (h2 != null) h2.close(); }

    // ── O literal de "sem codigo de barras" ──────────────────────────────────────────

    /**
     * <b>MEDIDO em 16/12/2026 na base do cliente:</b> {@code SEM GTIN} aparece em 116
     * produtos; {@code SEM GETIN} — a grafia do script do setor — em ZERO.
     */
    @Test
    @DisplayName("'SEM GTIN' vira codigo de barras vazio")
    void sem_gtin_vira_vazio() {
        assertEquals("", TorontoUtil.barras("SEM GTIN"));
        assertEquals("", TorontoUtil.barras("sem gtin"),  "minusculo e' o mesmo literal");
        assertEquals("", TorontoUtil.barras("  SEM GTIN  "), "com espaco tambem");
        assertEquals("", TorontoUtil.barras(null));
        assertEquals("", TorontoUtil.barras(""));
    }

    /**
     * Trava a grafia. Se alguém "corrigir" o literal para o do script do setor, 116
     * produtos voltam a sair com a palavra gravada no campo de código de barras — e nada
     * no log diria que isso aconteceu.
     */
    @Test
    @DisplayName("'SEM GETIN' (grafia do script do setor) NAO e' o literal desta origem")
    void sem_getin_nao_e_o_literal() {
        assertEquals("SEM GTIN", TorontoUtil.SEM_GTIN,
            "o literal da base e' SEM GTIN; SEM GETIN nao existe nela (medido: 0 linhas)");
        assertNotEquals("", TorontoUtil.barras("SEM GETIN"),
            "SEM GETIN nao pode ser tratado como ausencia de GTIN nesta origem");
    }

    @Test
    @DisplayName("codigo de barras de verdade passa intacto")
    void barras_de_verdade_passa() {
        assertEquals("7891234567890", TorontoUtil.barras("7891234567890"));
        assertEquals("7891234567890", TorontoUtil.barras(" 7891234567890 "));
    }

    // ── O local de estoque que o operador escolheu ───────────────────────────────────

    /**
     * MEDIDO: 998 das 1.026 linhas da {@code produtoestoque} estão no local 1; os outros
     * 7 locais têm 4 linhas cada. O operador escolheu migrar só o local 1 em 16/12/2026,
     * e é o local do relatório impresso que ele mandou junto com a base.
     */
    @Test
    @DisplayName("o local de estoque migrado e' o 1")
    void local_de_estoque_e_o_um() {
        assertEquals(1, TorontoUtil.LOCAL_ESTOQUE);
    }

    // ── O CST sai do regime, nunca de heuristica ─────────────────────────────────────

    /**
     * A origem <b>não tem CST de ICMS</b> — só {@code cst_pis} e {@code cst_cofins}. Por
     * isso o CST do produto sai do regime que o operador escolheu no portal (contrato,
     * seção 5): SIMPLES lê a tabela B (CSOSN), NORMAL lê a tabela A (CST).
     */
    @Test
    @DisplayName("SIMPLES le a tabela B (CSOSN) e NORMAL le a tabela A (CST)")
    void cst_ramifica_pelo_regime() throws Exception {
        Map<String, Integer> simples = TorontoUtil.cstsDoRegime(h2, true);
        assertEquals(Integer.valueOf(3), simples.get("102"), "CSOSN 102 e' o padrao do SIMPLES");
        assertNull(simples.get("00"), "o CST da tabela A nao pode vazar para o SIMPLES");

        Map<String, Integer> normal = TorontoUtil.cstsDoRegime(h2, false);
        assertEquals(Integer.valueOf(1), normal.get("00"), "CST 00 e' o padrao do NORMAL");
        assertNull(normal.get("102"), "o CSOSN da tabela B nao pode vazar para o NORMAL");

        assertTrue(simples.size() >= 2 && normal.size() >= 2, "as duas tabelas tem conteudo");
    }

    @Test
    @DisplayName("linha marcada como apagada fica de fora (sr_deleted = 'T')")
    void linha_apagada_fica_de_fora() {
        // MEDIDO em 16/12/2026: 2 das 44 notas de saida tem o consumidor marcado como
        // apagado. Sem o filtro, os 2 viravam cliente no LC.
        assertEquals("COALESCE(cv.sr_deleted, '') <> 'T'", TorontoUtil.naoApagado("cv"));
        assertTrue(TorontoUtil.naoApagado("p").contains("p.sr_deleted"));
    }

    @Test
    @DisplayName("flag da origem le bit, tinyint e char sem supor o tipo")
    void flag_aceita_os_tres_tipos() throws Exception {
        Statement st = h2.createStatement();
        st.execute("DROP TABLE IF EXISTS flags");
        st.execute("CREATE TABLE flags(nome VARCHAR(20), v VARCHAR(5))");
        st.execute("INSERT INTO flags VALUES ('um','1'),('zero','0'),('s','S'),('n','N'),"
                 + "('t','T'),('f','F'),('vazio',''),('nulo',NULL)");
        java.sql.ResultSet rs = st.executeQuery("SELECT nome, v FROM flags ORDER BY nome");
        java.util.Map<String, Boolean> lido = new java.util.HashMap<String, Boolean>();
        while (rs.next()) lido.put(rs.getString("nome"), Boolean.valueOf(
            TorontoUtil.flag(rs, "v")));
        rs.close(); st.close();

        assertTrue(lido.get("um").booleanValue());
        assertTrue(lido.get("s").booleanValue());
        assertTrue(lido.get("t").booleanValue());
        assertEquals(Boolean.FALSE, lido.get("zero"));
        assertEquals(Boolean.FALSE, lido.get("n"));
        assertEquals(Boolean.FALSE, lido.get("f"));
        assertEquals(Boolean.FALSE, lido.get("vazio"));
        assertEquals(Boolean.FALSE, lido.get("nulo"));
    }
}

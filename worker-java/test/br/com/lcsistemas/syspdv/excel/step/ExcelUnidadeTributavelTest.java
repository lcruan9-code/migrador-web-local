package br.com.lcsistemas.syspdv.excel.step;

import br.com.lcsistemas.syspdv.sql.SqlFileRunner;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A regra do par <b>uTrib + qTrib</b> na importação por planilha.
 *
 * <h3>O defeito que estes testes travam</h3>
 * Até 08/12/2026 o {@code ExcelProdutoStep} gravava {@code trib_unidadetributavel} sempre —
 * com {@code 'UN'} fixo quando a planilha não trazia a coluna — e <b>nunca</b> gravava
 * {@code trib_fatorunidade}, que nem estava na lista do INSERT. O
 * {@code ExcelAjusteGeralStep} então zerava o fator. Resultado: <b>todo</b> produto migrado
 * por Excel saía com unidade tributável preenchida e fator 0.
 *
 * <p>Na NF-e o {@code qTrib} sai de {@code qCom × trib_fatorunidade}. Fator 0 com unidade
 * preenchida gera {@code qTrib = 0}, e a SEFAZ rejeita a nota. O operador reportou isso a
 * partir do campo em 08/12/2026 e decidiu: <b>sem quantidade, sem unidade</b>.
 *
 * <p>Sem estes testes a regressão é silenciosa — o INSERT não reclama, a migração termina
 * com erros=0, e o problema só aparece na primeira nota que a loja tenta emitir.
 */
class ExcelUnidadeTributavelTest {

    private static Map<String, String> linha(String unidade, String qtd) {
        Map<String, String> r = new HashMap<String, String>();
        if (unidade != null) r.put("unidade_tributavel", unidade);
        if (qtd != null) r.put("qtd_tributavel", qtd);
        return r;
    }

    // ── O fator ───────────────────────────────────────────────────────────────

    /** Coluna ausente ou vazia não é fator zero: é ausência de informação. */
    @Test
    void sem_coluna_de_quantidade_nao_ha_fator() {
        assertNull(ExcelProdutoStep.fatorUnidadeTributavel(linha("KG", null)));
        assertNull(ExcelProdutoStep.fatorUnidadeTributavel(linha("KG", "")));
        assertNull(ExcelProdutoStep.fatorUnidadeTributavel(linha("KG", "   ")));
    }

    /**
     * Zero e negativo devolvem {@code null}, não o próprio número.
     *
     * <p><b>Contraintuitivo:</b> guardar o 0 pareceria mais fiel à planilha. Mas 0 gravado
     * fica indistinguível de um fator legítimo e leva a unidade junto — que é exatamente a
     * nota rejeitada. Nulo faz a unidade cair junto, que é a regra do par.
     */
    @Test
    void fator_zero_ou_negativo_nao_vale() {
        assertNull(ExcelProdutoStep.fatorUnidadeTributavel(linha("KG", "0")));
        assertNull(ExcelProdutoStep.fatorUnidadeTributavel(linha("KG", "0,00")));
        assertNull(ExcelProdutoStep.fatorUnidadeTributavel(linha("KG", "-1")));
    }

    /** Texto que não é número também não vira fator. */
    @Test
    void texto_nao_vira_fator() {
        assertNull(ExcelProdutoStep.fatorUnidadeTributavel(linha("KG", "N/A")));
        assertNull(ExcelProdutoStep.fatorUnidadeTributavel(linha("KG", "-")));
    }

    /** Número válido passa, inclusive com vírgula decimal pt-BR e fracionário. */
    @Test
    void fator_valido_passa() {
        assertEquals(1.0,   ExcelProdutoStep.fatorUnidadeTributavel(linha("UN", "1")).doubleValue(),   0.0001);
        assertEquals(12.0,  ExcelProdutoStep.fatorUnidadeTributavel(linha("UN", "12")).doubleValue(),  0.0001);
        assertEquals(0.5,   ExcelProdutoStep.fatorUnidadeTributavel(linha("KG", "0,5")).doubleValue(), 0.0001);
        assertEquals(1.25,  ExcelProdutoStep.fatorUnidadeTributavel(linha("KG", "1.25")).doubleValue(), 0.0001);
    }

    // ── A unidade só sai acompanhada ──────────────────────────────────────────

    /**
     * O caso do defeito: planilha com a unidade mapeada e sem quantidade nenhuma. A unidade
     * tem de sair VAZIA — decisão do operador em 08/12/2026.
     */
    @Test
    void unidade_sem_quantidade_nao_e_migrada() {
        Map<String, String> r = linha("KG", null);
        assertNull(ExcelProdutoStep.fatorUnidadeTributavel(r));
        assertEquals("", ExcelProdutoStep.unidadeTributavel(r, null));
    }

    /** Com fator válido, a unidade vai como está na planilha. */
    @Test
    void unidade_com_quantidade_e_migrada() {
        Map<String, String> r = linha("kg", "0,5");
        Double f = ExcelProdutoStep.fatorUnidadeTributavel(r);
        assertNotNull(f);
        assertEquals("KG", ExcelProdutoStep.unidadeTributavel(r, f));
    }

    /**
     * Não existe mais o default {@code 'UN'}: planilha sem a coluna da unidade não ganha
     * unidade inventada, mesmo que alguém tenha informado uma quantidade. Adivinhar a
     * unidade fiscal é o tipo de palpite que vira rejeição na SEFAZ.
     */
    @Test
    void sem_coluna_de_unidade_nao_se_inventa_unidade() {
        Map<String, String> r = linha(null, "1");
        assertEquals("", ExcelProdutoStep.unidadeTributavel(r, Double.valueOf(1)));
    }

    /** Fator zero derruba a unidade pelo mesmo caminho do fator ausente. */
    @Test
    void fator_zero_derruba_a_unidade() {
        Map<String, String> r = linha("KG", "0");
        assertEquals("", ExcelProdutoStep.unidadeTributavel(r, ExcelProdutoStep.fatorUnidadeTributavel(r)));
    }

    /** Espaço em volta da sigla não impede a migração, e a sigla sobe para maiúscula. */
    @Test
    void sigla_com_espaco_e_minuscula_normaliza() {
        Map<String, String> r = linha("  un  ", "2");
        assertEquals("UN", ExcelProdutoStep.unidadeTributavel(r, Double.valueOf(2)));
    }

    // ── A rede de segurança no DADO, contra o H2 de verdade ───────────────────

    private static Connection h2;

    @BeforeAll
    static void montarDestino() throws Exception {
        Class.forName("org.h2.Driver");
        h2 = DriverManager.getConnection(
            "jdbc:h2:mem:utrib;MODE=MySQL;DATABASE_TO_LOWER=TRUE;"
            + "CASE_INSENSITIVE_IDENTIFIERS=TRUE;DB_CLOSE_DELAY=-1", "sa", "");
        try (Statement s = h2.createStatement()) {
            s.execute("CREATE SCHEMA IF NOT EXISTS lc_sistemas");
            s.execute("SET SCHEMA lc_sistemas");
        }
        SqlFileRunner.runFromResource(h2, "/br/com/lcsistemas/syspdv/resource/banco_novo.sql", m -> { });
        h2.commit();
    }

    @AfterAll
    static void fechar() throws Exception { if (h2 != null) h2.close(); }

    /**
     * O UPDATE que os steps de ajuste rodam no fim de TODA migração, executado aqui contra o
     * {@code banco_novo.sql} de verdade.
     *
     * <h3>Por que isto existe além dos testes de função acima</h3>
     * A regra do par não pode depender de cada step lembrar dela. Qualquer sistema cujo
     * ProdutoStep grave {@code trib_unidadetributavel} sem gravar o fator cai no mesmo
     * defeito do Excel — e são dezenas de sistemas. O ajuste é a rede: <b>unidade preenchida
     * com fator 0 é limpa para ''</b>.
     *
     * <p>Rodar em H2 e não só conferir a String do SQL é o que pega sintaxe que o MySQL
     * aceita e o H2 não (CONTRATO §1): o destino do worker é H2, e SQL só-MySQL compila,
     * passa no build e quebra na casa do cliente.
     */
    @Test
    void unidade_com_fator_zero_e_limpa_pelo_ajuste() throws Exception {
        try (Statement s = h2.createStatement()) {
            s.execute("DELETE FROM lc_sistemas.produto");
            // 1: o defeito — unidade preenchida, fator 0
            // 2: o legítimo — unidade preenchida com fator de verdade
            // 3: fator NULL, que a linha anterior do ajuste zera (aqui testado direto)
            // 4: sem unidade nenhuma, não pode ganhar nada
            s.execute("INSERT INTO lc_sistemas.produto(id, nome, id_empresa, "
                + "trib_unidadetributavel, trib_fatorunidade) VALUES "
                + "(100001, 'COM DEFEITO', 1, 'UN',  0),"
                + "(100002, 'LEGITIMO',    1, 'KG',  0.5),"
                + "(100003, 'FATOR NULO',  1, 'CX',  NULL),"
                + "(100004, 'SEM UNIDADE', 1, '',    0)");
        }

        final String SQL = "UPDATE lc_sistemas.produto SET trib_unidadetributavel = '' "
            + "WHERE (trib_fatorunidade IS NULL OR trib_fatorunidade = 0) "
            + "AND trib_unidadetributavel IS NOT NULL AND TRIM(trib_unidadetributavel) <> ''";

        try (Statement s = h2.createStatement()) {
            int mexidas = s.executeUpdate(SQL);
            assertEquals(2, mexidas, "só o do defeito e o de fator nulo podem ser tocados");
        }

        try (Statement s = h2.createStatement();
             ResultSet r = s.executeQuery("SELECT id, trib_unidadetributavel u, trib_fatorunidade f "
                 + "FROM lc_sistemas.produto ORDER BY id")) {
            Map<Integer, String> fim = new HashMap<Integer, String>();
            while (r.next()) fim.put(Integer.valueOf(r.getInt("id")), r.getString("u"));
            assertEquals("",   fim.get(Integer.valueOf(100001)), "fator 0 limpa a unidade");
            assertEquals("KG", fim.get(Integer.valueOf(100002)), "fator valido PRESERVA a unidade");
            assertEquals("",   fim.get(Integer.valueOf(100003)), "fator nulo tambem limpa");
            assertEquals("",   fim.get(Integer.valueOf(100004)), "quem ja estava vazio segue vazio");
        }
    }

    /** Rodar o ajuste duas vezes não muda mais nada — é idempotente. */
    @Test
    void o_ajuste_roda_duas_vezes_sem_efeito_novo() throws Exception {
        try (Statement s = h2.createStatement()) {
            s.execute("DELETE FROM lc_sistemas.produto");
            s.execute("INSERT INTO lc_sistemas.produto(id, nome, id_empresa, "
                + "trib_unidadetributavel, trib_fatorunidade) "
                + "VALUES (100010, 'X', 1, 'UN', 0)");
        }
        final String SQL = "UPDATE lc_sistemas.produto SET trib_unidadetributavel = '' "
            + "WHERE (trib_fatorunidade IS NULL OR trib_fatorunidade = 0) "
            + "AND trib_unidadetributavel IS NOT NULL AND TRIM(trib_unidadetributavel) <> ''";
        try (Statement s = h2.createStatement()) {
            assertEquals(1, s.executeUpdate(SQL), "a primeira passada limpa");
            assertEquals(0, s.executeUpdate(SQL), "a segunda nao acha mais nada");
        }
        try (Statement s = h2.createStatement();
             ResultSet r = s.executeQuery("SELECT trib_unidadetributavel u FROM lc_sistemas.produto")) {
            assertTrue(r.next());
            assertEquals("", r.getString("u"));
        }
    }

    /** A função que o ajuste em memória usa: fator ilegível conta como zero. */
    @Test
    void o_fator_ilegivel_conta_como_zero_no_ajuste() {
        // espelha AjusteBase.ehZero — texto que não é número não pode emitir nota
        assertNull(ExcelProdutoStep.fatorUnidadeTributavel(linha("UN", "abc")));
    }
}

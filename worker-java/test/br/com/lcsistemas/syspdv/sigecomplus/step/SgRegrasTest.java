package br.com.lcsistemas.syspdv.sigecomplus.step;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Regras do SIGECOM PLUS que não dependem de banco: a tributação vinda da tabela de ICMS e as
 * limpezas de cadastro.
 */
class SgRegrasTest {

    private static Map<String, Integer> cstB() {          // CSOSN (Simples)
        Map<String, Integer> m = new HashMap<String, Integer>();
        m.put("102", 15); m.put("500", 19); m.put("400", 18); m.put("900", 21);
        return m;
    }

    private static Map<String, Integer> cstA() {          // CST (Normal)
        Map<String, Integer> m = new HashMap<String, Integer>();
        m.put("00", 1); m.put("40", 5); m.put("60", 8); m.put("41", 6);
        return m;
    }

    /** As três regras de ICMS do banco de referência: TRIBUTADO, SUBSTITUIÇÃO e ISENTO. */
    private static final String[] TRIBUTADO   = { "102", "" };     // csosn 102.000, cst 000
    private static final String[] SUBSTITUIDO = { "500", "60" };   // csosn 500.000, cst 060
    private static final String[] ISENTO      = { "102", "40" };   // csosn 102.000, cst 040

    // ── SIMPLES: manda o CSOSN ───────────────────────────────────────────────

    @Test
    void simples_usa_o_csosn_da_regra() {
        assertArrayEquals(new int[]{15, 289}, SgProdutoStep.resolver(TRIBUTADO, cstB(), true));
        assertArrayEquals(new int[]{19, 355}, SgProdutoStep.resolver(SUBSTITUIDO, cstB(), true));
    }

    @Test
    void simples_salva_o_produto_isento() {
        // É o ponto do script novo: pelo CST ("040") o produto não casa com nenhum CSOSN e
        // ficaria SEM tributação. Pelo CSOSN da mesma linha, entra como 102.
        assertArrayEquals(new int[]{15, 289}, SgProdutoStep.resolver(ISENTO, cstB(), true));
    }

    @Test
    void simples_sem_regra_de_icms_cai_no_padrao() {
        assertArrayEquals(new int[]{15, 289}, SgProdutoStep.resolver(null, cstB(), true));
        assertArrayEquals(new int[]{15, 289},
            SgProdutoStep.resolver(new String[]{"", ""}, cstB(), true));
    }

    @Test
    void simples_sem_csosn_usa_a_cascata_antiga_do_cst() {
        // Regra que só tem CST: 060 vira 500 e 041 vira 400, como no script do banco local.
        assertArrayEquals(new int[]{19, 355},
            SgProdutoStep.resolver(new String[]{"", "60"}, cstB(), true));
        assertArrayEquals(new int[]{18, 289},
            SgProdutoStep.resolver(new String[]{"", "41"}, cstB(), true));
    }

    // ── NORMAL: manda o CST ──────────────────────────────────────────────────

    @Test
    void normal_usa_o_cst_da_regra() {
        assertArrayEquals(new int[]{8, 355}, SgProdutoStep.resolver(SUBSTITUIDO, cstA(), false));
        assertArrayEquals(new int[]{5, 289}, SgProdutoStep.resolver(ISENTO, cstA(), false));
        // TRIBUTADO tem cst "000", que vira vazio — cai no 00.
        assertArrayEquals(new int[]{1, 289}, SgProdutoStep.resolver(TRIBUTADO, cstA(), false));
        assertArrayEquals(new int[]{1, 289}, SgProdutoStep.resolver(null, cstA(), false));
    }

    // ── as escadas do script novo ────────────────────────────────────────────

    @Test
    void simples_aplica_a_escada_inteira_do_script() {
        Map<String, Integer> b = cstB();
        b.put("300", 17);
        assertArrayEquals(new int[]{15, 289}, SgProdutoStep.resolver(new String[]{"10", ""}, b, true));
        assertArrayEquals(new int[]{15, 289}, SgProdutoStep.resolver(new String[]{"20", ""}, b, true));
        assertArrayEquals(new int[]{17, 289}, SgProdutoStep.resolver(new String[]{"51", ""}, b, true));
        assertArrayEquals(new int[]{19, 355}, SgProdutoStep.resolver(new String[]{"60", ""}, b, true));
        assertArrayEquals(new int[]{21, 289}, SgProdutoStep.resolver(new String[]{"90", ""}, b, true));
    }

    @Test
    void normal_traduz_csosn_gravado_na_coluna_de_cst() {
        // Instalação que guardou CSOSN em CST: sem a tradução o 500 viraria 00 e o produto
        // perderia a substituição tributária.
        assertArrayEquals(new int[]{8, 355}, SgProdutoStep.resolver(new String[]{"", "500"}, cstA(), false));
        assertArrayEquals(new int[]{6, 289}, SgProdutoStep.resolver(new String[]{"", "400"}, cstA(), false));
        assertArrayEquals(new int[]{1, 289}, SgProdutoStep.resolver(new String[]{"", "102"}, cstA(), false));
    }

    // ── limpezas de cadastro ─────────────────────────────────────────────────

    @Test
    void unidade_perde_o_espaco_do_fim() {
        // No banco de referência os valores são "UN " e "QG ", com espaço.
        assertEquals("UN", SgUtil.unidade("UN "));
        assertEquals("QG", SgUtil.unidade("QG "));
    }

    @Test
    void unidade_digitada_errada_vira_UN() {
        assertEquals("UN", SgUtil.unidade(","));
        assertEquals("UN", SgUtil.unidade("-"));
        assertEquals("UN", SgUtil.unidade("457"));
        assertEquals("UN", SgUtil.unidade("03"));
        assertEquals("", SgUtil.unidade(null));
    }

    @Test
    void ncm_perde_o_ponto_e_o_cest_valida_o_tamanho() {
        assertEquals("11010010", SgUtil.ncm("1101.00.10"));
        assertEquals("11010010", SgUtil.ncm(" 11010010 "));
        assertEquals("", SgUtil.ncm("00000000"));
        assertEquals("1704900", SgUtil.cest("1704900"));
        assertEquals("", SgUtil.cest("17049"));
    }

    @Test
    void csosn_da_origem_perde_os_decimais() {
        assertEquals("102", SgUtil.semDecimal("102.000"));
        assertEquals("500", SgUtil.semDecimal("500.000"));
        assertEquals("60", SgUtil.semDecimal("060"));
        assertEquals("", SgUtil.semDecimal("000"));
        assertEquals("", SgUtil.semDecimal(null));
    }
}

package br.com.lcsistemas.syspdv.hera.step;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Regras do HERA Sistemas / Gestão Fácil que não dependem de banco.
 *
 * <p>Os números citados vêm do banco do cliente (891 produtos, 334 pessoas, out/2026).
 */
class HeraRegrasTest {

    /* ── Tributação ─────────────────────────────────────────────────────────── */

    private static Map<String, Integer> cstB() {
        Map<String, Integer> m = new HashMap<String, Integer>();
        m.put("102", 15); m.put("201", 17); m.put("300", 21); m.put("500", 19); m.put("900", 23);
        return m;
    }

    private static Map<String, Integer> cstA() {
        Map<String, Integer> m = new HashMap<String, Integer>();
        m.put("00", 1); m.put("20", 4); m.put("40", 5); m.put("60", 8);
        return m;
    }

    @Test
    void o_cst_do_icms_da_origem_vira_csosn_no_simples() {
        // aliquotas.icmsCST na base de referência: 00 (400 produtos), 60 (478), 20 (9), 40 (4).
        assertEquals("102", HeraProdutoStep.csosnDoCst("00"));
        assertEquals("102", HeraProdutoStep.csosnDoCst("20"));
        assertEquals("300", HeraProdutoStep.csosnDoCst("40"));
        assertEquals("500", HeraProdutoStep.csosnDoCst("60"));
        assertEquals("201", HeraProdutoStep.csosnDoCst("10"));
        assertEquals("900", HeraProdutoStep.csosnDoCst("90"));
    }

    @Test
    void sem_cst_na_origem_o_produto_cai_no_padrao_do_regime() {
        assertEquals("102", HeraProdutoStep.csosnDoCst(null));
        assertEquals("102", HeraProdutoStep.csosnDoCst(""));
        assertArrayEquals(new int[]{15, 289}, HeraProdutoStep.resolver("", cstB(), true));
        assertArrayEquals(new int[]{1, 289},  HeraProdutoStep.resolver("", cstA(), false));
    }

    @Test
    void simples_usa_a_tabela_b_e_o_cfop_acompanha() {
        assertArrayEquals(new int[]{15, 289}, HeraProdutoStep.resolver("00", cstB(), true));
        // 60 é ST retida: CSOSN 500 e CFOP de ST. São 478 dos 891 produtos do cliente.
        assertArrayEquals(new int[]{19, 355}, HeraProdutoStep.resolver("60", cstB(), true));
        assertArrayEquals(new int[]{21, 289}, HeraProdutoStep.resolver("40", cstB(), true));
    }

    @Test
    void normal_usa_a_tabela_a_com_o_proprio_cst_da_origem() {
        assertArrayEquals(new int[]{1, 289}, HeraProdutoStep.resolver("00", cstA(), false));
        assertArrayEquals(new int[]{8, 355}, HeraProdutoStep.resolver("60", cstA(), false));
        assertArrayEquals(new int[]{4, 289}, HeraProdutoStep.resolver("20", cstA(), false));
        // CST de um dígito ganha o zero à esquerda antes de procurar na tabela.
        assertArrayEquals(new int[]{1, 289}, HeraProdutoStep.resolver("0", cstA(), false));
    }

    @Test
    void cst_que_nao_existe_na_tabela_do_destino_nao_deixa_o_produto_sem_tributacao() {
        // id_cst NULL faria o GrupoTributacaoStep (INNER JOIN em cst) não gerar grupo nenhum.
        assertArrayEquals(new int[]{15, 289}, HeraProdutoStep.resolver("77", cstB(), true));
        assertArrayEquals(new int[]{1, 289},  HeraProdutoStep.resolver("77", cstA(), false));
    }

    @Test
    void cst_de_pis_cofins_e_ipi_vem_com_dois_digitos() {
        // SCRIPT: nulo vira 99 no PIS/COFINS e 53 no IPI; um dígito ganha o zero à esquerda.
        assertEquals("01", HeraProdutoStep.cstPisCofins("1"));
        assertEquals("06", HeraProdutoStep.cstPisCofins("06"));
        assertEquals("99", HeraProdutoStep.cstPisCofins(null));
        assertEquals("99", HeraProdutoStep.cstPisCofins(""));
        assertEquals("53", HeraProdutoStep.cstIpi(null));
        assertEquals("51", HeraProdutoStep.cstIpi("51"));
    }

    /* ── Código de barras ───────────────────────────────────────────────────── */

    @Test
    void gtin_grande_demais_nao_e_codigo_de_barras() {
        // SCRIPT: acima de 14 caracteres aquilo é outra coisa e vai para a referência.
        assertArrayEquals(new String[]{"", "ABC123456789012345"},
            HeraProdutoStep.resolverBarras("ABC123456789012345", "879"));
        assertArrayEquals(new String[]{"7509546695792", "879"},
            HeraProdutoStep.resolverBarras("7509546695792", "879"));
        // Código curto guardado no gtin continua valendo como código de barras.
        assertArrayEquals(new String[]{"123", "879"},
            HeraProdutoStep.resolverBarras("123", "879"));
        assertArrayEquals(new String[]{"", ""}, HeraProdutoStep.resolverBarras(null, null));
    }

    /* ── Lookups ────────────────────────────────────────────────────────────── */

    @Test
    void ncm_so_vale_com_oito_digitos_e_cest_com_sete() {
        assertEquals("18069000", HeraNcmStep.norm("18069000"));
        assertEquals("", HeraNcmStep.norm("00000000"));
        assertEquals("", HeraNcmStep.norm("1806900"));
        assertEquals("", HeraNcmStep.norm(null));
        assertEquals("1700100", HeraCestStep.norm("17.001.00"));
        assertEquals("", HeraCestStep.norm("0000000"));
        assertEquals("", HeraCestStep.norm(""));
    }

    @Test
    void os_nomes_genericos_do_hera_nao_viram_categoria() {
        // O LC já tem a categoria 1 para eles. A comparação ignora caixa: o cliente tem
        // "PADRAO" e o script do setor escreve "Padrao".
        assertTrue(HeraUtil.generico("PADRAO"));
        assertTrue(HeraUtil.generico("Padrao"));
        assertTrue(HeraUtil.generico("Padrão"));
        assertTrue(HeraUtil.generico("Diversos"));
        assertTrue(HeraUtil.generico("Geral"));
        assertFalse(HeraUtil.generico("CERVEJA"));
        assertFalse(HeraUtil.generico("Energético"));
    }

    /* ── Cadastro ───────────────────────────────────────────────────────────── */

    @Test
    void cadastro_morre_de_duas_formas_no_hera() {
        // excluido = 'S' (apagado na tela) e inativo (bit) — o script trata as duas como inativo.
        assertEquals("0", HeraUtil.ativo("S", false));
        assertEquals("0", HeraUtil.ativo("N", true));
        assertEquals("0", HeraUtil.ativo(null, true));
        assertEquals("1", HeraUtil.ativo("N", false));
        assertEquals("1", HeraUtil.ativo(null, false));
    }

    @Test
    void o_codigo_do_municipio_chega_como_texto() {
        assertEquals(2111300, HeraUtil.inteiro("2111300"));
        assertEquals(0, HeraUtil.inteiro(""));
        assertEquals(0, HeraUtil.inteiro(null));
        assertEquals(0, HeraUtil.inteiro("nao e numero"));
    }

    @Test
    void o_primeiro_campo_preenchido_e_o_que_vale() {
        // nomeFantasia cai para nome, emailPessoal para emailComercial, e assim por diante.
        assertEquals("FANTASIA", HeraUtil.primeiro("FANTASIA", "RAZAO SOCIAL"));
        assertEquals("RAZAO SOCIAL", HeraUtil.primeiro("", "RAZAO SOCIAL"));
        assertEquals("RAZAO SOCIAL", HeraUtil.primeiro(null, "RAZAO SOCIAL"));
        assertEquals("", HeraUtil.primeiro(null, null));
    }
}

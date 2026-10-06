package br.com.lcsistemas.syspdv.jc.step;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Regras do JC Sistemas que não dependem de banco: as correções de digitação do cadastro,
 * o código de barras e a tributação a partir do DARF.
 */
class JcRegrasTest {

    // ── unidade ──────────────────────────────────────────────────────────────

    @Test
    void unidade_errada_vira_UN_pela_lista_do_script() {
        // Os valores estão no banco do cliente: número, letra solta, vírgula no lugar do U.
        assertEquals("UN", JcUtil.unidade("1"));
        assertEquals("UN", JcUtil.unidade("UNID"));
        assertEquals("UN", JcUtil.unidade(",UN"));
        assertEquals("UN", JcUtil.unidade("U N"));
        assertEquals("UN", JcUtil.unidade(" UN "));
    }

    @Test
    void unidade_errada_vira_CX_pela_segunda_lista() {
        assertEquals("CX", JcUtil.unidade("VX"));
        assertEquals("CX", JcUtil.unidade("CCX"));
        assertEquals("CX", JcUtil.unidade(" CX "));
    }

    @Test
    void unidade_fora_das_listas_entra_como_veio() {
        assertEquals("KG", JcUtil.unidade("kg"));
        assertEquals("PC", JcUtil.unidade("PC"));
        assertEquals("", JcUtil.unidade(null));
        assertEquals("", JcUtil.unidade("   "));
    }

    // ── NCM e CEST ───────────────────────────────────────────────────────────

    @Test
    void ncm_completa_o_zero_que_falta_a_esquerda() {
        assertEquals("33043000", JcUtil.ncm("33043000"));
        assertEquals("03043000", JcUtil.ncm("3043000"));   // 7 dígitos
        assertEquals("00304300", JcUtil.ncm("304300"));    // 6 dígitos
        assertEquals("33043000", JcUtil.ncm("3304,3000")); // vírgula do script
    }

    @Test
    void ncm_invalido_nao_entra() {
        assertEquals("", JcUtil.ncm("00000000"));
        assertEquals("", JcUtil.ncm("123"));
        assertEquals("", JcUtil.ncm(null));
    }

    @Test
    void cest_completa_o_zero_e_recusa_o_invalido() {
        assertEquals("1706900", JcUtil.cest("1706900"));
        assertEquals("0170690", JcUtil.cest("170690"));
        assertEquals("1706900", JcUtil.cest("17.069,00"));
        assertEquals("0017069", JcUtil.cest("17069"));   // SCRIPT: 5 digitos tambem completam
        assertEquals("", JcUtil.cest("0000000"));
        assertEquals("", JcUtil.cest("170"));
    }

    // ── DARF (o CST da origem, que é float) ──────────────────────────────────

    @Test
    void darf_float_perde_a_parte_decimal() {
        assertEquals("102", JcUtil.darf("102.0"));
        assertEquals("500", JcUtil.darf("500.0"));
        assertEquals("60", JcUtil.darf("60"));
        assertEquals("", JcUtil.darf("0.0"));
        assertEquals("", JcUtil.darf(null));
    }

    // ── código de barras ─────────────────────────────────────────────────────

    @Test
    void codigo_de_barras_normal_fica_no_campo_de_barras() {
        assertArrayEquals(new String[]{"7897314622447", ""},
            JcProdutoStep.resolverBarras("7897314622447", "00001"));
    }

    @Test
    void codigo_com_mais_de_13_digitos_vai_para_referencia() {
        assertArrayEquals(new String[]{"", "78973146224470000"},
            JcProdutoStep.resolverBarras("78973146224470000", "00001"));
    }

    @Test
    void codigo_igual_ao_codigo_do_produto_nao_e_codigo_de_barras() {
        assertArrayEquals(new String[]{"", ""}, JcProdutoStep.resolverBarras("00001", "00001"));
        assertArrayEquals(new String[]{"", ""}, JcProdutoStep.resolverBarras(" 00001 ", "00001"));
    }

    // ── tributação ───────────────────────────────────────────────────────────

    private static Map<String, Integer> cstB() {
        Map<String, Integer> m = new HashMap<String, Integer>();
        m.put("102", 15); m.put("500", 19); m.put("300", 17);
        return m;
    }

    private static Map<String, Integer> cstA() {
        Map<String, Integer> m = new HashMap<String, Integer>();
        m.put("00", 1); m.put("60", 8); m.put("40", 5);
        return m;
    }

    @Test
    void simples_sem_darf_cai_em_102() {
        assertArrayEquals(new int[]{15, 289}, JcProdutoStep.resolverSimples("", cstB()));
        assertArrayEquals(new int[]{15, 289}, JcProdutoStep.resolverSimples(null, cstB()));
    }

    @Test
    void simples_traduz_60_para_500_e_marca_cfop_de_st() {
        assertArrayEquals(new int[]{19, 355}, JcProdutoStep.resolverSimples("60", cstB()));
        assertArrayEquals(new int[]{19, 355}, JcProdutoStep.resolverSimples("500", cstB()));
    }

    @Test
    void simples_com_lixo_no_darf_cai_em_102() {
        // O banco do cliente tem 1023, 5102, 540 e outros valores que não são CSOSN.
        assertArrayEquals(new int[]{15, 289}, JcProdutoStep.resolverSimples("1023", cstB()));
        assertArrayEquals(new int[]{15, 289}, JcProdutoStep.resolverSimples("5102", cstB()));
    }

    @Test
    void normal_faz_o_caminho_inverso() {
        assertArrayEquals(new int[]{1, 289}, JcProdutoStep.resolverNormal("102", cstA()));
        assertArrayEquals(new int[]{8, 355}, JcProdutoStep.resolverNormal("500", cstA()));
        assertArrayEquals(new int[]{1, 289}, JcProdutoStep.resolverNormal("", cstA()));
        assertArrayEquals(new int[]{5, 289}, JcProdutoStep.resolverNormal("40", cstA()));
    }

    /* ── O schema do JC muda de cliente para cliente ────────────────────────── */

    private static java.util.Set<String> cols(String... nomes) {
        return new java.util.LinkedHashSet<String>(java.util.Arrays.asList(nomes));
    }

    @Test
    void a_versao_antiga_le_as_colunas_de_nome_enganoso() {
        // Base que já migrou: NCM em PROPRZCON, CEST em FREQCOMP, CST/CSOSN em DARF.
        java.util.Set<String> antiga = cols("CODPRO", "DESCPRO", "PROPRZCON", "FREQCOMP",
                                            "DARF", "CODLAB", "PROMOCAO", "DTREACOM");
        assertEquals("PROPRZCON AS NCM_ORIG", JcUtil.proj(antiga, "NCM_ORIG", JcUtil.COL_NCM));
        assertEquals("FREQCOMP AS CEST_ORIG", JcUtil.proj(antiga, "CEST_ORIG", JcUtil.COL_CEST));
        assertEquals("CODLAB AS FAB_COD",     JcUtil.proj(antiga, "FAB_COD",   JcUtil.COL_FAB));
        assertEquals("DTREACOM AS DT_CAD",    JcUtil.proj(antiga, "DT_CAD",    JcUtil.COL_DATA));
    }

    @Test
    void a_versao_nova_tem_as_colunas_com_o_nome_certo() {
        // Base do cliente do MA: 21.719 produtos, NCM/CEST/CSOSN/CST nomeados, sem DARF.
        java.util.Set<String> nova = cols("CODPRO", "DESCPRO", "NCM", "CEST", "CSOSN", "CST",
                                          "CFOP", "MARCA", "DATAENTRADA");
        assertEquals("NCM AS NCM_ORIG",       JcUtil.proj(nova, "NCM_ORIG",  JcUtil.COL_NCM));
        assertEquals("CEST AS CEST_ORIG",     JcUtil.proj(nova, "CEST_ORIG", JcUtil.COL_CEST));
        assertEquals("MARCA AS FAB_COD",      JcUtil.proj(nova, "FAB_COD",   JcUtil.COL_FAB));
        assertEquals("DATAENTRADA AS DT_CAD", JcUtil.proj(nova, "DT_CAD",    JcUtil.COL_DATA));
    }

    @Test
    void coluna_que_nao_existe_vira_nulo_com_tipo_em_vez_de_derrubar_a_migracao() {
        // Pedir PROPRZCON numa base que não a tem custou a migração inteira: "Invalid column
        // name 'PROPRZCON'" no 4º step, com produto, cliente e contas ainda por migrar.
        java.util.Set<String> nova = cols("CODPRO", "DESCPRO", "NCM");
        assertEquals("CAST(NULL AS VARCHAR(50)) AS PROMOCAO",
                     JcUtil.proj(nova, "PROMOCAO", "PROMOCAO"));
        assertEquals("CAST(NULL AS VARCHAR(50)) AS TRIB_DARF",
                     JcUtil.proj(nova, "TRIB_DARF", "DARF"));
    }

    @Test
    void o_codigo_tributario_vem_da_coluna_que_a_base_tiver() {
        // Antiga: só DARF.
        assertEquals("102", JcProdutoStep.codigoTributario("102.0", null, null));
        // Nova: CSOSN e CST convivem, e o que está zerado quer dizer "não é esta tabela".
        assertEquals("102", JcProdutoStep.codigoTributario(null, "102.0", "0.0"));
        assertEquals("500", JcProdutoStep.codigoTributario(null, "500.0", "0.0"));
        assertEquals("60",  JcProdutoStep.codigoTributario(null, "0.0", "60.0"));
        // Nenhuma das três diz nada: a escada do regime decide (102 no SIMPLES).
        assertEquals("",    JcProdutoStep.codigoTributario(null, "0.0", "0.0"));
        assertArrayEquals(new int[]{15, 289},
            JcProdutoStep.resolverSimples(JcProdutoStep.codigoTributario(null, "0.0", "0.0"), cstB()));
        // CST 60 (ST) chega à tabela B como CSOSN 500, com o CFOP de ST.
        assertArrayEquals(new int[]{19, 355},
            JcProdutoStep.resolverSimples(JcProdutoStep.codigoTributario(null, "0.0", "60.0"), cstB()));
    }

    /* ── Caractere que o destino não guarda ─────────────────────────────────── */

    @Test
    void o_caractere_de_substituicao_sai_em_vez_de_custar_o_cadastro() {
        // O banco do cliente guarda U+FFFD onde o acento já se perdeu lá dentro. A coluna do
        // LC é latin1 e o MySQL recusava a LINHA INTEIRA: eram 29 clientes a menos.
        assertEquals("MARIA DAS GRAAS", JcUtil.txt("MARIA DAS GRA\uFFFDAS"));
        assertEquals("SO FRANCISCO", JcUtil.txt(" S\uFFFDO FRANCISCO "));
        // Acento de verdade cabe em latin1 e continua passando.
        assertEquals("JOÃO MUNIZ", JcUtil.txt("  JOÃO MUNIZ  "));
        assertEquals("AÇÚCAR CRISTAL", JcUtil.txt("AÇÚCAR CRISTAL"));
        assertEquals("", JcUtil.txt(null));
    }
}

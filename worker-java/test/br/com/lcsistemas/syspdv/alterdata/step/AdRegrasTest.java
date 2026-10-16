package br.com.lcsistemas.syspdv.alterdata.step;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * As regras dos steps do ALTERDATA SHOP que não dependem de banco.
 *
 * <p>Números da base de referência (out/2026, 511 MB): 933 produtos, 688 códigos de barras,
 * 757 itens com saldo de estoque (todos negativos), 75 clientes, 4 fornecedores, 47.549
 * títulos no financeiro — 128 a receber e 1 a pagar em aberto.
 */
class AdRegrasTest {

    @Test
    void ncm_e_cest_so_valem_com_o_tamanho_certo() {
        assertEquals("38089119", AdUtil.normNcm("38089119"));
        assertEquals("", AdUtil.normNcm("00000000"));
        assertEquals("", AdUtil.normNcm("3808911"));
        assertEquals("", AdUtil.normNcm(null));
        // O ALTERDATA guarda o NCM em produto.cdipi, e as vezes com ponto.
        assertEquals("19059090", AdUtil.normNcm("1905.90.90"));
        assertEquals("2806200", AdUtil.normCest("2806200"));
        assertEquals("", AdUtil.normCest("0000000"));
        assertEquals("", AdUtil.normCest("280620"));
    }

    @Test
    void o_cadastro_generico_do_alterdata_nao_vira_cadastro_no_lc() {
        // A mesma lista do script do setor: ja' existem como categoria/subcategoria 1.
        assertTrue(AdUtil.generico("Todos"));
        assertTrue(AdUtil.generico("GERAL"));
        assertTrue(AdUtil.generico("diversos"));
        assertTrue(AdUtil.generico("Padrao"));
        assertTrue(AdUtil.generico(""));
        assertFalse(AdUtil.generico("PADARIA"));
        assertFalse(AdUtil.generico("BEBIDAS"));
    }

    @Test
    void o_balcao_nao_e_cliente() {
        assertTrue(AdUtil.ehBalcao("BALCÃO"));
        assertTrue(AdUtil.ehBalcao("CONSUMIDOR FINAL"));
        assertTrue(AdUtil.ehBalcao(""));
        assertFalse(AdUtil.ehBalcao("JK Medicamentos Ltda"));
    }

    @Test
    void o_flag_de_ativo_do_alterdata_e_S() {
        assertTrue(AdUtil.ativo("S"));
        // O sistema nem sempre preenche; vazio nao e' motivo para inativar o cadastro.
        assertTrue(AdUtil.ativo(""));
        assertTrue(AdUtil.ativo(null));
        assertFalse(AdUtil.ativo("N"));
    }

    @Test
    void o_csosn_vira_cst_quando_o_cliente_e_do_regime_normal() {
        // A origem grava sempre CSOSN; na tabela A do LC esses codigos nao existem.
        assertEquals("00", AdUtil.cstNormalDoCsosn("102"));
        assertEquals("00", AdUtil.cstNormalDoCsosn("101"));
        assertEquals("41", AdUtil.cstNormalDoCsosn("400"));
        assertEquals("60", AdUtil.cstNormalDoCsosn("500"));
        assertEquals("90", AdUtil.cstNormalDoCsosn("900"));
        // Sem CSOSN o produto e' tributado normal.
        assertEquals("00", AdUtil.cstNormalDoCsosn(""));
        assertEquals("00", AdUtil.cstNormalDoCsosn(null));
        // Codigo que ja' e' CST da tabela A passa direto.
        assertEquals("60", AdUtil.cstNormalDoCsosn("60"));
    }

    @Test
    void a_unidade_vale_pela_sigla_e_so_se_for_palavra_curta() {
        AdUnidadeStep u = new AdUnidadeStep();
        // Na base de referencia: UN, KG e G — a descricao vem com ponto ("KG.") e viraria
        // uma unidade diferente da que o LC ja' tem.
        assertEquals("KG", u.normalizar("KG."));
        assertEquals("UN", u.normalizar(" un "));
        assertEquals("G", u.normalizar("G"));
        assertEquals("", u.normalizar(""));
        assertEquals("", u.normalizar("CAIXA COM 12"));
        assertEquals("", u.normalizar("12"));
    }

    @Test
    void a_cidade_casa_sem_acento_e_sem_caixa() {
        // Na mesma coluna a origem tem "Ribeirão Preto" e "RIBEIRAO PRETO".
        assertEquals("RIBEIRAO PRETO", AdCidades.normalizar("Ribeirão Preto"));
        assertEquals("RIBEIRAO PRETO", AdCidades.normalizar("RIBEIRAO  PRETO"));
        assertEquals("", AdCidades.normalizar(null));
    }
}

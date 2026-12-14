package br.com.lcsistemas.syspdv.rcafarma.step;

import br.com.lcsistemas.syspdv.config.RegistroSistemas;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Regras do RCA FARMA que nao dependem de banco. Medicoes de 14/12/2026 (Comercio.bak).
 */
class RcaFarmaRegrasTest {

    @Test
    void o_registro_aponta_para_sqlserver_no_schema_dbo() {
        assertEquals("dbo", RcaUtil.SCHEMA);
        assertEquals("sqlserver", RegistroSistemas.origem("rcafarma").tipo);
        assertEquals(RcaUtil.SCHEMA, RegistroSistemas.origem("rcafarma").schema);
    }

    // ── CST/CSOSN vem com o nome do campo grudado no numero ──────────────────────────

    @Test
    void tira_o_prefixo_que_a_origem_gruda_no_codigo() {
        assertEquals("40", RcaUtil.soDigitos("Cst40"));
        assertEquals("102", RcaUtil.soDigitos("Csosn102"));
        assertEquals("500", RcaUtil.soDigitos("Csosn500"));
        assertEquals("", RcaUtil.soDigitos(null));
        assertEquals("", RcaUtil.soDigitos("   "));
    }

    // ── Tributacao ramifica pelo REGIME, nunca por heuristica (CONTRATO §5) ──────────

    @Test
    void no_simples_o_produto_isento_sai_csosn_102_e_o_de_st_sai_500() {
        assertEquals("102", RcaUtil.codigoTributario(true, "Cst40", "Csosn102"));
        assertEquals("500", RcaUtil.codigoTributario(true, "Cst60", "Csosn500"));
    }

    /**
     * O produto isento do RCA sai como <b>40</b> no regime normal, e nao como 00.
     * A origem diz isento; forcar 00 faria a loja cobrar ICMS de mercadoria isenta.
     */
    @Test
    void no_regime_normal_o_isento_sai_cst_40_e_nao_00() {
        assertEquals("40", RcaUtil.codigoTributario(false, "Cst40", "Csosn102"));
        assertNotEquals("00", RcaUtil.codigoTributario(false, "Cst40", "Csosn102"));
        assertEquals("60", RcaUtil.codigoTributario(false, "Cst60", "Csosn500"));
    }

    @Test
    void sem_imposto_na_origem_cai_no_padrao_tributado_do_regime() {
        assertEquals("102", RcaUtil.codigoTributario(true, "", ""));
        assertEquals("00", RcaUtil.codigoTributario(false, "", ""));
    }

    @Test
    void st_e_reconhecida_por_qualquer_um_dos_dois_campos() {
        assertTrue(RcaUtil.temSt("Cst60", "Csosn500"));
        assertTrue(RcaUtil.temSt("Cst60", ""));
        assertTrue(RcaUtil.temSt("", "Csosn500"));
        assertFalse(RcaUtil.temSt("Cst40", "Csosn102"));
        assertFalse(RcaUtil.temSt("Cst00", "Csosn102"));
    }

    @Test
    void cfop_segue_a_st() {
        assertEquals(RcaUtil.CFOP_ST, RcaUtil.cfop(true));
        assertEquals(RcaUtil.CFOP_PADRAO, RcaUtil.cfop(false));
        assertEquals(355, RcaUtil.CFOP_ST);
        assertEquals(289, RcaUtil.CFOP_PADRAO);
    }

    // ── Codigo do produto: balanca quando houver, sequencial no resto ────────────────

    @Test
    void produto_com_codigo_de_balanca_fica_com_ele() {
        RcaUtil.DistribuidorCodigo d = new RcaUtil.DistribuidorCodigo();
        assertEquals("3076", d.para(3076L));
        assertEquals(1, d.getReaproveitados());
        assertEquals(0, d.getDuplicados());
    }

    @Test
    void produto_sem_balanca_recebe_sequencial_comecando_em_um() {
        RcaUtil.DistribuidorCodigo d = new RcaUtil.DistribuidorCodigo();
        assertEquals("1", d.para(0L));
        assertEquals("2", d.para(0L));
        assertEquals("3", d.para(0L));
    }

    /**
     * MEDIDO: 22 codigos de balanca se repetem em 73 produtos. O primeiro fica com o
     * codigo; os demais caem no sequencial. Sem isto, dois produtos sairiam com o MESMO
     * codigo no LC e o caixa chamaria o errado.
     */
    @Test
    void codigo_de_balanca_repetido_nao_sai_duplicado() {
        RcaUtil.DistribuidorCodigo d = new RcaUtil.DistribuidorCodigo();
        assertEquals("3076", d.para(3076L));
        String segundo = d.para(3076L);
        assertNotEquals("3076", segundo);
        assertEquals(1, d.getDuplicados());
        assertEquals(1, d.getReaproveitados());
    }

    /** O sequencial pula o numero que uma balanca ja' tomou. */
    @Test
    void sequencial_nao_colide_com_codigo_de_balanca() {
        RcaUtil.DistribuidorCodigo d = new RcaUtil.DistribuidorCodigo();
        assertEquals("2", d.para(2L));
        assertEquals("1", d.para(0L));
        assertEquals("3", d.para(0L));
    }

    @Test
    void codigo_de_balanca_negativo_ou_zero_nao_vale() {
        RcaUtil.DistribuidorCodigo d = new RcaUtil.DistribuidorCodigo();
        assertEquals("1", d.para(-5L));
        assertEquals(0, d.getReaproveitados());
    }

    /**
     * O sequencial NAO pode roubar um codigo de balanca que ainda vai aparecer.
     *
     * <p>REGRESSAO da prova real de 14/12/2026: o menor CodigoBalanca da base e' 1 e o
     * sequencial tambem comeca em 1. Sem reservar antes, o produto 10 (sem balanca) levava
     * o "1" e o produto 20 (dono do 1) perdia o codigo — 159 perdidos em vez de 51.
     */
    @Test
    void sequencial_nao_rouba_codigo_de_balanca_que_vem_depois() {
        RcaUtil.DistribuidorCodigo d = new RcaUtil.DistribuidorCodigo();
        d.reservar(1L);
        d.reservar(2L);

        assertEquals("3", d.para(0L), "sequencial tem de pular os reservados 1 e 2");
        assertEquals("1", d.para(1L), "o dono do codigo 1 tem de ficar com ele");
        assertEquals("2", d.para(2L), "o dono do codigo 2 tem de ficar com ele");
        assertEquals(2, d.getReaproveitados());
        assertEquals(0, d.getDuplicados(), "nenhum perdeu o codigo");
    }

    /** Reservar nao impede que o repetido de verdade caia no sequencial. */
    @Test
    void reserva_nao_salva_codigo_repetido_na_origem() {
        RcaUtil.DistribuidorCodigo d = new RcaUtil.DistribuidorCodigo();
        d.reservar(7L);

        assertEquals("7", d.para(7L));
        assertEquals("1", d.para(7L), "o segundo com o mesmo codigo cai no sequencial");
        assertEquals(1, d.getDuplicados());
    }

    // ── Estoque: so' o saldo plausivel entra (decisao do operador, 14/12/2026) ───────

    /**
     * MEDIDO: 82 produtos com saldo exatamente 999.999.999 e 1.634 entre 100.000 e esse
     * valor — sentinela, nao estoque. Sobram 12 produtos com saldo plausivel.
     */
    @Test
    void o_teto_do_estoque_separa_sentinela_de_saldo_real() {
        assertEquals(100000d, RcaUtil.ESTOQUE_MAX_PLAUSIVEL, 0.0001);
        assertTrue(999999999d > RcaUtil.ESTOQUE_MAX_PLAUSIVEL);
        assertTrue(100000d <= RcaUtil.ESTOQUE_MAX_PLAUSIVEL);
        assertTrue(100001d > RcaUtil.ESTOQUE_MAX_PLAUSIVEL);
    }
}

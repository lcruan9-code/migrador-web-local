package br.com.lcsistemas.syspdv.sic.step;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * As regras dos steps do SIC que não dependem de banco.
 *
 * <p>Números da base de referência (out/2026, relojoaria): 602 produtos todos com código de 6
 * dígitos e nenhum código de barras, 16 setores, 5.649 clientes, 1.597 títulos a receber com
 * saldo e 2 contas a pagar sem fornecedor.
 */
class SicRegrasTest {

    private static Map<String, Object> linha(String campo, Object valor) {
        Map<String, Object> r = new HashMap<String, Object>();
        r.put(campo, valor);
        return r;
    }

    // ── Código de barras ────────────────────────────────────────────────────

    @Test
    void o_sequencial_de_seis_digitos_do_sic_nao_e_codigo_de_barras() {
        // Os 602 produtos da base vem assim. Mandar isso para codigo_barras faria o PDV
        // esperar bipar um codigo que nao existe em embalagem nenhuma.
        assertFalse(SicProdutoStep.ehCodigoDeBarras("000001"));
        assertFalse(SicProdutoStep.ehCodigoDeBarras("123456"));
    }

    @Test
    void gtin_de_verdade_entra_como_codigo_de_barras() {
        assertTrue(SicProdutoStep.ehCodigoDeBarras("7891234567895"));  // EAN-13
        assertTrue(SicProdutoStep.ehCodigoDeBarras("78912345"));       // EAN-8
        assertTrue(SicProdutoStep.ehCodigoDeBarras("012345678905"));   // UPC-A
        assertTrue(SicProdutoStep.ehCodigoDeBarras("78912"));          // prefixo BR
    }

    @Test
    void codigo_vazio_ou_so_de_zeros_nao_vira_barras() {
        assertFalse(SicProdutoStep.ehCodigoDeBarras(""));
        assertFalse(SicProdutoStep.ehCodigoDeBarras("00000000"));
        assertFalse(SicProdutoStep.ehCodigoDeBarras(null));
        assertFalse(SicProdutoStep.ehCodigoDeBarras("ABC12345"));
    }

    @Test
    void zero_a_esquerda_do_gtin_nao_se_perde() {
        // UPC-A comeca com 0; tirar o zero descaracteriza o codigo.
        assertTrue(SicProdutoStep.ehCodigoDeBarras("012345678905"));
    }

    // ── Tributação ──────────────────────────────────────────────────────────

    @Test
    void o_cst_de_quatro_posicoes_perde_a_origem_da_mercadoria() {
        // Em algumas versoes o SIC grava origem + CSOSN juntos: 0102 e' origem 0, CSOSN 102.
        assertEquals("102", SicProdutoStep.codigoCst("0102"));
        assertEquals("500", SicProdutoStep.codigoCst("0500"));
        // Com tres posicoes ja' e' o codigo puro.
        assertEquals("060", SicProdutoStep.codigoCst("060"));
        assertEquals("", SicProdutoStep.codigoCst(""));
        assertEquals("", SicProdutoStep.codigoCst("  "));
    }

    @Test
    void o_genero_fiscal_sao_os_dois_primeiros_digitos_do_ncm() {
        assertEquals("71", SicProdutoStep.genero("71131900"));
        assertEquals("", SicProdutoStep.genero(""));
    }

    // ── Referência ──────────────────────────────────────────────────────────

    @Test
    void referencia_nao_repete_o_codigo() {
        assertEquals("", SicProdutoStep.referencia(linha("CodInterno", "000001"), "000001"));
        assertEquals("XYZ-9", SicProdutoStep.referencia(linha("CodInterno", "XYZ-9"), "000001"));
    }

    // ── Unidade ─────────────────────────────────────────────────────────────

    @Test
    void unidade_so_vale_se_for_palavra() {
        assertEquals("UN", SicUnidadeStep.normalizar("un"));
        // "UNID," perde so' a pontuacao: UNID e' palavra e entra como unidade propria.
        // Mapear sinonimo para UN seria adivinhacao — o cadastro fica como a origem diz.
        assertEquals("UNID", SicUnidadeStep.normalizar("UNID,"));
        assertEquals("CX", SicUnidadeStep.normalizar(" cx. "));
        // O que a base de referencia tem de lixo no campo.
        assertEquals("", SicUnidadeStep.normalizar("7898091300931"));
        assertEquals("", SicUnidadeStep.normalizar("T!Ue%Z*"));
        assertEquals("", SicUnidadeStep.normalizar("000001"));
        assertEquals("", SicUnidadeStep.normalizar("["));
        assertEquals("", SicUnidadeStep.normalizar("4n"));
        assertEquals("", SicUnidadeStep.normalizar("UNIDADE AVULSA"));
        assertEquals("", SicUnidadeStep.normalizar(""));
    }

    // ── Fabricante ──────────────────────────────────────────────────────────

    @Test
    void a_limpeza_do_fabricante_nao_pode_colar_as_palavras() {
        // O script manual apagava TODO espaco e "SEIKO DO BRASIL" virava "SEIKODOBRASIL".
        assertEquals("SEIKO DO BRASIL", SicUtil.limparFabricante("SEIKO DO BRASIL"));
        assertEquals("ORIENT", SicUtil.limparFabricante("::ORIENT::"));
        assertEquals("CHINA", SicUtil.limparFabricante(" *CHINA* "));
        assertEquals("CASIO", SicUtil.limparFabricante("CASIO()"));
        assertEquals("I.C.MELO", SicUtil.limparFabricante("I.C.MELO"));
        assertEquals("", SicUtil.limparFabricante("  "));
    }

    // ── Chave de ligação ────────────────────────────────────────────────────

    @Test
    void a_chave_de_ligacao_nao_pode_sair_com_ponto_zero() {
        // Controle e LkCliente sao AutoInc/Long no Paradox e chegam como Double: "527.0" de um
        // lado e "527" do outro nunca casariam, e o titulo perderia o dono.
        assertEquals("527", SicUtil.chave(linha("LkCliente", Double.valueOf(527)), "LkCliente"));
        assertEquals("", SicUtil.chave(linha("LkFornec", Double.valueOf(0)), "LkFornec"));
        assertEquals("", SicUtil.chave(new HashMap<String, Object>(), "LkCliente"));
    }

    // ── NCM e CEST ──────────────────────────────────────────────────────────

    @Test
    void ncm_e_cest_so_valem_com_o_tamanho_certo() {
        assertEquals("71131900", SicUtil.normNcm("7113.19.00"));
        assertEquals("", SicUtil.normNcm("00000000"));
        assertEquals("", SicUtil.normNcm("711319"));
        assertEquals("", SicUtil.normNcm(""));
        assertEquals("2805000", SicUtil.normCest("28.050.00"));
        assertEquals("", SicUtil.normCest("0000000"));
    }

    // ── Cliente ─────────────────────────────────────────────────────────────

    @Test
    void o_balcao_nao_entra_no_cadastro() {
        assertTrue(SicClienteStep.ehBalcao("CONSUMIDOR"));
        assertTrue(SicClienteStep.ehBalcao("CONSUMIDOR FINAL"));
        assertTrue(SicClienteStep.ehBalcao("nao cadastrado"));
        assertFalse(SicClienteStep.ehBalcao("ARLENE"));
        assertFalse(SicClienteStep.ehBalcao("FRANCISCO BORGES DE ALENCAR"));
    }

    @Test
    void cnpj_tem_quatorze_digitos_e_cpf_onze() {
        assertTrue(SicClienteStep.ehCnpj("16.595.887/0001-48"));
        assertFalse(SicClienteStep.ehCnpj("000.510.102-67"));
        assertFalse(SicClienteStep.ehCnpj(""));
    }

    // ── Contas a receber ────────────────────────────────────────────────────

    @Test
    void em_aberto_e_o_que_a_origem_marca_como_divida() {
        assertTrue(SicReceberStep.emAberto(linha("DIVIDA", Double.valueOf(18))));
        assertFalse(SicReceberStep.emAberto(linha("DIVIDA", Double.valueOf(0))));
        assertFalse(SicReceberStep.emAberto(new HashMap<String, Object>()));
    }

    @Test
    void o_que_vai_para_o_lc_e_o_saldo_e_nao_o_valor_do_titulo() {
        // Quem ja' pagou metade nao pode reaparecer devendo tudo de novo.
        Map<String, Object> r = new HashMap<String, Object>();
        r.put("Valor", Double.valueOf(100));
        r.put("TotalPago", Double.valueOf(40));
        assertEquals(60.0, SicReceberStep.saldo(r), 0.001);

        // Sem pagamento, o saldo e' o titulo inteiro.
        r.put("TotalPago", Double.valueOf(0));
        assertEquals(100.0, SicReceberStep.saldo(r), 0.001);

        // Pago a mais: melhor migrar o valor cheio do que gravar cobranca de R$ 0,00.
        r.put("TotalPago", Double.valueOf(150));
        assertEquals(100.0, SicReceberStep.saldo(r), 0.001);
    }

    @Test
    void a_parcela_sai_do_campo_proprio_sem_inventar_total() {
        assertEquals("2/2", SicReceberStep.parcela("02"));
        assertEquals("1/3", SicReceberStep.parcela("1/3"));
        assertEquals("1/3", SicReceberStep.parcela(" 1 / 3 "));
        assertEquals("1/1", SicReceberStep.parcela(""));
        assertEquals("1/1", SicReceberStep.parcela("XX"));
        assertEquals("1/1", SicReceberStep.parcela(null));
    }

    // ── Cidade ──────────────────────────────────────────────────────────────

    @Test
    void a_cidade_casa_sem_acento_porque_a_origem_e_digitada_a_mao() {
        // No SIC o operador digitou COROATA e COROATÁ na mesma base.
        assertEquals(SicCidades.normalizar("COROATÁ"), SicCidades.normalizar("COROATA"));
        assertEquals(SicCidades.normalizar("SÃO LUÍS"), SicCidades.normalizar("SAO LUIS"));
        assertEquals("SAO LUIS", SicCidades.normalizar("  são   luis "));
        assertEquals("", SicCidades.normalizar(null));
    }
}

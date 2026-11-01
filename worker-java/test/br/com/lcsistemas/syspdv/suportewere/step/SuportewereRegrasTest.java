package br.com.lcsistemas.syspdv.suportewere.step;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * As regras do SUPORTEWERE que decidem o resultado — e os números medidos que as motivaram.
 *
 * <p>Base do cliente, backup de 24/10/2026: 33.581 produtos, 168 clientes, 347 fornecedores.
 */
class SuportewereRegrasTest {

    // ── Código de barras ────────────────────────────────────────────────────────────

    @Test
    void barra_com_digito_verificador_errado_nao_e_codigo_de_barras() {
        // 1.602 dos 33.241 códigos de 13 dígitos desta base têm o DV errado. Conferir só o
        // tamanho deixaria todos passarem, e nenhum leitor de PDV acharia o produto.
        assertTrue(SwUtil.ehGtin("7891371746597"),  "GTIN real do KIT COLCHA");
        assertTrue(SwUtil.ehGtin("7896733304804"),  "GTIN real da SALSICHA FRIATO");
        assertTrue(SwUtil.ehGtin("7894900530001"),  "GTIN real da AGUA MINERAL");
        assertFalse(SwUtil.ehGtin("7891371746598"), "mesmo GTIN com o DV trocado");
        assertFalse(SwUtil.ehGtin("1234567890123"), "13 dígitos, DV errado");
    }

    @Test
    void tamanho_fora_do_padrao_gtin_nao_passa() {
        assertFalse(SwUtil.ehGtin(""));
        assertFalse(SwUtil.ehGtin(null));
        assertFalse(SwUtil.ehGtin("789137174659"));      // 12 com DV errado
        assertFalse(SwUtil.ehGtin("78913717465971"));    // 14 com DV errado
        assertFalse(SwUtil.ehGtin("789137174659X"));     // tem letra
        assertFalse(SwUtil.ehGtin("12345"));             // tamanho inexistente
    }

    @Test
    void barra_que_e_o_proprio_codigo_do_produto_nao_vira_barra() {
        // 1.676 produtos têm o código interno completado com zeros no lugar da barra, e
        // outros 200 o código puro. É o mesmo dado que já vai em produto.codigo.
        assertTrue(SwUtil.ehEcoDoCodigo("0000000000002", 2),   "ARROZ MARATA");
        assertTrue(SwUtil.ehEcoDoCodigo("258", 258),           "CARNE MACICA, código puro");
        assertTrue(SwUtil.ehEcoDoCodigo("0000000006399", 6399), "PERNIL C/OSSO");
        assertFalse(SwUtil.ehEcoDoCodigo("7896733304804", 12), "GTIN de verdade do produto 12");
        assertFalse(SwUtil.ehEcoDoCodigo("", 12));
    }

    @Test
    void duas_grafias_da_mesma_barra_sao_uma_barra_so() {
        // O AjusteGeralStep roda DEPOIS do produto e tira os zeros de enchimento, então
        // 0000000000505 e 505 terminam iguais no arquivo entregue. Deduplicar pela barra
        // crua deixava a duplicata nascer depois: a primeira prova real saiu com 48 códigos
        // de barras repetidos, apesar do controle do step. A chave tem que ser a forma final.
        assertEquals(br.com.lcsistemas.syspdv.step.GtinValidator.normalizar("0000000000505"),
                     br.com.lcsistemas.syspdv.step.GtinValidator.normalizar("505"),
                     "com e sem enchimento é a mesma barra");
        assertEquals("7896733304804",
                     br.com.lcsistemas.syspdv.step.GtinValidator.normalizar("7896733304804"),
                     "GTIN de verdade não é tocado");
    }

    // ── Tributação ──────────────────────────────────────────────────────────────────

    @Test
    void o_cst_da_origem_vira_dois_digitos() {
        // cadgrptrb02 guarda o CST como int: o 0 tem que virar "00", não "0".
        assertEquals("00", SwProdutoStep.doisDigitos(0));
        assertEquals("20", SwProdutoStep.doisDigitos(20));
        assertEquals("40", SwProdutoStep.doisDigitos(40));
        assertEquals("41", SwProdutoStep.doisDigitos(41));
        assertEquals("60", SwProdutoStep.doisDigitos(60));
        assertEquals("00", SwProdutoStep.doisDigitos(-1), "produto sem grupo cai em tributada");
    }

    @Test
    void no_simples_a_substituicao_tributaria_nao_se_perde() {
        // O risco real: CST 60 (ST retida) virar 102 no SIMPLES faria o PDV cobrar de novo
        // um ICMS que já foi retido. 60 tem que virar 500.
        assertEquals("500", SwProdutoStep.paraCsosn(60));
        assertEquals("102", SwProdutoStep.paraCsosn(0));
        assertEquals("102", SwProdutoStep.paraCsosn(20));
        assertEquals("300", SwProdutoStep.paraCsosn(40), "isenta");
        assertEquals("900", SwProdutoStep.paraCsosn(90));
    }

    // ── Títulos ─────────────────────────────────────────────────────────────────────

    @Test
    void no_pagar_o_sufixo_do_documento_e_a_parcela() {
        // 12627615/1, /2, /3 — 4.770 títulos a pagar usam isso.
        assertEquals("1", SwReceberStep.parcela("12627615/1"));
        assertEquals("2", SwReceberStep.parcela("12627615/2"));
        assertEquals("3", SwReceberStep.parcela("12627617/3"));
    }

    @Test
    void no_receber_o_sufixo_e_a_forma_de_recebimento_e_nao_a_parcela() {
        // PIX1 em 51.904 títulos, CT1 em 29.007, DN, DF. Tratar isso como parcela escreveria
        // "PIX1" na coluna de parcela de metade da carteira.
        assertEquals("1", SwReceberStep.parcela("10/PIX1"));
        assertEquals("1", SwReceberStep.parcela("6670/CT1"));
        assertEquals("1", SwReceberStep.parcela("1234/DN"));
        assertEquals("1", SwReceberStep.parcela("12991/DF"));
        assertEquals("1", SwReceberStep.parcela("12991"), "sem sufixo é parcela única");
        assertEquals("1", SwReceberStep.parcela(""));
        assertEquals("1", SwReceberStep.parcela(null));
    }

    // ── Telefone ────────────────────────────────────────────────────────────────────

    @Test
    void o_telefone_junta_ddd_e_numero_so_com_digito() {
        // O DDD da origem manda quando é válido: 99 é o interior do MA, de onde vem a maior
        // parte destes clientes, e trocá-lo pelo 98 da capital daria telefone errado.
        assertEquals("9999999999", SwUtil.telefone("99", "99999999", "98"));
        assertEquals("98984460000", SwUtil.telefone("98", "984460000", "98"));
    }

    @Test
    void ddd_que_nao_tem_dois_digitos_cai_no_padrao_do_estado() {
        // A origem traz DDD com 3 e 4 dígitos, e há o "0000".
        assertEquals("983515000", SwUtil.telefone("000", "3515000", "98"));
        assertEquals("983515000", SwUtil.telefone("0000", "3515000", "98"));
        assertEquals("983515000", SwUtil.telefone("", "3515000", "98"));
    }

    @Test
    void numero_formatado_e_numero_que_ja_tem_ddd_nao_quebram() {
        // Um fornecedor vem como "(11)5508-1234".
        assertEquals("1155081234", SwUtil.telefone("", "(11)5508-1234", "98"));
        // 10 ou 11 dígitos já trazem o DDD: não leva outro na frente.
        assertEquals("9832001234", SwUtil.telefone("98", "9832001234", "98"));
    }

    @Test
    void numero_vazio_ou_so_zero_nao_vira_telefone() {
        assertEquals("", SwUtil.telefone("98", "", "98"));
        assertEquals("", SwUtil.telefone("98", "00000000", "98"));
        assertEquals("", SwUtil.telefone("0000", "0000000", "98"));
    }
}

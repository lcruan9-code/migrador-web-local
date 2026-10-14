package br.com.lcsistemas.syspdv.siac.step;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Regras do SIAC que não dependem de banco.
 *
 * <p>Os números vêm da pasta de referência (out/2026): 164 tabelas {@code .DBF}, 1.532 produtos
 * vivos no {@code SACMERC}, 38 grupos, 1 cliente (o balcão), nenhum fornecedor, 141.841 linhas
 * no {@code SACDUPR} (3.386 em aberto) e 1.637 no {@code SACDUPP} (todas baixadas).
 */
class SiacRegrasTest {

    private static Map<String, Object> linha(Object... pares) {
        Map<String, Object> m = new LinkedHashMap<String, Object>();
        for (int i = 0; i + 1 < pares.length; i += 2) m.put(String.valueOf(pares[i]), pares[i + 1]);
        return m;
    }

    @Test
    void o_grupo_do_produto_sao_os_tres_primeiros_digitos() {
        // O SACMERC guarda grupo+subgrupo junto: 00101 e' o grupo 001 (CALCAS FEMININAS) com
        // o subgrupo 01. A SACGRUPO cadastra so' os tres primeiros.
        assertEquals("001", SiacUtil.grupoDe("00101"));
        assertEquals("002", SiacUtil.grupoDe("00201"));
        assertEquals("008", SiacUtil.grupoDe("00801"));
        // Grupo ja' curto fica como esta'.
        assertEquals("001", SiacUtil.grupoDe("001"));
        assertEquals("", SiacUtil.grupoDe(null));
    }

    @Test
    void a_situacao_tributaria_junta_origem_e_codigo() {
        // SITTRIB = '0102' e' origem 0 com CSOSN 102 — 886 dos 1.532 produtos.
        assertArrayEquals2(new String[]{"0", "102"}, SiacUtil.origemECodigo("0102"));
        assertArrayEquals2(new String[]{"0", "105"}, SiacUtil.origemECodigo("0105"));
        // 642 produtos vem em branco.
        assertArrayEquals2(new String[]{"", ""}, SiacUtil.origemECodigo(""));
        assertArrayEquals2(new String[]{"", ""}, SiacUtil.origemECodigo(null));
        // Origem sem codigo nao inventa codigo.
        assertArrayEquals2(new String[]{"1", ""}, SiacUtil.origemECodigo("1000"));
    }

    @Test
    void ncm_so_vale_com_oito_digitos_e_cest_com_sete() {
        assertEquals("61045300", SiacUtil.normNcm("61045300"));
        assertEquals("", SiacUtil.normNcm("00000000"));
        assertEquals("", SiacUtil.normNcm("6104530"));
        // O CEST '280500' da pasta tem 6 digitos e nao vale; '2805000' vale.
        assertEquals("2805000", SiacUtil.normCest("2805000"));
        assertEquals("0100800", SiacUtil.normCest("0100800"));
        assertEquals("", SiacUtil.normCest("280500"));
    }

    @Test
    void o_codigo_de_barras_mantem_os_zeros_a_esquerda() {
        // Tirar zero a esquerda destroi GTIN: 073952422091 (CALCA JEANS LAUNIX) e' um UPC-A de
        // 12 digitos; sem o zero vira 11, que nao e' comprimento de GTIN, e o corretor do
        // AjusteGeralStep tira do campo. Na primeira versao isso custou 98 codigos de barras.
        List<String> b = SiacProdutoStep.barrasDe(linha("COD_BARR", "073952422091"));
        assertEquals(1, b.size());
        assertEquals("073952422091", b.get(0));
    }

    @Test
    void os_quatro_codigos_de_barras_viram_quatro_linhas() {
        // O SACMERC guarda ate' quatro no mesmo registro; o LC tem uma coluna so'.
        List<String> b = SiacProdutoStep.barrasDe(linha(
            "COD_BARR", "7019245845546", "COD_BARR1", "7891234567895",
            "COD_BARR2", "", "COD_BARR3", "7019245845546"));
        assertEquals(2, b.size(), "repetido nao vira linha a mais: " + b);
        assertTrue(b.contains("7019245845546"));
        assertTrue(b.contains("7891234567895"));
    }

    @Test
    void produto_sem_codigo_de_barras_ainda_rende_uma_linha() {
        // 2 dos 1.532 produtos da pasta nao tem nenhum codigo; nao podem sumir do catalogo.
        assertEquals(1, SiacProdutoStep.barrasDe(linha("COD_BARR", "")).size());
        assertEquals("", SiacProdutoStep.barrasDe(linha("COD_BARR", "")).get(0));
        // Campo so' com zeros tambem nao e' codigo.
        assertEquals("", SiacProdutoStep.barrasDe(linha("COD_BARR", "0000000000")).get(0));
    }

    @Test
    void em_aberto_e_o_que_nao_tem_baixa() {
        // No SACDUPR, 138.455 das 141.841 linhas estao baixadas com PAGO='B'.
        assertTrue(SiacReceberStep.emAberto(linha("DATPAG", "", "PAGO", "")));
        assertFalse(SiacReceberStep.emAberto(linha("DATPAG", "2023-03-23", "PAGO", "B")));
        assertFalse(SiacReceberStep.emAberto(linha("DATPAG", "", "PAGO", "B")));
        assertFalse(SiacReceberStep.emAberto(linha("DATPAG", "", "PAGO", "S")));
    }

    @Test
    void o_valor_e_o_que_falta_receber() {
        assertEquals(130.19, SiacReceberStep.valorEmAberto(
            linha("VALOR", Double.valueOf(130.19), "VLPAGO", Double.valueOf(0))), 0.001);
        // Pagamento parcial: vai a diferenca.
        assertEquals(30.0, SiacReceberStep.valorEmAberto(
            linha("VALOR", Double.valueOf(100), "VLPAGO", Double.valueOf(70))), 0.001);
        // Conta que daria zero ou negativo cai para o valor do titulo — melhor que R$ 0,00.
        assertEquals(100.0, SiacReceberStep.valorEmAberto(
            linha("VALOR", Double.valueOf(100), "VLPAGO", Double.valueOf(100))), 0.001);
    }

    @Test
    void a_parcela_sai_do_numero_da_duplicata() {
        // O SIAC grava 000014/01.
        assertEquals("1/1", SiacReceberStep.parcela("000014/01"));
        assertEquals("2/2", SiacReceberStep.parcela("000014/02"));
        assertEquals("1/1", SiacReceberStep.parcela("000014"));
        assertEquals("1/1", SiacReceberStep.parcela(""));
        assertEquals("1/1", SiacReceberStep.parcela("000014/XX"));
    }

    @Test
    void o_balcao_nao_e_cliente() {
        // O unico cadastro da SACCLI e' o CONSUMIDOR, com CONSFIM='S'.
        assertTrue(SiacClienteStep.ehBalcao(linha("CONSFIM", "S"), "CONSUMIDOR"));
        assertTrue(SiacClienteStep.ehBalcao(linha("CONSFIM", ""), "CONSUMIDOR FINAL"));
        assertFalse(SiacClienteStep.ehBalcao(linha("CONSFIM", "N"), "MARIA DA SILVA"));
    }

    @Test
    void o_ibge_do_siac_vem_como_texto() {
        assertEquals(Integer.valueOf(2607901), SiacCidades.ibge("2607901"));
        assertEquals(Integer.valueOf(2607901), SiacCidades.ibge("26079012"));
        assertEquals(null, SiacCidades.ibge("260790"));
        assertEquals(null, SiacCidades.ibge(""));
        assertEquals(null, SiacCidades.ibge(null));
    }

    private static void assertArrayEquals2(String[] esperado, String[] real) {
        assertEquals(esperado.length, real.length);
        for (int i = 0; i < esperado.length; i++) {
            assertEquals(esperado[i], real[i], "posicao " + i);
        }
    }
}

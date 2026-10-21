package br.com.lcsistemas.syspdv.teksistemas.step;

import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * As regras dos steps do TEK Sistemas que não dependem de banco.
 *
 * <p>Números da base de referência (out/2026, Firebird ODS 11.0, 423 MB): 13.872 produtos
 * (12.358 com código de barras, 175 códigos alternativos distintos, 7.418 com estoque negativo
 * e 34 acima de cem mil), 672 fabricantes, 103 fornecedores, 707 clientes e 3.201 títulos a
 * receber em aberto — R$ 573.538,94.
 */
class TekRegrasTest {

    @Test
    void o_estoque_absurdo_vira_zero_e_o_negativo_passa() {
        // 34 produtos passam de cem mil unidades; o campeao e' uma sandalia com 790.973.
        // Decisao do operador em 21/10/2026: zerar aqui. Negativo quem zera e' o AjusteGeral,
        // no fim da migracao, para todos os sistemas — por isso passa inteiro por aqui.
        assertEquals(0.0, TekUtil.estoqueSaneado(790973), 0.0001);
        assertEquals(0.0, TekUtil.estoqueSaneado(100001), 0.0001);
        assertEquals(100000.0, TekUtil.estoqueSaneado(100000), 0.0001);
        assertEquals(47.0, TekUtil.estoqueSaneado(47), 0.0001);
        assertEquals(-647.0, TekUtil.estoqueSaneado(-647), 0.0001);
    }

    @Test
    void o_ncm_zerado_do_sistema_nao_e_ncm() {
        // 6.468 produtos gravam '00000000' no lugar de deixar nulo.
        assertEquals("", TekUtil.normNcm("00000000"));
        assertEquals("30049079", TekUtil.normNcm("30049079"));
        assertEquals("30045020", TekUtil.normNcm("3004.50.20"));
        assertEquals("", TekUtil.normNcm("8044000"));
        assertEquals("", TekUtil.normNcm(null));
    }

    @Test
    void o_cest_vale_com_sete_digitos() {
        assertEquals("2004800", TekUtil.normCest("2004800"));
        assertEquals("1702600", TekUtil.normCest("17.026.00"));
        assertEquals("", TekUtil.normCest("0000000"));
        assertEquals("", TekUtil.normCest("20048"));
    }

    @Test
    void o_flag_que_tira_do_ar_e_o_S() {
        // No TEK a coluna e' BLOQUEIO: 'S' bloqueado, 'N' liberado — o contrario do ativo.
        assertTrue(TekUtil.ativo("N"));
        assertTrue(TekUtil.ativo(""));
        assertTrue(TekUtil.ativo(null));
        assertFalse(TekUtil.ativo("S"));
    }

    @Test
    void o_codigo_de_barras_curto_demais_nao_e_barras() {
        // A origem guarda lixo nessas colunas: '0', um digito solto, cinco digitos.
        assertEquals("7896041190014", TekUtil.normBarras("7896041190014"));
        assertEquals("78960822", TekUtil.normBarras("78960822"));
        assertEquals("", TekUtil.normBarras("0"));
        assertEquals("", TekUtil.normBarras("00000"));
        assertEquals("", TekUtil.normBarras("12345"));
        assertEquals("", TekUtil.normBarras("789604119001455"));
        assertEquals("", TekUtil.normBarras(null));
    }

    @Test
    void os_cinco_codigos_de_barras_viram_linhas_sem_repetir() {
        // CODIGOBARRAS2 que repete o primeiro nao gera linha (produtos 211, 338 e 590 da base
        // de referencia fazem isso); o '0' tambem nao.
        assertEquals(Arrays.asList("7791293046259", "7791293046235"),
            TekProdutoStep.barrasDistintas("7791293046259", "7791293046235", null, null, null));
        assertEquals(Arrays.asList("7896041190014"),
            TekProdutoStep.barrasDistintas("7896041190014", "7896041190014", "", "", ""));
        assertEquals(Arrays.asList("7896382502590"),
            TekProdutoStep.barrasDistintas("7896382502590", "0", null, null, null));
        // Produto sem barras ainda assim e' um produto: uma linha, com a coluna em branco.
        assertEquals(Arrays.asList(""), TekProdutoStep.barrasDistintas("", "", "", "", ""));
        // O segundo codigo sozinho (produto 193 da base) vira a barra principal.
        assertEquals(Arrays.asList("7896002909594"),
            TekProdutoStep.barrasDistintas("", "7896002909594", null, null, null));
    }

    @Test
    void o_csosn_vira_cst_quando_o_cliente_e_do_regime_normal() {
        // A base de referencia tem 102 (13.868 produtos) e 500 (4).
        assertEquals("00", TekUtil.cstNormalDoCsosn("102"));
        assertEquals("60", TekUtil.cstNormalDoCsosn("500"));
        assertEquals("41", TekUtil.cstNormalDoCsosn("400"));
        assertEquals("90", TekUtil.cstNormalDoCsosn("900"));
        assertEquals("00", TekUtil.cstNormalDoCsosn(""));
    }

    @Test
    void o_cst_de_pis_zerado_e_nao_tributado() {
        assertEquals("99", TekProdutoStep.normCstPisCofins("99"));
        assertEquals("99", TekProdutoStep.normCstPisCofins("0"));
        assertEquals("99", TekProdutoStep.normCstPisCofins("000"));
        assertEquals("99", TekProdutoStep.normCstPisCofins(null));
        assertEquals("49", TekProdutoStep.normCstPisCofins("49"));
        assertEquals("01", TekProdutoStep.normCstPisCofins("01"));
    }

    @Test
    void a_unidade_vale_pela_sigla_e_so_se_for_palavra_curta() {
        // No TEK a unidade e' a APRESENTACAO: UN em 13.870 produtos e UND em 2.
        TekUnidadeStep u = new TekUnidadeStep();
        assertEquals("UN", u.normalizar("un"));
        assertEquals("UND", u.normalizar(" Und "));
        assertEquals("", u.normalizar(""));
        assertEquals("", u.normalizar("CAIXA COM 12"));
    }

    @Test
    void a_pessoa_juridica_sai_do_documento_antes_do_flag() {
        // O campo PESSOA e' digitado a' mao (706 'F' e 1 'J' na base); um CNPJ de 14 digitos
        // vale mais que um 'F' deixado no padrao.
        assertTrue(TekClienteStep.juridica("F", "02796653000154"));
        assertTrue(TekClienteStep.juridica("J", ""));
        assertFalse(TekClienteStep.juridica("F", "02457657270"));
        assertFalse(TekClienteStep.juridica("", ""));
    }

    @Test
    void a_parcela_do_titulo_vira_n_sobre_n() {
        // A origem guarda 0 (titulo de venda) ou 1 (lancamento manual).
        assertEquals("1/1", TekReceberStep.parcela("0"));
        assertEquals("1/1", TekReceberStep.parcela("1"));
        assertEquals("1/1", TekReceberStep.parcela(""));
        assertEquals("3/3", TekReceberStep.parcela("3"));
    }

    @Test
    void a_cidade_vem_pelo_codigo_ibge() {
        // FRK_CIDADE = CIDADE.PRK = o proprio IBGE (1301001 = Carauari/AM, onde a loja fica).
        java.util.Map<Integer, int[]> cidades = new java.util.HashMap<Integer, int[]>();
        cidades.put(Integer.valueOf(1301001), new int[]{ 77, 1 });
        assertEquals(77, TekFornecedorStep.resolverCidade(cidades, "1301001", 9, 9)[0]);
        assertEquals(1, TekFornecedorStep.resolverCidade(cidades, "1301001", 9, 9)[1]);
        // Sem codigo casavel vai o padrao escolhido no portal, nunca desaparece.
        assertEquals(9, TekFornecedorStep.resolverCidade(cidades, "9999999", 9, 9)[0]);
        assertEquals(9, TekFornecedorStep.resolverCidade(cidades, "", 9, 9)[0]);
        assertEquals(9, TekFornecedorStep.resolverCidade(cidades, null, 9, 9)[0]);
    }
}

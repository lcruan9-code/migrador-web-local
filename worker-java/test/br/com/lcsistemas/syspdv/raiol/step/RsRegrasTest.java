package br.com.lcsistemas.syspdv.raiol.step;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * As regras dos steps do RAIOL SISTEMAS que não dependem de banco.
 *
 * <p>Números da base de referência (out/2026, Firebird ODS 12, 1,2 GB — uma fruteira): 1.442
 * produtos (878 de balança, 1.192 com código de barras aproveitável), 39 grupos, 77 marcas,
 * 20 cadastros de pessoa (15 clientes, 16 fornecedores), {@code CRECEBER} vazia e 33 títulos a
 * pagar em aberto (R$ 24.194,52).
 */
class RsRegrasTest {

    @Test
    void o_codigo_do_produto_sai_do_prefixo_de_balanca() {
        // O PREFIXO_BALANCA vem no formato de etiqueta: todos os 878 preenchidos comecam com
        // 2, o prefixo que a balanca usa para dizer "codigo de peso". Esse 2 nao e do produto.
        assertEquals("000003", RsProdutoStep.codigoDoProduto("2000003"));
        // 6 caracteres: tira o 2, sobram 5, e o lpad do script completa ate 6.
        assertEquals("000345", RsProdutoStep.codigoDoProduto("20345"));
        // Sem prefixo nao ha codigo interno — a origem nao tem outro.
        assertEquals("", RsProdutoStep.codigoDoProduto(""));
        assertEquals("", RsProdutoStep.codigoDoProduto(null));
        // Um caractere so nao entra no lpad (o script pede length > 1).
        assertEquals("7", RsProdutoStep.codigoDoProduto("27"));
    }

    @Test
    void produto_de_balanca_e_o_que_termina_com_seis_digitos() {
        assertEquals(6, RsProdutoStep.codigoDoProduto("2000003").length());
        assertEquals(6, RsProdutoStep.codigoDoProduto("20345").length());
        assertFalse(RsProdutoStep.codigoDoProduto("").length() == RsProdutoStep.CODIGO_BALANCA);
    }

    @Test
    void o_primeiro_digito_do_csticms_e_a_origem_e_nao_o_cst() {
        // CSTICMS tem 3 digitos: origem + CST. '041' e origem 0 + CST 41. A base tem '000' em
        // 1.360 produtos, '041' em 66, '040' em 6 e '060' em 1.
        Map<String, Integer> csts = new HashMap<String, Integer>();
        for (String c : new String[]{ "00", "41", "60", "90" }) csts.put(c, Integer.valueOf(1));
        assertEquals("00", RsProdutoStep.cstDoScript("000", csts));
        assertEquals("41", RsProdutoStep.cstDoScript("041", csts));
        assertEquals("60", RsProdutoStep.cstDoScript("060", csts));
        // O de-para do script: 400 -> 41, 500 -> 60, 102 -> 00.
        assertEquals("41", RsProdutoStep.cstDoScript("0400", csts));
        assertEquals("60", RsProdutoStep.cstDoScript("0500", csts));
        assertEquals("00", RsProdutoStep.cstDoScript("0102", csts));
        // Codigo que nao existe na tabela do regime cai no 00.
        assertEquals("00", RsProdutoStep.cstDoScript("0777", csts));
        assertEquals("00", RsProdutoStep.cstDoScript("", csts));
    }

    @Test
    void o_csosn_do_simples_tem_o_seu_proprio_depara() {
        Map<String, Integer> csts = new HashMap<String, Integer>();
        for (String c : new String[]{ "102", "300", "500", "900" }) csts.put(c, Integer.valueOf(1));
        // Os dois que a base usa: 102 (1.423 produtos) e 500 (9).
        assertEquals("102", RsProdutoStep.csosnDoScript("102", csts));
        assertEquals("500", RsProdutoStep.csosnDoScript("500", csts));
        assertEquals("102", RsProdutoStep.csosnDoScript("0", csts));
        assertEquals("102", RsProdutoStep.csosnDoScript("20", csts));
        assertEquals("300", RsProdutoStep.csosnDoScript("50", csts));
        assertEquals("500", RsProdutoStep.csosnDoScript("60", csts));
        assertEquals("900", RsProdutoStep.csosnDoScript("90", csts));
        assertEquals("102", RsProdutoStep.csosnDoScript("", csts));
    }

    @Test
    void o_codigo_de_barras_curto_demais_nao_e_barras() {
        // 250 produtos trazem 2, 3 ou 4 caracteres no CODBARRA: numeracao interna, nao GTIN.
        assertEquals("7898969840033", RsUtil.normBarras("7898969840033"));
        assertEquals("", RsUtil.normBarras("123"));
        assertEquals("", RsUtil.normBarras("0000"));
        assertEquals("", RsUtil.normBarras(null));
    }

    @Test
    void o_telefone_sem_ddd_recebe_o_do_para() {
        // mysql.formatar_telefone(fone, 91) do script: 91 e o DDD do Para, onde a loja fica.
        assertEquals("9193414551", RsUtil.fone("(91) 9341-4551"));
        assertEquals("9132053236", RsUtil.fone("9132053236"));
        assertEquals("9134211234", RsUtil.fone("34211234"));
        assertEquals("", RsUtil.fone(""));
        assertEquals("", RsUtil.fone(null));
    }

    @Test
    void o_cadastro_generico_fica_de_fora() {
        // Nesta base o generico e DIVERSOS, em MAIUSCULA nos dois cadastros. O script compara
        // com 'Diversos'; no MySQL o collation e case-insensitive e pega, no Firebird nao —
        // por isso a comparacao aqui e sempre sem caixa e sem acento.
        String[] cat = { "GERAL", "DIVERSOS", "PADRAO" };
        assertTrue(RsUtil.generico("DIVERSOS", cat));
        assertTrue(RsUtil.generico("Diversos", cat));
        assertTrue(RsUtil.generico(" geral ", cat));
        assertFalse(RsUtil.generico("ACOUGUE", cat));
        String[] fab = { "PADRAO", "NAO IDENTIFICADO", "GERAL", "DIVERSOS" };
        assertTrue(RsUtil.generico("Não Identificado", fab));
        assertFalse(RsUtil.generico("NAO IDENTIFICADO", cat));
    }

    @Test
    void o_flag_que_tira_do_ar_e_o_N() {
        // 59 dos 1.442 produtos estao com ATIVO = 'N'.
        assertTrue(RsUtil.ativo("S"));
        assertTrue(RsUtil.ativo(""));
        assertFalse(RsUtil.ativo("N"));
    }

    @Test
    void o_balcao_da_origem_nao_entra() {
        // O LC ja traz o seu consumidor de fabrica; migrar o da origem duplica o cadastro
        // (contrato secao 5). Na base da Fruteira Regis e' a pessoa de codigo 1,
        // "CONSUMIDOR FINAL" — e ela esta marcada como CLI e como FORN.
        assertTrue(RsUtil.ehBalcao("CONSUMIDOR FINAL"));
        assertTrue(RsUtil.ehBalcao("Consumidor"));
        assertTrue(RsUtil.ehBalcao("BALCAO"));
        assertTrue(RsUtil.ehBalcao(" a vista "));
        assertTrue(RsUtil.ehBalcao(""));
        assertTrue(RsUtil.ehBalcao(null));
        assertFalse(RsUtil.ehBalcao("CONSUMIDORA DE ALIMENTOS LTDA"));
        assertFalse(RsUtil.ehBalcao("FRUTEIRA REGIS"));
    }

    @Test
    void a_pessoa_juridica_sai_do_documento_antes_do_tipo() {
        assertTrue(RsPessoaStep.juridica("FISICA", "40109800000160"));
        assertFalse(RsPessoaStep.juridica("", "02457657270"));
    }
}

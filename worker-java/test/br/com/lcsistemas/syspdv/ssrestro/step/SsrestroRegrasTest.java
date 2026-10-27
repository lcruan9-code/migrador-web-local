package br.com.lcsistemas.syspdv.ssrestro.step;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * As regras dos steps do SS RESTRO que não dependem de banco.
 *
 * <p>Números da base de referência (out/2026, SQL Server 2014, .bak de 129,8 MB, banco
 * RECANTO): 109 tabelas, 276 produtos (nenhum com código de barras, nenhum com NCM/CEST/CST),
 * 211 clientes (um deles o balcão "(GERAL)"), 135 contrapartes em {@code Fornecedores} (22 com
 * papel de gente da casa), 46.484 títulos em {@code Contas} — dos quais 657 a receber
 * (R$ 88.114,10) e 77 a pagar (R$ 24.131,89) realmente em aberto.
 */
class SsrestroRegrasTest {

    @Test
    void o_balcao_e_o_codigo_zero_mas_geraldo_nao_e_balcao() {
        // Nesta origem o balcao e' o codigo 0, de nome "(GERAL)". A base tambem tem o cliente
        // 86 "GERALDO": com startsWith ou contains ele viraria balcao e sumiria junto com os
        // titulos dele. Por isso a comparacao e' de palavra inteira, com o parentese removido.
        assertTrue(SsrestroUtil.ehBalcao("0", "(GERAL)"));
        assertTrue(SsrestroUtil.ehBalcao("0", "QUALQUER NOME"));
        assertTrue(SsrestroUtil.ehBalcao("77", "(GERAL)"));
        assertTrue(SsrestroUtil.ehBalcao("77", "CONSUMIDOR FINAL"));
        assertTrue(SsrestroUtil.ehBalcao("77", "BALCAO"));
        assertFalse(SsrestroUtil.ehBalcao("86", "GERALDO"));
        assertFalse(SsrestroUtil.ehBalcao("12", "CONSUMIDORA DE ALIMENTOS LTDA"));
        assertFalse(SsrestroUtil.ehBalcao("5", "RESTAURANTE GIRAMUNDO"));
    }

    @Test
    void o_documento_recompoe_o_zero_que_o_decimal_comeu() {
        // CNPJ e CPF sao decimal(18,0) nesta origem: os 5 CNPJs da base chegaram com 12 e 13
        // digitos, nenhum com 14. Sem recompor, o documento entra invalido no LC.
        assertEquals("09120052000176", SsrestroUtil.documento("9120052000176", 14));
        assertEquals("00120052000176", SsrestroUtil.documento("120052000176", 14));
        assertEquals("09120052000176", SsrestroUtil.documento("09120052000176", 14));
        assertEquals("00123456789", SsrestroUtil.documento("123456789", 11));
        // Zero puro e' "nao tem", nao documento.
        assertEquals("", SsrestroUtil.documento("0", 14));
        assertEquals("", SsrestroUtil.documento("0000", 14));
        assertEquals("", SsrestroUtil.documento("", 14));
        assertEquals("", SsrestroUtil.documento(null, 14));
        // Mais digitos que o tipo comporta nao e' documento.
        assertEquals("", SsrestroUtil.documento("123456789012345", 14));
    }

    @Test
    void em_aberto_e_o_que_tem_saldo_nao_o_que_nao_tem_data_de_baixa() {
        // O criterio desta origem e' o SALDO: Contas.Status e' 0 nos 46.484 titulos, e ha'
        // titulo com ValorPago cobrindo o valor e DataDePagamento nula — pago sem data.
        // Sao os 54 do oagar.xls do operador, que por isso NAO entram.
        assertEquals(100.0, SsrestroContas.saldo(100.0, 0, 0, 0), 0.0001);
        assertEquals(0.0,   SsrestroContas.saldo(100.0, 0, 0, 100.0), 0.0001);
        assertEquals(40.0,  SsrestroContas.saldo(100.0, 0, 0, 60.0), 0.0001);
        // Acrescimo aumenta e desconto diminui o que resta a cobrar.
        assertEquals(110.0, SsrestroContas.saldo(100.0, 10.0, 0, 0), 0.0001);
        assertEquals(90.0,  SsrestroContas.saldo(100.0, 0, 10.0, 0), 0.0001);
        // Pago a mais nao vira credito: o step so' migra saldo > 0.
        assertTrue(SsrestroContas.saldo(100.0, 0, 0, 150.0) <= 0.0);
    }

    @Test
    void a_direcao_do_titulo_vem_do_historico_e_so_depois_da_conta() {
        // Contas.Natureza vale 1, -1 ou 0 — e o 0 esta' em 579 titulos (R$ 107.236,57) que
        // nenhum relatorio do operador mostra. Historicos.Natureza resolve esses, e foi
        // conferido que concorda 100% com Contas.Natureza nos 45.905 em que as duas se
        // pronunciam (zero discordancia).
        assertEquals(1,  SsrestroContas.direcao("1", "1"));
        assertEquals(-1, SsrestroContas.direcao("-1", "-1"));
        // O 0 da conta cede ao historico: e' dai' que saem os 364 a receber e 77 a pagar.
        assertEquals(1,  SsrestroContas.direcao("1", "0"));
        assertEquals(-1, SsrestroContas.direcao("-1", "0"));
        // Sem historico, vale a conta.
        assertEquals(1,  SsrestroContas.direcao("", "1"));
        assertEquals(-1, SsrestroContas.direcao(null, "-1"));
        // Ninguem se pronuncia: o titulo fica de fora, contado no log.
        assertEquals(0,  SsrestroContas.direcao("0", "0"));
        assertEquals(0,  SsrestroContas.direcao(null, null));
    }

    @Test
    void a_parcela_sai_no_formato_do_lc() {
        assertEquals("1/10", SsrestroContas.parcela("1", "10"));
        assertEquals("4/10", SsrestroContas.parcela("4", "10"));
        // A origem grava decimal em coluna com cara de inteiro: corta no ponto.
        assertEquals("3/12", SsrestroContas.parcela("3.000", "12.000"));
        // Sem as duas pontas nao da' para montar a fracao.
        assertEquals("1/1", SsrestroContas.parcela("", "10"));
        assertEquals("1/1", SsrestroContas.parcela("0", "0"));
        assertEquals("1/1", SsrestroContas.parcela(null, null));
    }

    @Test
    void a_tributacao_sai_do_regime_porque_a_origem_nao_tem_nenhuma() {
        // Nao existe NCM, CEST, CST nem CSOSN em nenhuma das 109 tabelas, e
        // Produtos.Tributacao e' 'I' nos 276 produtos. Com um unico valor para tudo nao ha'
        // de-para: quem decide e' o regime do portal (contrato, secao de tributacao).
        assertEquals("102", SsrestroUtil.codigoTributario(true));
        assertEquals("00",  SsrestroUtil.codigoTributario(false));
        // Nenhum dos dois e' substituicao tributaria: o CFOP e' 289 nos dois regimes.
        assertFalse(SsrestroUtil.ehSubstituicao(SsrestroUtil.codigoTributario(true)));
        assertFalse(SsrestroUtil.ehSubstituicao(SsrestroUtil.codigoTributario(false)));
        assertTrue(SsrestroUtil.ehSubstituicao("500"));
        assertTrue(SsrestroUtil.ehSubstituicao("60"));
    }

    @Test
    void o_identificador_acentuado_sai_entre_colchetes() {
        // O schema desta origem e' escrito em portugues com acento: Produtos_Inventarios,
        // Descricao, Lancamentos, Historicos, Garcon. Colchete e' o que o SQL Server aceita
        // para qualquer nome, e o apelido ASCII livra o step de depender do acento.
        assertEquals("[Produtos_Inventários]", SsrestroUtil.id("Produtos_Inventários"));
        assertEquals("[Período]", SsrestroUtil.id("Período"));
        assertEquals("[a]]b]", SsrestroUtil.id("a]b"));

        java.util.Set<String> cols = new java.util.HashSet<String>();
        cols.add("DESCRIÇÃO");
        assertEquals("CAST(p.[Descrição] AS VARCHAR(50)) AS descricao",
                     SsrestroUtil.txt(cols, "p", "Descrição", "descricao", 50));
        // Coluna que a base do cliente nao tem vira NULL projetado, nao erro de SQL.
        assertEquals("CAST(NULL AS VARCHAR(50)) AS apelido",
                     SsrestroUtil.txt(cols, "p", "Apelido", "apelido", 50));
    }

    @Test
    void o_numero_chega_com_ponto_decimal_do_cast_do_sql_server() {
        // CAST(money AS VARCHAR) devolve ponto decimal. A regra so' troca o separador quando
        // ha' virgula, entao "123.45" nao vira 12345.
        assertEquals(123.45, SsrestroUtil.num("123.45"), 0.0001);
        assertEquals(123.45, SsrestroUtil.num("123.4500"), 0.0001);
        assertEquals(1234.56, SsrestroUtil.num("1.234,56"), 0.0001);
        assertEquals(-1167.0, SsrestroUtil.num("-1167.0000"), 0.0001);
        assertEquals(0.0, SsrestroUtil.num(""), 0.0001);
        assertEquals(0.0, SsrestroUtil.num(null), 0.0001);
    }

    @Test
    void nome_que_nao_tem_letra_nem_digito_nao_e_cadastro() {
        assertTrue(SsrestroUtil.temNome("FILE DE FRANGO"));
        assertTrue(SsrestroUtil.temNome("7UP 2L"));
        assertFalse(SsrestroUtil.temNome(":"));
        assertFalse(SsrestroUtil.temNome("  -- "));
        assertFalse(SsrestroUtil.temNome(""));
        assertFalse(SsrestroUtil.temNome(null));
    }

    @Test
    void o_codigo_vira_chave_estavel_de_mapa() {
        // O mesmo codigo chega como "12", "012" ou "12.000" conforme o tipo real da coluna;
        // sem normalizar, o titulo nao acha o cliente e e' descartado em silencio.
        assertEquals("12", SsrestroUtil.chave("12"));
        assertEquals("12", SsrestroUtil.chave("012"));
        assertEquals("12", SsrestroUtil.chave("12.000"));
        assertEquals("0", SsrestroUtil.chave("0"));
        assertEquals("", SsrestroUtil.chave(""));
        assertEquals("", SsrestroUtil.chave(null));
    }
}

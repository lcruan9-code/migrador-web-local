package br.com.lcsistemas.syspdv.sysala.step;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Regras do SYS ALA que não dependem de banco.
 *
 * <p>Números da base do cliente medida em 27/11/2026: 35.619 produtos, 3.211 clientes, 564
 * fornecedores, 7.560 títulos a receber em aberto (R$ 1.066.741,91 no relatório do próprio
 * sistema) e 17.289 títulos a pagar <b>sem nenhuma baixa</b>.
 */
class SysAlaRegrasTest {

    /* ── Tributação: cada regime lê a SUA coluna e a SUA tabela ────────────── */

    /** Tabela 'B' do LC — CSOSN, que o SIMPLES usa. */
    private static Map<String, Integer> cstB() {
        Map<String, Integer> m = new HashMap<String, Integer>();
        m.put("102", 15); m.put("201", 17); m.put("300", 21); m.put("400", 22);
        m.put("500", 19); m.put("900", 23);
        return m;
    }

    /** Tabela 'A' do LC — CST, que o NORMAL usa. */
    private static Map<String, Integer> cstA() {
        Map<String, Integer> m = new HashMap<String, Integer>();
        m.put("00", 1); m.put("10", 2); m.put("20", 4); m.put("40", 5); m.put("41", 6);
        m.put("60", 8);
        return m;
    }

    /**
     * O defeito que este teste impede: resolver um regime e deixar o outro sobrescrever
     * (contrato §5, defeito do LC WEB). No SYS ALA é especialmente fácil cair nisso, porque a
     * origem traz as DUAS colunas preenchidas nos 35.619 produtos — {@code prod_codcst} (CST) e
     * {@code prod_cst_simples} (CSOSN). Cada regime lê a sua.
     */
    @Test
    void cadaRegimeLeASuaColunaEASuaTabela() {
        // O mesmo produto: CST 060 no NORMAL, CSOSN 500 no SIMPLES. Os dois são ST.
        int[] normal = SysAlaProdutoStep.resolver("060", cstA(), false);
        int[] simples = SysAlaProdutoStep.resolver("500", cstB(), true);

        assertEquals(8, normal[0], "NORMAL tem de achar o CST 60 na tabela 'A'");
        assertEquals(19, simples[0], "SIMPLES tem de achar o CSOSN 500 na tabela 'B'");
        assertEquals(355, normal[1], "CST 60 e' substituicao tributaria");
        assertEquals(355, simples[1], "CSOSN 500 e' substituicao tributaria");
    }

    /**
     * {@code character(3)} da origem: "060" é o CST 60, mas "500" é o CSOSN 500 inteiro.
     * Tirar o zero à esquerda de um e não do outro é o que faz os dois regimes funcionarem.
     */
    @Test
    void zeroAEsquerdaSaiDoCstMasNaoDoCsosn() {
        assertEquals("00", SysAlaUtil.cst("000"));
        assertEquals("60", SysAlaUtil.cst("060"));
        assertEquals("40", SysAlaUtil.cst("040"));
        assertEquals("41", SysAlaUtil.cst("041"));
        assertEquals("102", SysAlaUtil.cst("102"));
        assertEquals("500", SysAlaUtil.cst("500"));
        assertEquals("300", SysAlaUtil.cst("300"));
        assertEquals("400", SysAlaUtil.cst("400"));
    }

    /** Os quatro valores que a base de referência tem em cada coluna, no regime certo. */
    @Test
    void osQuatroValoresDeCadaRegimeResolvem() {
        Map<String, Integer> a = cstA();
        for (String cst : new String[]{ "000", "060", "040", "041" }) {
            assertTrue(SysAlaProdutoStep.resolver(cst, a, false)[0] > 0,
                "NORMAL deveria resolver o CST " + cst + " da base de referencia");
        }
        Map<String, Integer> b = cstB();
        for (String csosn : new String[]{ "102", "500", "300", "400" }) {
            assertTrue(SysAlaProdutoStep.resolver(csosn, b, true)[0] > 0,
                "SIMPLES deveria resolver o CSOSN " + csosn + " da base de referencia");
        }
    }

    /** Código que não existe na tabela do regime cai no neutro, nunca em -1. */
    @Test
    void codigoDesconhecidoCaiNoNeutroDoRegime() {
        assertEquals(cstA().get("00").intValue(),
            SysAlaProdutoStep.resolver("999", cstA(), false)[0]);
        assertEquals(cstB().get("102").intValue(),
            SysAlaProdutoStep.resolver("999", cstB(), true)[0]);
        // Lixo do legado também: a coluna e' NOT NULL, entao chega "----" e "X'00'".
        assertEquals(cstA().get("00").intValue(),
            SysAlaProdutoStep.resolver("----", cstA(), false)[0]);
        assertEquals(cstB().get("102").intValue(),
            SysAlaProdutoStep.resolver("", cstB(), true)[0]);
    }

    /** CFOP 289 é o padrão; 355 só para quem tem substituição tributária. */
    @Test
    void cfopSoVira355ComSubstituicaoTributaria() {
        assertEquals(289, SysAlaProdutoStep.resolver("000", cstA(), false)[1]);
        assertEquals(289, SysAlaProdutoStep.resolver("040", cstA(), false)[1]);
        assertEquals(289, SysAlaProdutoStep.resolver("041", cstA(), false)[1]);
        assertEquals(355, SysAlaProdutoStep.resolver("060", cstA(), false)[1]);

        assertEquals(289, SysAlaProdutoStep.resolver("102", cstB(), true)[1]);
        assertEquals(289, SysAlaProdutoStep.resolver("300", cstB(), true)[1]);
        assertEquals(289, SysAlaProdutoStep.resolver("400", cstB(), true)[1]);
        assertEquals(355, SysAlaProdutoStep.resolver("500", cstB(), true)[1]);
    }

    @Test
    void substituicaoTributariaCobreOsCodigosCertos() {
        for (String st : new String[]{ "10", "30", "60", "70", "201", "202", "203", "500" }) {
            assertTrue(SysAlaProdutoStep.ehSubstituicao(st), st + " envolve ST");
        }
        for (String semSt : new String[]{ "00", "20", "40", "41", "102", "300", "400", "900" }) {
            assertFalse(SysAlaProdutoStep.ehSubstituicao(semSt), semSt + " nao envolve ST");
        }
    }

    /* ── Código de barras ──────────────────────────────────────────────────── */

    /** Barra normal passa inteira, e a referência convive com ela. */
    @Test
    void barraNormalPassaComReferencia() {
        assertArrayEquals(new String[]{ "7891152801781", "ABC-12", "" },
            SysAlaProdutoStep.resolverBarra("7891152801781", "ABC-12"));
    }

    /**
     * Barra maior que a coluna do destino <b>não se perde</b>: vira referência.
     * Jogar fora seria apagar o único identificador do produto.
     */
    @Test
    void barraLongaViraReferenciaEmVezDeSumir() {
        String longa = "123456789012345678";   // 18 caracteres, a coluna tem 15
        String[] r = SysAlaProdutoStep.resolverBarra(longa, "");
        assertEquals("", r[0], "a barra longa nao cabe no destino");
        assertEquals(longa, r[1], "mas tem de sobreviver na referencia");
        assertEquals("longa", r[2]);
    }

    /** Barra longa não atropela uma referência que já existia. */
    @Test
    void barraLongaNaoApagaReferenciaExistente() {
        String[] r = SysAlaProdutoStep.resolverBarra("123456789012345678", "REF-ORIGINAL");
        assertEquals("", r[0]);
        assertEquals("REF-ORIGINAL", r[1], "a referencia do cadastro vale mais que a barra longa");
    }

    /** Referência que só repete a barra não entra duas vezes. */
    @Test
    void referenciaIgualABarraSai() {
        assertArrayEquals(new String[]{ "7891152801781", "", "" },
            SysAlaProdutoStep.resolverBarra("7891152801781", "7891152801781"));
    }

    /** Produto sem barra nenhuma não quebra — são 1.433 na base de referência. */
    @Test
    void produtoSemBarraNaoQuebra() {
        assertArrayEquals(new String[]{ "", "", "" }, SysAlaProdutoStep.resolverBarra(null, null));
        assertArrayEquals(new String[]{ "", "REF", "" }, SysAlaProdutoStep.resolverBarra("  ", "REF"));
    }

    /* ── Cidade: o nome é digitado à mão, sem FK ───────────────────────────── */

    /**
     * O SYS ALA guarda o NOME da cidade em {@code varchar(50)}, digitado. "SÃO PAULO" tem de
     * casar com "SAO PAULO" da tabela do LC, senão o cliente cai na cidade padrão da tela.
     */
    @Test
    void nomeDeCidadeCasaSemAcentoESemCaixa() {
        assertEquals(SysAlaCidades.chaveNome("São Paulo"), SysAlaCidades.chaveNome("SAO PAULO"));
        assertEquals(SysAlaCidades.chaveNome("Vitória da Conquista"),
                     SysAlaCidades.chaveNome("VITORIA DA CONQUISTA"));
        assertEquals(SysAlaCidades.chaveNome("Açailândia"), SysAlaCidades.chaveNome("ACAILANDIA"));
    }

    /** Espaço duplicado digitado à mão não pode separar a mesma cidade em duas. */
    @Test
    void espacoRepetidoNaoSeparaCidade() {
        assertEquals(SysAlaCidades.chaveNome("Bom  Jesus"), SysAlaCidades.chaveNome("Bom Jesus"));
        assertEquals("BOM JESUS", SysAlaCidades.chaveNome("  bom   jesus  "));
    }

    /* ── Categoria ─────────────────────────────────────────────────────────── */

    /**
     * Nome genérico não vira categoria — e a comparação é por IGUALDADE, nunca por
     * {@code LIKE}. A lição é do UNIPLUS, onde um {@code LIKE '%GERAL%'} jogaria fora 201
     * produtos de categoria boa ("ACESSÓRIOS EM GERAL", "DOCES EM GERAL").
     */
    @Test
    void genericoEhPorIgualdadeNuncaPorLike() {
        assertTrue(SysAlaUtil.generico("DIVERSOS"));
        assertTrue(SysAlaUtil.generico("diversos"));
        assertTrue(SysAlaUtil.generico("  Geral  "));
        assertTrue(SysAlaUtil.generico(""));

        assertFalse(SysAlaUtil.generico("PRODUTOS DIVERSOS"),
            "contem 'DIVERSOS' mas e' uma categoria de verdade");
        assertFalse(SysAlaUtil.generico("ACESSORIOS EM GERAL"),
            "contem 'GERAL' mas e' uma categoria de verdade");
        assertFalse(SysAlaUtil.generico("LIMPEZA"));
        assertFalse(SysAlaUtil.generico("PERFUMARIA"));
    }

    /* ── Balcão: não migra, e leva os títulos dele junto ───────────────────── */

    /**
     * O cliente 1 "CONSUMIDOR" é o balcão e não migra (contrato §5). Os 80 títulos em aberto
     * dele, R$ 16.651,96, saem junto — é por isso que o ReceberStep loga esse número separado.
     */
    @Test
    void consumidorEhBalcaoENaoMigra() {
        assertTrue(SysAlaUtil.balcao("CONSUMIDOR"));
        assertTrue(SysAlaUtil.balcao("consumidor"));
        assertTrue(SysAlaUtil.balcao(" CONSUMIDOR FINAL "));

        assertFalse(SysAlaUtil.balcao("CONSUMIDOR SILVA"), "e' gente, nao o balcao");
        assertFalse(SysAlaUtil.balcao("MARIA DOS SANTOS"));
        assertFalse(SysAlaUtil.balcao(null));
    }

    /* ── NCM e CEST ────────────────────────────────────────────────────────── */

    @Test
    void ncmRecuperaZeroAEsquerdaEDescartaEnchimento() {
        assertEquals("01012100", SysAlaUtil.ncm("01012100"));
        assertEquals("01012100", SysAlaUtil.ncm("1012100"), "7 digitos perderam o zero");
        assertEquals("", SysAlaUtil.ncm("00000000"), "NCM de enchimento nao vale");
        assertEquals("", SysAlaUtil.ncm("123"));
        assertEquals("", SysAlaUtil.ncm(null));
    }

    @Test
    void cestRecuperaZeroAEsquerdaEDescartaEnchimento() {
        assertEquals("0100100", SysAlaUtil.cest("0100100"));
        assertEquals("0100100", SysAlaUtil.cest("100100"), "6 digitos perderam o zero");
        assertEquals("", SysAlaUtil.cest("0000000"));
        assertEquals("", SysAlaUtil.cest(""));
    }

    /* ── Valores ───────────────────────────────────────────────────────────── */

    /** O destino tem {@code double(12,4)}: valor absurdo vira 0 em vez de estourar o INSERT. */
    @Test
    void valorQueNaoCabeNoDestinoViraZero() {
        assertEquals(1234.56, SysAlaUtil.clamp(1234.56), 0.0001);
        assertEquals(0.0, SysAlaUtil.clamp(Double.NaN), 0.0001);
        assertEquals(0.0, SysAlaUtil.clamp(Double.POSITIVE_INFINITY), 0.0001);
        assertEquals(0.0, SysAlaUtil.clamp(1e12), 0.0001);
        assertEquals(-50.0, SysAlaUtil.clamp(-50.0), 0.0001,
            "negativo e' legitimo: o AjusteGeralStep zera estoque negativo no fim");
    }

    @Test
    void digitosTiraMascaraDeDocumentoETelefone() {
        assertEquals("12345678901", SysAlaUtil.digitos("123.456.789-01"));
        assertEquals("73982431936", SysAlaUtil.digitos("(73) 98243-1936"));
        assertEquals("", SysAlaUtil.digitos(null));
    }
}

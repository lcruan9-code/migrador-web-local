package br.com.lcsistemas.syspdv.imendes.step;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Regras do iMendes que não dependem de banco.
 *
 * <p>Bases de referência medidas em 30/11/2026: ALZEMIR VARIEDADES (2.660 produtos, 2 clientes,
 * 0 fornecedores) e PARAISO INFANTIL (498 produtos, 2 clientes, 0 fornecedores), as duas
 * Firebird 3.0 / ODS 12 com 629 e 582 tabelas.
 */
class ImendesRegrasTest {

    /** Tabela 'B' do LC — CSOSN, que o SIMPLES usa. */
    private static Map<String, Integer> cstB() {
        Map<String, Integer> m = new HashMap<String, Integer>();
        m.put("101", 14); m.put("102", 15); m.put("201", 17); m.put("500", 19);
        m.put("900", 23);
        return m;
    }

    /** Tabela 'A' do LC — CST, que o NORMAL usa. */
    private static Map<String, Integer> cstA() {
        Map<String, Integer> m = new HashMap<String, Integer>();
        m.put("00", 1); m.put("10", 2); m.put("40", 5); m.put("60", 8);
        return m;
    }

    /* ── Saldo: negativo vira zero, e isso vale ANTES de gravar ───────────── */

    @Test
    void saldoNegativoViraZero() {
        // Na ALZEMIR são 220 produtos negativos, somando -698 unidades.
        assertEquals(0.0, ImendesUtil.saldo(-1.0), 0.0001);
        assertEquals(0.0, ImendesUtil.saldo(-698.0), 0.0001);
        assertEquals(0.0, ImendesUtil.saldo(0.0), 0.0001);
    }

    @Test
    void saldoPositivoPassaInteiro() {
        assertEquals(13.0, ImendesUtil.saldo(13.0), 0.0001);
        assertEquals(9074.95, ImendesUtil.saldo(9074.95), 0.0001);
    }

    @Test
    void saldoGuardaOTetoDaColuna() {
        assertEquals(99999999.9999, ImendesUtil.saldo(1e12), 0.0001);
        assertEquals(0.0, ImendesUtil.saldo(Double.NaN), 0.0001);
    }

    /* ── NCM: '00000000' é ausência, não NCM ──────────────────────────────── */

    @Test
    void ncmZeradoNaoEhNcm() {
        // 1 ocorrência na ALZEMIR, 4 na PARAISO.
        assertEquals("", ImendesUtil.ncm("00000000"));
        assertEquals("", ImendesUtil.ncm("0000.00.00"));
    }

    @Test
    void ncmValidoSaiSoComDigitos() {
        assertEquals("61099000", ImendesUtil.ncm("6109.90.00"));
        assertEquals("61099000", ImendesUtil.ncm("61099000"));
    }

    @Test
    void ncmComTamanhoErradoEhDescartado() {
        assertEquals("", ImendesUtil.ncm("610990"));     // 6 dígitos
        assertEquals("", ImendesUtil.ncm(""));
        assertEquals("", ImendesUtil.ncm(null));
    }

    /* ── Tributação: cada regime lê a SUA coluna e a SUA tabela ───────────── */

    @Test
    void oSimplesLeOCsosnNaTabelaB() {
        // O iMendes grava o CSOSN com 4 dígitos: "0102" é o CSOSN 102.
        assertArrayEquals(new int[]{ 15, 289 },
            ImendesProdutoStep.resolver("0102", cstB(), true));
        assertArrayEquals(new int[]{ 14, 289 },
            ImendesProdutoStep.resolver("0101", cstB(), true));
    }

    @Test
    void oNormalLeOCstNaTabelaA() {
        assertArrayEquals(new int[]{ 1, 289 }, ImendesProdutoStep.resolver("000", cstA(), false));
        assertArrayEquals(new int[]{ 8, 355 }, ImendesProdutoStep.resolver("060", cstA(), false));
    }

    /**
     * O 060 é o caso que já foi a produção errado em outro sistema: mercadoria com ICMS retido
     * por substituição. Se virar 102 no SIMPLES, o PDV cobra imposto já pago.
     */
    @Test
    void aSubstituicaoTributariaTrocaOCfop() {
        assertEquals(355, ImendesProdutoStep.resolver("060", cstA(), false)[1]);
        assertEquals(355, ImendesProdutoStep.resolver("0500", cstB(), true)[1]);
        assertEquals(289, ImendesProdutoStep.resolver("000", cstA(), false)[1]);
        assertEquals(289, ImendesProdutoStep.resolver("0102", cstB(), true)[1]);
    }

    /**
     * O prefixo do CSOSN de 4 dígitos é interno do iMendes: <b>"2500" e "0500" são o MESMO
     * CSOSN 500</b>, e os dois têm de virar substituição tributária.
     *
     * <p>Medido na ALZEMIR: 1.973 linhas com "2500" mais 544 com "0500" dão <b>2.517</b>, e a
     * mesma base tem <b>2.521</b> produtos com CST "060" e 2.521 com {@code TIPO_TRIBUTACAO =
     * "Substituição Tributária"}. Três contagens independentes apontando para o mesmo conjunto.
     *
     * <p>Este teste existe porque a primeira versão dele supôs o contrário — que "2500" era
     * código desconhecido e cairia no neutro. Se fosse, 1.973 produtos sairiam como tributação
     * normal e o PDV cobraria ICMS de mercadoria já retida.
     */
    @Test
    void oPrefixoDoCsosnDeQuatroDigitosEhInterno() {
        assertArrayEquals(new int[]{ 19, 355 },
            ImendesProdutoStep.resolver("2500", cstB(), true));
        assertArrayEquals(new int[]{ 19, 355 },
            ImendesProdutoStep.resolver("0500", cstB(), true));
        // 2101/2102/2103 (ALZEMIR) são 101/102/103 pelo mesmo corte.
        assertEquals(14, ImendesProdutoStep.resolver("2101", cstB(), true)[0]);
        assertEquals(15, ImendesProdutoStep.resolver("2102", cstB(), true)[0]);
    }

    @Test
    void codigoQueOLcNaoConheceCaiNoNeutroDoRegime() {
        // 999 não é CSOSN: cai no 102.
        assertEquals(cstB().get("102").intValue(),
            ImendesProdutoStep.resolver("0999", cstB(), true)[0]);
        assertEquals(cstA().get("00").intValue(),
            ImendesProdutoStep.resolver("", cstA(), false)[0]);
        assertEquals(cstA().get("00").intValue(),
            ImendesProdutoStep.resolver(null, cstA(), false)[0]);
    }

    @Test
    void aPerguntaEhContraATabelaDoRegimeNuncaContraAsDuas() {
        // "101" existe só na tabela B. No NORMAL ele não pode ser encontrado: cai no neutro.
        assertEquals(cstA().get("00").intValue(),
            ImendesProdutoStep.resolver("101", cstA(), false)[0]);
    }

    /* ── Balcão: o consumidor final não migra ─────────────────────────────── */

    @Test
    void oConsumidorFinalNaoMigra() {
        // Código 0, "CONSUMIDOR": existe nas duas bases e é 1 das 2 únicas linhas de cada uma.
        assertTrue(ImendesUtil.ehConsumidorFinal(0, "CONSUMIDOR"));
        assertTrue(ImendesUtil.ehConsumidorFinal(5, "CONSUMIDOR FINAL"));
        assertTrue(ImendesUtil.ehConsumidorFinal(5, "BALCAO"));
    }

    @Test
    void clienteDeVerdadeMigra() {
        // Os dois únicos clientes reais das bases.
        assertFalse(ImendesUtil.ehConsumidorFinal(2,
            "CAMARA MUNICIPAL DE VEREADORES DE MANOEL URBANO"));
        assertFalse(ImendesUtil.ehConsumidorFinal(1, "HERNANDES ATACADO E DISTRIBUICAO LTDA"));
    }

    /* ── Empresa: o CRT da origem vira o texto do LC ──────────────────────── */

    @Test
    void oCrtViraORegimeDoCadastro() {
        // As duas lojas do cliente são CRT 1.
        assertEquals("Simples Nacional", ImendesEmpresaStep.regimeDoCrt("1"));
        assertEquals("Regime Normal", ImendesEmpresaStep.regimeDoCrt("3"));
        assertEquals("Simples Nacional", ImendesEmpresaStep.regimeDoCrt(""));
        assertEquals("Simples Nacional", ImendesEmpresaStep.regimeDoCrt(null));
    }

    /* ── Dígitos ──────────────────────────────────────────────────────────── */

    @Test
    void digitosLimpaMascaraDeDocumento() {
        assertEquals("58032239000123", ImendesUtil.digitos("58.032.239/0001-23"));
        assertEquals("69940000", ImendesUtil.digitos("69940-000"));
        assertEquals("", ImendesUtil.digitos("(  )     -"));
    }
}

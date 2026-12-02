package br.com.lcsistemas.syspdv.agilize.step;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * A regra de código do AGILIZE SISTEMAS — a única em que ele diverge do PRODO.
 *
 * <p>Ela vem de dois comandos do script do setor, nesta ordem:
 * <pre>
 *   select if(length(trim(prefixo_balanca))&gt;=1, prefixo_balanca, codigo) ...
 *   update ... set codigo = substr(codigo,2,length(codigo))
 *          where pode_balanca = 'S' and codigo like '20%';
 * </pre>
 *
 * <p>Por que o teste existe mesmo sem caso real: na base entregue (BANCO.FDB, medida em
 * 02/12/2026) PREFIXO_BALANCA está vazio nos 362 produtos e PRODUTO_PESADO é 'N' nos 362 —
 * a regra não troca um único código ali. O catálogo registra <b>6 migrações AGILIZE feitas
 * à mão</b> antes desta, e é nelas que a regra valeu. Sem teste, ela entraria no worker sem
 * nenhuma evidência de que funciona.
 */
class AgilizeCodigoProdutoTest {

    /* ── Sem prefixo de balança: o código é o CODIGO da origem ────────────── */

    @Test
    void semPrefixoUsaOCodigoDaOrigem() {
        assertEquals("1234", AgilizeProdutoStep.codigoDe(1234, null, "N"));
        assertEquals("1234", AgilizeProdutoStep.codigoDe(1234, "", "N"));
        assertEquals("1234", AgilizeProdutoStep.codigoDe(1234, "   ", "N"));
    }

    @Test
    void oCasoDesteCliente362ProdutosSemPrefixoENenhumPesado() {
        // PREFIXO_BALANCA vazio + PRODUTO_PESADO 'N' → código intacto.
        assertEquals("1", AgilizeProdutoStep.codigoDe(1, "", "N"));
        assertEquals("362", AgilizeProdutoStep.codigoDe(362, null, "N"));
    }

    /* ── Com prefixo: ele é o código, e o '2' inicial cai se for balança ──── */

    @Test
    void comPrefixoOPrefixoViraOCodigo() {
        assertEquals("987654", AgilizeProdutoStep.codigoDe(1234, "987654", "N"));
    }

    @Test
    void balancaComPrefixo20PerdeOPrimeiroDigito() {
        // "2001234" → "001234": cai SÓ o primeiro caractere, não os dois.
        assertEquals("001234", AgilizeProdutoStep.codigoDe(1234, "2001234", "S"));
        assertEquals("0567",   AgilizeProdutoStep.codigoDe(9, "20567", "S"));
    }

    @Test
    void produtoComumComecandoEm20NaoPerdeNada() {
        // O corte é condicionado a pode_balanca = 'S'. Sem isso, "20..." fica inteiro.
        assertEquals("2001234", AgilizeProdutoStep.codigoDe(1234, "2001234", "N"));
        assertEquals("2050",    AgilizeProdutoStep.codigoDe(2050, null, "N"));
    }

    @Test
    void balancaQueNaoComecaEm20FicaInteira() {
        assertEquals("1901234", AgilizeProdutoStep.codigoDe(1234, "1901234", "S"));
        assertEquals("777",     AgilizeProdutoStep.codigoDe(777, null, "S"));
    }

    /* ── Detalhes que já quebraram em outros sistemas ─────────────────────── */

    @Test
    void espacoEmVoltaDoPrefixoNaoEntraNoCodigo() {
        assertEquals("001234", AgilizeProdutoStep.codigoDe(1234, "  2001234  ", "S"));
        assertEquals("987654", AgilizeProdutoStep.codigoDe(1234, " 987654 ", "N"));
    }

    @Test
    void aFlagDeBalancaNaoDiferenciaMaiusculaDeMinuscula() {
        assertEquals("001234", AgilizeProdutoStep.codigoDe(1234, "2001234", "s"));
    }
}

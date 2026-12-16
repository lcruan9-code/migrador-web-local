package br.com.lcsistemas.host_hotline.step;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * O pacote isolado do host_hotline (Clipp e Gdoor5) tinha so' a normalizacao de zeros:
 * GTIN invalido FICAVA no campo de codigo de barras. Estes casos travam a ordem
 * catalogada da realocacao, a mesma do AjusteGeralStep do syspdv.
 */
class GtinRealocacaoTest {

    private static Map<String, Object> produto(String cod, String ref, String barras) {
        Map<String, Object> p = new HashMap<String, Object>();
        p.put("codigo", cod);
        p.put("referencia", ref);
        p.put("codigo_barras", barras);
        p.put("observacoes", "MIGRADO DO SISTEMA CLIPP");
        return p;
    }

    private static Map<String, Object> corrigir(Map<String, Object> p) {
        new AjusteGeralStep().corrigirGtinMem(p);
        return p;
    }

    @Test
    @DisplayName("GTIN valido fica onde esta")
    void valido_fica() {
        Map<String, Object> p = corrigir(produto("", "", "7891000315507"));
        assertEquals("7891000315507", p.get("codigo_barras"));
        assertEquals("", p.get("codigo"));
    }

    @Test
    @DisplayName("com os dois livres, vai para a REFERENCIA (ordem nova)")
    void destino_preferido_e_a_referencia() {
        Map<String, Object> p = corrigir(produto("", "", "123"));
        assertEquals("123", p.get("referencia"));
        assertEquals("", p.get("codigo"));
        assertEquals("", p.get("codigo_barras"));
    }

    @Test
    @DisplayName("referencia ocupada: so' entao vai para o codigo")
    void referencia_ocupada_vai_para_o_codigo() {
        Map<String, Object> p = corrigir(produto("", "REF1", "123"));
        assertEquals("123", p.get("codigo"));
        assertEquals("REF1", p.get("referencia"));
        assertEquals("", p.get("codigo_barras"));
    }

    @Test
    @DisplayName("prefixo fora da lista do LC sai do campo, mesmo com o DV certo")
    void prefixo_recusado_pelo_lc_sai_do_campo() {
        // 6923561501028: 13 digitos e DV correto, mas o prefixo 692 nao esta na lista
        // do Util.ValidacaoGTIN do PI.jar — o LC recusa ao salvar o produto.
        Map<String, Object> p = corrigir(produto("", "", "6923561501028"));
        assertEquals("", p.get("codigo_barras"));
        assertEquals("6923561501028", p.get("referencia"));
    }

    @Test
    @DisplayName("os dois ocupados: anexa na observacao sem apagar o que ja estava")
    void invalido_vai_para_a_observacao() {
        Map<String, Object> p = corrigir(produto("C1", "REF1", "123"));
        String obs = String.valueOf(p.get("observacoes"));
        assertTrue(obs.startsWith("MIGRADO DO SISTEMA CLIPP"), obs);
        assertTrue(obs.contains("CODIGO MIGRADO: (123)"), obs);
        assertEquals("", p.get("codigo_barras"));
    }

    @Test
    @DisplayName("zeros de enchimento saem antes de julgar, e rodar duas vezes nao muda")
    void normaliza_e_e_idempotente() {
        Map<String, Object> p = corrigir(produto("", "", "0000078942653"));
        assertEquals("78942653", p.get("codigo_barras"));
        corrigir(p);
        assertEquals("78942653", p.get("codigo_barras"));
        assertEquals("", p.get("codigo"));
    }
}

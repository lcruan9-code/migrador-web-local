package br.com.lcsistemas.syspdv.step;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Testes do {@link GtinValidator} — validação GS1 e normalização de zeros de
 * enchimento à esquerda (sistemas antigos que completavam todo código com '0'
 * até 13 dígitos).
 */
class GtinValidatorTest {

    // =====================================================================
    //  normalizar — casos reais conferidos na etiqueta física
    // =====================================================================

    @Test
    void normalizar_upca_mantem_o_zero_real_e_tira_o_enchimento() {
        // SUCO TAMPICO 2LTS — etiqueta traz "0 95188 87857 2" (UPC-A de 12)
        assertEquals("095188878572", GtinValidator.normalizar("0095188878572"));
    }

    @Test
    void normalizar_ean8_tira_os_cinco_zeros() {
        // LM FIRST — etiqueta traz "78942653" (EAN-8)
        assertEquals("78942653", GtinValidator.normalizar("0000078942653"));
    }

    @Test
    void normalizar_arredonda_para_cima_no_comprimento_fisico_valido() {
        assertEquals("001000051436", GtinValidator.normalizar("0001000051436")); // n=10 -> 12
        assertEquals("000100006810", GtinValidator.normalizar("0000100006810")); // n=9  -> 12
        assertEquals("012345678905", GtinValidator.normalizar("0012345678905")); // n=11 -> 12
        assertEquals("105988800014", GtinValidator.normalizar("0105988800014")); // n=12 -> 12
    }

    @Test
    void normalizar_n_igual_8_vira_ean8() {
        assertEquals("15063397", GtinValidator.normalizar("0000015063397"));
    }

    @Test
    void normalizar_ean13_intacto_nao_muda() {
        assertEquals("7891234567895", GtinValidator.normalizar("7891234567895"));
    }

    @Test
    void normalizar_e_idempotente() {
        String uma = GtinValidator.normalizar("0095188878572");
        assertEquals(uma, GtinValidator.normalizar(uma));
        assertEquals("78942653", GtinValidator.normalizar("78942653"));
    }

    @Test
    void normalizar_tudo_zero_vira_vazio() {
        assertEquals("", GtinValidator.normalizar("0000000000000"));
    }

    @Test
    void normalizar_codigo_interno_curto_perde_o_enchimento_e_fica_invalido() {
        // Ids sequenciais que o sistema antigo gerou: não existe símbolo de
        // barras com menos de 8 dígitos, então sobra o número cru (inválido)
        // para o AjusteGeralStep realocar para codigo/referencia/observacoes.
        assertEquals("17", GtinValidator.normalizar("0000000000017"));
        assertEquals("1007", GtinValidator.normalizar("0000000001007"));
        assertFalse(GtinValidator.valido(GtinValidator.normalizar("0000000000017")));
    }

    @Test
    void normalizar_gtin14_com_zero_vira_gtin13() {
        assertEquals("7891234567895", GtinValidator.normalizar("07891234567895"));
        assertEquals("78942653", GtinValidator.normalizar("00000078942653"));
    }

    @Test
    void normalizar_ignora_comprimento_que_nao_e_de_enchimento() {
        // 11 dígitos não é comprimento de GTIN — não foi enchimento, não mexe
        assertEquals("00012345678", GtinValidator.normalizar("00012345678"));
    }

    @Test
    void normalizar_ignora_valor_nao_numerico() {
        assertEquals("00ABC8878572", GtinValidator.normalizar("00ABC8878572"));
    }

    @Test
    void normalizar_trata_nulo_e_vazio() {
        assertEquals("", GtinValidator.normalizar(null));
        assertEquals("", GtinValidator.normalizar(""));
        assertEquals("", GtinValidator.normalizar("   "));
    }

    // =====================================================================
    //  normalizar + valido: o resultado precisa passar na validação GS1
    // =====================================================================

    @Test
    void normalizado_continua_gtin_valido() {
        assertTrue(GtinValidator.valido(GtinValidator.normalizar("0095188878572")));
        assertTrue(GtinValidator.valido(GtinValidator.normalizar("0000078942653")));
    }

    // =====================================================================
    //  valido — regressão da porta do VALIDADOR_GTIN.jar
    // =====================================================================

    @Test
    void valido_aceita_ean13_e_ean8_corretos() {
        assertTrue(GtinValidator.valido("7891234567895"));
        assertTrue(GtinValidator.valido("78942653"));
        assertTrue(GtinValidator.valido("095188878572"));
    }

    @Test
    void valido_recusa_digito_verificador_errado() {
        assertFalse(GtinValidator.valido("7891234567894"));
    }

    // =====================================================================
    //  escaneavel — regras 1 a 3 (sem a lista de prefixos)
    // =====================================================================

    @Test
    void escaneavel_aceita_prefixo_fora_da_lista_gs1() {
        // Estes têm comprimento e DV corretos, mas prefixo ("150", "001") não
        // consta da lista do legado: escaneiam no PDV, então ficam no campo.
        assertTrue(GtinValidator.escaneavel("15063397"));
        assertTrue(GtinValidator.escaneavel("001000051436"));
        assertFalse(GtinValidator.valido("15063397"));
        assertFalse(GtinValidator.valido("001000051436"));
    }

    @Test
    void escaneavel_aceita_o_que_valido_aceita() {
        assertTrue(GtinValidator.escaneavel("7891234567895"));
        assertTrue(GtinValidator.escaneavel("78942653"));
        assertTrue(GtinValidator.escaneavel("095188878572"));
    }

    @Test
    void escaneavel_recusa_dv_comprimento_e_caractere_invalidos() {
        assertFalse(GtinValidator.escaneavel("7891234567894")); // DV errado
        assertFalse(GtinValidator.escaneavel("17"));            // comprimento
        assertFalse(GtinValidator.escaneavel("789123456789"));  // 12 com DV de 13
        assertFalse(GtinValidator.escaneavel("789A234567895")); // caractere
        assertFalse(GtinValidator.escaneavel(null));
        assertFalse(GtinValidator.escaneavel(""));
    }

    @Test
    void normalizado_continua_escaneavel() {
        assertTrue(GtinValidator.escaneavel(GtinValidator.normalizar("0095188878572")));
        assertTrue(GtinValidator.escaneavel(GtinValidator.normalizar("0000078942653")));
        assertTrue(GtinValidator.escaneavel(GtinValidator.normalizar("0000015063397")));
    }

    @Test
    void valido_recusa_comprimento_e_caractere_invalidos() {
        assertFalse(GtinValidator.valido("17"));
        assertFalse(GtinValidator.valido("789123456789"));   // 12 com DV de 13
        assertFalse(GtinValidator.valido("789A234567895"));
        assertFalse(GtinValidator.valido(null));
        assertFalse(GtinValidator.valido(""));
    }
}

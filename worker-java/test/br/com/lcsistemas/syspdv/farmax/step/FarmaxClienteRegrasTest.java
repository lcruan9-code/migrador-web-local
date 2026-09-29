package br.com.lcsistemas.syspdv.farmax.step;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Código do cadastro e telefone do FARMAX.
 *
 * <p>As chaves da origem são NUMERIC e chegam como {@code "1000007.0"}; o telefone chega quase
 * sempre sem DDD (11.562 dos 13.155 clientes têm 9 dígitos).
 */
class FarmaxClienteRegrasTest {

    private static final String DDD = "21";   // o deduzido da base de referência

    // ── código ───────────────────────────────────────────────────────────────

    @Test
    void codigo_numerico_perde_a_parte_decimal() {
        assertEquals("1000007", FarmaxUtil.codigo("1000007.0"));
        assertEquals("1", FarmaxUtil.codigo("1.0"));
        assertEquals(Integer.valueOf(1000007), FarmaxUtil.codigoInt("1000007.0"));
    }

    @Test
    void codigo_sem_decimal_continua_valendo() {
        assertEquals("999999", FarmaxUtil.codigo("999999"));
        assertEquals(Integer.valueOf(999999), FarmaxUtil.codigoInt("999999"));
        assertNull(FarmaxUtil.codigoInt(""));
        assertNull(FarmaxUtil.codigoInt(null));
    }

    // ── telefone ─────────────────────────────────────────────────────────────

    @Test
    void celular_sem_ddd_ganha_o_ddd_e_nada_mais() {
        // 9 dígitos + DDD = 11. Nenhum nono dígito é inventado.
        assertEquals("21971103611", FarmaxUtil.telefone("971103611", DDD));
        assertEquals(11, FarmaxUtil.telefone("971103611", DDD).length());
    }

    @Test
    void fixo_de_oito_digitos_ganha_ddd_e_continua_com_oito() {
        assertEquals("2127577076", FarmaxUtil.telefone("27577076", DDD));
        assertEquals(10, FarmaxUtil.telefone("27577076", DDD).length());
    }

    @Test
    void quem_ja_tem_ddd_nao_e_tocado() {
        assertEquals("21969774674", FarmaxUtil.telefone("21969774674", DDD));
        assertEquals("2127643475", FarmaxUtil.telefone("2127643475", DDD));
        // DDD estranho na origem (99, 96…) também fica como está: corrigir no chute estraga.
        assertEquals("9993671011", FarmaxUtil.telefone("9993671011", DDD));
    }

    @Test
    void o_resultado_cabe_na_coluna_de_14_sem_perder_digito() {
        // Formatado seria "(21) 96977-4674" = 15 caracteres, e a coluna tem 14: é aí que o
        // último dígito se perderia. Por isso a saída é só dígitos.
        assertEquals(11, FarmaxUtil.telefone("21969774674", DDD).length());
        assertEquals("21969774674", FarmaxUtil.telefone("(21) 96977-4674", DDD));
    }

    @Test
    void zero_de_interurbano_sai_antes_da_conta() {
        assertEquals("21969774674", FarmaxUtil.telefone("021969774674", DDD));
    }

    @Test
    void lixo_nao_vira_telefone() {
        assertEquals("", FarmaxUtil.telefone("00000000000", DDD));
        assertEquals("", FarmaxUtil.telefone("1234", DDD));
        assertEquals("", FarmaxUtil.telefone("", DDD));
        assertEquals("", FarmaxUtil.telefone(null, DDD));
    }

    @Test
    void sem_ddd_conhecido_o_numero_curto_entra_como_esta() {
        // descobrirDdd devolve null quando a base não tem amostra que domine.
        assertEquals("971103611", FarmaxUtil.telefone("971103611", null));
    }
}

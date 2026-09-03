package br.com.lcsistemas.syspdv.unificador;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DocumentosTest {

    @Test
    void normalizar_remove_pontuacao_do_cnpj() {
        assertEquals("16595887000148", Documentos.normalizar("16.595.887/0001-48"));
    }

    @Test
    void normalizar_trata_nulo_como_vazio() {
        assertEquals("", Documentos.normalizar(null));
    }

    @Test
    void normalizar_remove_espacos() {
        assertEquals("00051010267", Documentos.normalizar(" 000.510.102-67 "));
    }

    @Test
    void cpf_com_onze_digitos_e_chave_valida() {
        assertTrue(Documentos.ehChaveValida("00051010267"));
    }

    @Test
    void cnpj_formatado_e_chave_valida() {
        assertTrue(Documentos.ehChaveValida("16.595.887/0001-48"));
    }

    @Test
    void cpf_zerado_nao_e_chave() {
        assertFalse(Documentos.ehChaveValida("00000000000"));
    }

    @Test
    void cnpj_zerado_formatado_nao_e_chave() {
        assertFalse(Documentos.ehChaveValida("00.000.000/0000-00"));
    }

    @Test
    void documento_curto_nao_e_chave() {
        assertFalse(Documentos.ehChaveValida("123"));
    }

    @Test
    void documento_vazio_nao_e_chave() {
        assertFalse(Documentos.ehChaveValida(""));
    }

    @Test
    void documento_nulo_nao_e_chave() {
        assertFalse(Documentos.ehChaveValida(null));
    }

    @Test
    void documento_com_doze_digitos_nao_e_chave() {
        assertFalse(Documentos.ehChaveValida("123456789012"));
    }
}

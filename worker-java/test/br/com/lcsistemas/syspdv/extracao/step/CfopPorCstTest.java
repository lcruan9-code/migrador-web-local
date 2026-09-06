package br.com.lcsistemas.syspdv.extracao.step;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CfopPorCstTest {

    @Test
    void cst_de_substituicao_tributaria_usa_cfop_355() {
        assertEquals(355, TributacaoStep.cfopDe(10));
        assertEquals(355, TributacaoStep.cfopDe(21));
    }

    @Test
    void qualquer_outro_cst_cai_no_cfop_padrao_289() {
        assertEquals(289, TributacaoStep.cfopDe(0));
        assertEquals(289, TributacaoStep.cfopDe(14));
        assertEquals(289, TributacaoStep.cfopDe(999));
    }
}

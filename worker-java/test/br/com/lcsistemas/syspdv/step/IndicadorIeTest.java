package br.com.lcsistemas.syspdv.step;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * O indicador de inscrição estadual do cliente.
 *
 * <p>O caso que motivou: cliente migrado chegava ao LC Web com {@code ie_indicador} em branco e
 * a venda era recusada. O ajuste só tratava NULL, então o suporte rodava
 * {@code update cliente set ie_indicador = 9 where ie_indicador = ''} à mão em cada base.
 */
class IndicadorIeTest {

    @Test
    void vazio_vira_nao_contribuinte() {
        // É o caso do ACMIL, que copia o IND_IE da origem como vem.
        assertEquals("9", StepBase.indicadorIe("", "", "F"));
        assertEquals("9", StepBase.indicadorIe("   ", "", "F"));
    }

    @Test
    void nulo_vira_nao_contribuinte() {
        assertEquals("9", StepBase.indicadorIe(null, "", "F"));
        assertEquals("9", StepBase.indicadorIe(null, null, "J"));
    }

    @Test
    void juridica_com_inscricao_e_contribuinte() {
        assertEquals("1", StepBase.indicadorIe("", "123456", "J"));
        assertEquals("1", StepBase.indicadorIe(null, "123456", "J"));
        // Mesmo já tendo indicador, quem tem IE e é PJ é contribuinte.
        assertEquals("1", StepBase.indicadorIe("9", "123456", "J"));
    }

    @Test
    void fisica_com_inscricao_nao_vira_contribuinte() {
        // A regra do LC olha o tipo: IE em pessoa física é dado solto, não habilita nada.
        assertEquals("9", StepBase.indicadorIe("", "123456", "F"));
    }

    @Test
    void indicador_que_a_origem_informou_e_respeitado() {
        // 2 = isento de inscrição estadual. Sobrescrever isso apagaria informação fiscal.
        assertEquals("2", StepBase.indicadorIe("2", "", "F"));
        assertEquals("1", StepBase.indicadorIe("1", "", "J"));
    }
}

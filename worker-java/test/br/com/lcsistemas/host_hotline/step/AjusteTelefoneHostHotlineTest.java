package br.com.lcsistemas.host_hotline.step;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * PARIDADE: a copia da regra no pacote isolado host_hotline tem de se comportar igual a'
 * do syspdv (ver AjusteTelefoneTest). O pacote e' isolado por decisao de projeto, entao a
 * regra e' duplicada — este teste e' o que impede as duas versoes de divergirem.
 */
class AjusteTelefoneHostHotlineTest {

    @Test
    @DisplayName("mesma extracao do syspdv: rotulo, celular, nome e CNPJ")
    void mesmaRegra() {
        assertEquals("7536112233", StepBase.telefonesDaObs("TELEFONE: 7536112233")[0]);
        assertEquals("7536114455", StepBase.telefonesDaObs("FONE: 7536112233\nFAX: 7536114455")[2]);
        assertEquals("51999887766", StepBase.telefonesDaObs("CELULAR: 51999887766")[0], "celular sobe");
        assertEquals("", StepBase.telefonesDaObs("CONTATO: Joao da Silva")[0], "nome nao e telefone");
        assertEquals("", StepBase.telefonesDaObs("FONE: 12345678000199")[0], "CNPJ nao e telefone");
    }
}

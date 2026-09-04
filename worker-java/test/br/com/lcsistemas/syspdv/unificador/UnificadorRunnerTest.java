package br.com.lcsistemas.syspdv.unificador;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class UnificadorRunnerTest {

    @Test
    void o_primeiro_arquivo_e_sempre_a_matriz() {
        assertEquals("matriz", UnificadorRunner.nomeSchema(0));
    }

    @Test
    void as_filiais_sao_numeradas_a_partir_de_um() {
        assertEquals("f1", UnificadorRunner.nomeSchema(1));
        assertEquals("f2", UnificadorRunner.nomeSchema(2));
        assertEquals("f5", UnificadorRunner.nomeSchema(5));
    }
}

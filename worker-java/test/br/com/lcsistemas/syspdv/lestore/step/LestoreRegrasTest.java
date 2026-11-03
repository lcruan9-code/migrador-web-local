package br.com.lcsistemas.syspdv.lestore.step;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * As regras de leitura do LE STORE que não se adivinham pelo nome da coluna.
 */
class LestoreRegrasTest {

    /**
     * {@code pis_codigo_saida} e {@code cof_codigo_saida} são inteiros na origem, então o CST 01
     * chega como 1. O destino é varchar(2) e o LC compara a string: sem o zero à esquerda o PDV
     * não reconhece o CST de PIS/COFINS.
     */
    @Test
    void o_cst_de_pis_e_cofins_leva_zero_a_esquerda() {
        assertEquals("01", LeUtil.cstDoisDigitos("1"));
        assertEquals("07", LeUtil.cstDoisDigitos("7"));
        assertEquals("49", LeUtil.cstDoisDigitos("49"));
        assertEquals("",   LeUtil.cstDoisDigitos(null), "sem codigo, campo vazio — nao '00'");
        assertEquals("",   LeUtil.cstDoisDigitos("   "));
    }

    /**
     * O driver do Postgres entrega booleano como {@code t}/{@code f}. O script do setor comparava
     * com {@code '0'} porque rodava sobre a cópia em MySQL, onde a coluna virava tinyint — ler
     * {@code "f"} com aquela regra marcaria TODO produto como balança.
     */
    @Test
    void booleano_do_postgres_chega_como_t_ou_f() {
        assertTrue(LeUtil.isTrue("t"));
        assertTrue(LeUtil.isTrue("true"));
        assertTrue(LeUtil.isTrue("1"));
        assertFalse(LeUtil.isTrue("f"));
        assertFalse(LeUtil.isTrue("false"));
        assertFalse(LeUtil.isTrue("0"));
        assertFalse(LeUtil.isTrue(null));
    }

    /**
     * O telefone do fornecedor vai por prioridade, não por posição: o único fornecedor da base de
     * referência tem telefone1 e telefone2 vazios e só celular1 preenchido. Mandando telefone1
     * direto para o campo {@code fone}, como o script do setor faz, ele chegaria sem telefone
     * nenhum ao LC.
     */
    @Test
    void o_telefone_vai_pelo_primeiro_preenchido() {
        assertEquals("91999990000", LeUtil.primeiroPreenchido("", "91999990000"),
                     "sem fixo, vale o celular");
        assertEquals("9132220000",  LeUtil.primeiroPreenchido("9132220000", "91999990000"),
                     "com fixo, o fixo manda");
        assertEquals("",            LeUtil.primeiroPreenchido(null, "", "   "));
    }

    /**
     * O NCM da origem é varchar(10) e aceita o que o lojista digitar. Só o de 8 dígitos é NCM
     * completo: na base de referência 162 produtos têm 8 e <b>6</b> têm 4 ({@code 0104},
     * {@code 0101}), que é capítulo da NCM, não NCM. Esses ficam sem o vínculo, em vez de criarem
     * um código inválido no cadastro fiscal do cliente.
     */
    @Test
    void so_o_ncm_de_oito_digitos_vale() {
        assertEquals("85044021", LeUtil.digitos("8504.40.21"), "a pontuacao sai");
        assertEquals(8, LeUtil.digitos("85044021").length());
        assertEquals(4, LeUtil.digitos("0104").length(), "capitulo de 4 digitos nao e' NCM");
        assertEquals("", LeUtil.digitos(null));
    }

    /**
     * Valor que estoura o {@code double(12,4)} do destino é cortado, não deixa o INSERT falhar —
     * o contrato manda ajustar o campo e manter o registro.
     */
    @Test
    void valor_absurdo_nao_derruba_a_linha() {
        assertEquals(0.0, LeUtil.clamp(Double.NaN), 0.0001);
        assertEquals(0.0, LeUtil.clamp(1e15), 0.0001);
        assertEquals(1234.5678, LeUtil.clamp(1234.5678), 0.0001);
        assertEquals(-50.0, LeUtil.clamp(-50.0), 0.0001, "negativo passa; quem zera estoque e' o AjusteGeral");
    }

    /** A data do título chega como timestamp; o {@code lancamento} do LC é DATE. */
    @Test
    void a_data_do_titulo_perde_a_hora() {
        assertEquals("2026-01-27", LestoreReceberStep.soData("2026-01-27 14:33:02.125"));
        assertEquals("2026-01-27", LestoreReceberStep.soData("2026-01-27"));
        assertEquals(null, LestoreReceberStep.soData("27/01"), "texto curto demais nao vira data");
        assertEquals(null, LestoreReceberStep.soData(null));
    }
}

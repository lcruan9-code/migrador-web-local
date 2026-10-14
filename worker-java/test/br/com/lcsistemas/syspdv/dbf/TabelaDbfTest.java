package br.com.lcsistemas.syspdv.dbf;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * As duas conversões do leitor de DBF que mais dão errado: número e data.
 *
 * <p>O resto do leitor (cabeçalho, registros apagados, memo) foi conferido contra a pasta do
 * SIAC: 164 tabelas, 1.532 produtos vivos de 1.554 no cabeçalho, acento batendo e o memo do
 * {@code SACCLI} (Visual FoxPro, {@code .FPT}) abrindo.
 */
class TabelaDbfTest {

    @Test
    void numero_do_dbf_usa_ponto_decimal_sempre() {
        // O DBF grava numero como texto ASCII, alinhado a direita e SEMPRE com ponto decimal.
        // Ler isso com conversor de pt-BR entende o ponto como separador de milhar e vira
        // 600000 — por isso a conversao fica dentro do leitor.
        assertEquals(60.0, TabelaDbf.numero("   60.0000").doubleValue(), 0.0001);
        assertEquals(-504.0, TabelaDbf.numero("    -504.000").doubleValue(), 0.0001);
        assertEquals(130.19, TabelaDbf.numero("130.19").doubleValue(), 0.0001);
    }

    @Test
    void campo_numerico_vazio_vira_zero() {
        assertEquals(0.0, TabelaDbf.numero("").doubleValue(), 0.0001);
        assertEquals(0.0, TabelaDbf.numero("        ").doubleValue(), 0.0001);
        assertEquals(0.0, TabelaDbf.numero(null).doubleValue(), 0.0001);
        // Campo corrompido nao pode derrubar a leitura da tabela inteira.
        assertEquals(0.0, TabelaDbf.numero("****").doubleValue(), 0.0001);
        assertEquals(0.0, TabelaDbf.numero(".").doubleValue(), 0.0001);
    }

    @Test
    void data_do_dbf_e_aaaammdd() {
        assertEquals("2020-11-23", TabelaDbf.data("20201123"));
        assertEquals("2026-10-13", TabelaDbf.data("20261013"));
    }

    @Test
    void data_vazia_ou_zerada_nao_vira_data() {
        // A maior parte das colunas de data do SIAC vem em branco ou zerada; virar
        // "0000-00-00" quebraria o INSERT no destino.
        assertEquals("", TabelaDbf.data("        "));
        assertEquals("", TabelaDbf.data("00000000"));
        assertEquals("", TabelaDbf.data(""));
        assertEquals("", TabelaDbf.data(null));
        assertEquals("", TabelaDbf.data("2020"));
        assertEquals("", TabelaDbf.data("2020AB23"));
    }
}

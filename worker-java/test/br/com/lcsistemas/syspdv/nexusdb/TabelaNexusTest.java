package br.com.lcsistemas.syspdv.nexusdb;

import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.Charset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Conversão de valores do NexusDB — a parte do leitor que não depende de arquivo.
 *
 * <p>Os casos saem dos arquivos do cliente (DadosNEX, out/2026): texto em UTF-16 terminado em
 * zero com lixo depois, moeda em inteiro de 4 casas e o teste de "isto é registro vivo?", que é
 * o que separa dado de sobra de bloco.
 */
class TabelaNexusTest {

    private static byte[] wide(String s, int bytes) {
        byte[] b = new byte[bytes];
        byte[] t = s.getBytes(Charset.forName("UTF-16LE"));
        System.arraycopy(t, 0, b, 0, Math.min(t.length, bytes));
        return b;
    }

    @Test
    void texto_utf16_para_no_terminador() {
        byte[] b = wide("ABCALCIUM B12\u0000LIXO DEPOIS", 60);
        assertEquals("ABCALCIUM B12", TabelaNexus.wide(b, 0, 60));
    }

    @Test
    void texto_utf16_que_ocupa_o_campo_inteiro_nao_perde_letra() {
        byte[] b = wide("MERCADO", 14);                 // 7 letras = 14 bytes, sem sobra
        assertEquals("MERCADO", TabelaNexus.wide(b, 0, 14));
    }

    @Test
    void texto_de_um_byte_para_no_zero() {
        byte[] b = new byte[16];
        byte[] t = "000000000000001".getBytes(Charset.forName("ISO-8859-1"));
        System.arraycopy(t, 0, b, 0, t.length);
        assertEquals("000000000000001", TabelaNexus.curto(b, 0, 16));
    }

    @Test
    void moeda_tem_quatro_casas_implicitas() {
        byte[] b = new byte[8];
        ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN).putLong(250000L);   // R$ 25,00
        TabelaNexus.Campo c = campo("Preco", "nxtCurrency", 0, 8);
        assertEquals(Double.valueOf(25.0), TabelaNexus.valor(b, 0, c));
    }

    @Test
    void inteiro_e_little_endian() {
        byte[] b = { 0x39, 0x05, 0x00, 0x00 };
        assertEquals(1337, TabelaNexus.lerInt(b, 0));
    }

    @Test
    void booleano_do_nexus_e_zero_ou_nao() {
        byte[] b = { 0, 1 };
        assertEquals(Boolean.FALSE, TabelaNexus.valor(b, 0, campo("Fornecedor", "nxtBoolean", 0, 1)));
        assertEquals(Boolean.TRUE, TabelaNexus.valor(b, 1, campo("Fornecedor", "nxtBoolean", 1, 1)));
    }

    @Test
    void tipo_que_o_leitor_ainda_nao_converte_fica_de_fora() {
        // GUID e blob não entram no mapa — o que a migração usa está coberto pelos outros tipos.
        byte[] b = new byte[16];
        assertEquals(null, TabelaNexus.valor(b, 0, campo("UID", "nxtGuid", 0, 16)));
    }

    // ── o que conta como registro vivo ───────────────────────────────────────

    @Test
    void texto_de_cadastro_e_legivel() {
        assertTrue(TabelaNexus.legivel("ABCALCIUM B12 240 ML MORANGO"));
        assertTrue(TabelaNexus.legivel("CELERE DISTRIBUIDORA"));
        assertTrue(TabelaNexus.legivel("7894164005901"));
    }

    @Test
    void lixo_de_bloco_nao_passa_por_texto() {
        // É isto que aparece quando o leitor cai numa área de índice e lê bytes como se fossem
        // registro: ideograma solto, vindo de dois bytes quaisquer interpretados como UTF-16.
        assertFalse(TabelaNexus.legivel("數捳物瑰"));
        assertFalse(TabelaNexus.legivel(""));
        assertFalse(TabelaNexus.legivel("A"));
        assertFalse(TabelaNexus.legivel(null));
    }

    private static TabelaNexus.Campo campo(String nome, String tipo, int off, int bytes) {
        return new TabelaNexus.Campo(nome, tipo, off, bytes);
    }
}

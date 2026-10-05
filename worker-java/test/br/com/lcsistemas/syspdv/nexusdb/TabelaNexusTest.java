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
        // Blob (foto do produto, memo de observação) não entra no mapa: o ponteiro do heap
        // sozinho não é dado, e a migração não leva imagem.
        byte[] b = new byte[16];
        assertEquals(null, TabelaNexus.valor(b, 0, campo("Obs", "nxtBlobWideMemo", 0, 8)));
        assertEquals(null, TabelaNexus.valor(b, 0, campo("Foto", "nxtBlobGraphic", 0, 8)));
    }

    // ── datas ────────────────────────────────────────────────────────────────

    @Test
    void data_conta_os_dias_desde_o_ano_1_nao_desde_1899() {
        // 738.626 é o vencimento de um título do contas a pagar do cliente: 16/04/2023.
        // Pela conta do Delphi (base 30/12/1899), que seria o palpite num banco feito em
        // Delphi, daria o ano 3921 — e o LC receberia um vencimento absurdo.
        assertEquals("2023-04-16", TabelaNexus.data(738626));
    }

    @Test
    void data_zerada_ou_fora_de_faixa_nao_vira_data() {
        assertEquals(null, TabelaNexus.data(0));
        assertEquals(null, TabelaNexus.data(-5));
        assertEquals(null, TabelaNexus.data(100));          // ano 1
        assertEquals(null, TabelaNexus.data(900000));       // ano 2465
    }

    @Test
    void datahora_e_em_milissegundos_da_mesma_origem() {
        byte[] b = new byte[8];
        ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN).putDouble(63817431845341.0);
        assertEquals("2023-04-17", TabelaNexus.valor(b, 0, campo("Scan", "nxtDateTime", 0, 8)));
    }

    // ── GUID ─────────────────────────────────────────────────────────────────

    @Test
    void guid_sai_no_formato_canonico() {
        byte[] b = { (byte) 0x93, (byte) 0xaf, (byte) 0x9a, 0x68, 0x75, (byte) 0x8b,
                     (byte) 0x94, 0x40, (byte) 0xbc, (byte) 0xe7, 1, 2, 3, 4, 5, 6 };
        assertEquals("689aaf93-8b75-4094-bce7-010203040506", TabelaNexus.guid(b, 0));
    }

    @Test
    void guid_zerado_e_ausencia_de_ligacao() {
        assertEquals(null, TabelaNexus.guid(new byte[16], 0));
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

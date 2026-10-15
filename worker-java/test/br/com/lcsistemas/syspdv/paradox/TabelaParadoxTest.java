package br.com.lcsistemas.syspdv.paradox;

import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * A decodificação numérica do Paradox, que é onde um erro passa calado.
 *
 * <p>O Paradox grava número de um jeito que permite ordenar o índice comparando byte a byte:
 * tudo big-endian, com o <b>bit de sinal invertido</b> nos inteiros e, nos reais, o bit alto
 * ligado quando é positivo e <b>todos</b> os bits invertidos quando é negativo. Ler isso como
 * um {@code double} comum devolve um número qualquer — sem exceção, sem aviso, e o preço do
 * produto ou o saldo do título chega errado no LC.
 *
 * <p>Os valores conferidos aqui vieram da base real do SIC (out/2026): preço 18,00 e 279,00 no
 * contas a receber, data 02/06/2010 na emissão.
 */
class TabelaParadoxTest {

    /** Grava um inteiro como o Paradox grava: big-endian com o bit de sinal invertido. */
    private static byte[] gravarInteiro(long valor, int tam) {
        long topo = 1L << (tam * 8 - 1);
        long v = valor + topo;
        byte[] b = new byte[tam];
        for (int i = tam - 1; i >= 0; i--) { b[i] = (byte) (v & 0xFF); v >>= 8; }
        return b;
    }

    /** Grava um double como o Paradox grava. */
    private static byte[] gravarReal(double valor) {
        byte[] b = ByteBuffer.allocate(8).putDouble(valor).array();
        if (valor >= 0) {
            b[0] = (byte) (b[0] | 0x80);
        } else {
            for (int i = 0; i < 8; i++) b[i] = (byte) (~b[i] & 0xFF);
        }
        return b;
    }

    @Test
    void inteiro_positivo_e_negativo_voltam_pelo_bit_de_sinal_invertido() {
        assertEquals(Long.valueOf(527), TabelaParadox.inteiro(gravarInteiro(527, 4), 0, 4));
        assertEquals(Long.valueOf(5649), TabelaParadox.inteiro(gravarInteiro(5649, 4), 0, 4));
        assertEquals(Long.valueOf(-3), TabelaParadox.inteiro(gravarInteiro(-3, 4), 0, 4));
        // Short de 2 bytes usa o mesmo truque, com o topo em outro lugar.
        assertEquals(Long.valueOf(16), TabelaParadox.inteiro(gravarInteiro(16, 2), 0, 2));
    }

    @Test
    void campo_inteiro_todo_zerado_e_nulo_e_nao_zero() {
        // No Paradox o vazio e' a ausencia de bytes, nao o valor 0 — confundir os dois faria
        // "sem fornecedor" virar "fornecedor numero 0".
        assertNull(TabelaParadox.inteiro(new byte[4], 0, 4));
        assertNull(TabelaParadox.real(new byte[8], 0));
    }

    @Test
    void dinheiro_positivo_volta_com_o_centavo_certo() {
        assertEquals(18.00, TabelaParadox.real(gravarReal(18.00), 0).doubleValue(), 0.0001);
        assertEquals(279.00, TabelaParadox.real(gravarReal(279.00), 0).doubleValue(), 0.0001);
        assertEquals(1234.56, TabelaParadox.real(gravarReal(1234.56), 0).doubleValue(), 0.0001);
    }

    @Test
    void dinheiro_negativo_vem_com_todos_os_bits_invertidos() {
        // Saldo negativo existe no legado; lido pela regra do positivo daria um numero enorme.
        assertEquals(-50.25, TabelaParadox.real(gravarReal(-50.25), 0).doubleValue(), 0.0001);
        assertEquals(-1.0, TabelaParadox.real(gravarReal(-1.0), 0).doubleValue(), 0.0001);
    }

    @Test
    void data_conta_os_dias_com_o_ano_1_valendo_1() {
        // 733925 e' 02/06/2010, a emissao do primeiro titulo da base do SIC.
        assertEquals("2010-06-02", TabelaParadox.data(733925L));
        // Lixo no campo vira vazio, nao uma data impossivel: o plusDays nao estoura com
        // numero absurdo, so' devolve um ano como -273790, que seguiria adiante calado.
        assertEquals("", TabelaParadox.data(-99999999L));
        assertEquals("", TabelaParadox.data(99999999L));
        assertEquals("", TabelaParadox.data(0L));
        // As pontas do intervalo plausivel continuam valendo.
        assertEquals("1900-01-01", TabelaParadox.data(693596L));
        assertEquals("2199-12-31", TabelaParadox.data(803168L));
    }
}

package br.com.lcsistemas.syspdv.mdf2000;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Calendar;
import java.util.GregorianCalendar;

/**
 * Converte os bytes de uma coluna do SQL Server 2000 no valor Java correspondente.
 *
 * <p>Os códigos de tipo são os do próprio {@code syscolumns}. A conferência foi feita contra a
 * base real: {@code ESTO01} só usa {@code varchar}, {@code decimal} e {@code datetime}, e os
 * valores decodificados batem com a aritmética do sistema — o preço de uma faixa é o custo
 * final vezes a margem daquela faixa (17,55 × 3,50 = 61,42).
 */
final class ValorMdf {

    static final int TINYINT = 48, SMALLINT = 52, INT = 56, SMALLDATETIME = 58, REAL = 59;
    static final int MONEY = 60, DATETIME = 61, FLOAT = 62, BIT = 104, DECIMAL = 106;
    static final int NUMERIC = 108, SMALLMONEY = 122, BIGINT = 127;
    static final int VARCHAR = 167, CHAR = 175, NVARCHAR = 231, NCHAR = 239;

    /** O SQL Server conta data a partir de 01/01/1900. */
    private static final int ANO_BASE = 1900;
    /** {@code datetime} guarda o relógio em trezentos avos de segundo. */
    private static final double TIQUES_POR_SEGUNDO = 300.0;

    private ValorMdf() { }

    static Object ler(BancoMdf.Coluna c, byte[] b) {
        if (b == null || b.length == 0) return null;
        try {
            switch (c.tipo) {
                case CHAR: case VARCHAR:
                    return semEspacoNoFim(new String(b, "Cp1252"));
                case NCHAR: case NVARCHAR:
                    return semEspacoNoFim(new String(b, "UTF-16LE"));
                case TINYINT:  return Integer.valueOf(b[0] & 0xFF);
                case SMALLINT: return Integer.valueOf(BancoMdf.s16(b, 0));
                case INT:      return Integer.valueOf(BancoMdf.u32(b, 0));
                case BIGINT:   return Long.valueOf(i64(b, 0));
                case BIT:      return Boolean.valueOf((b[0] & 1) != 0);
                case REAL:     return Double.valueOf(Float.intBitsToFloat(BancoMdf.u32(b, 0)));
                case FLOAT:    return Double.valueOf(Double.longBitsToDouble(i64(b, 0)));
                case MONEY: {
                    // money: 8 bytes com a METADE ALTA na frente, e quatro casas implícitas.
                    long alta = BancoMdf.u32(b, 0);
                    long baixa = BancoMdf.u32(b, 4) & 0xFFFFFFFFL;
                    return Double.valueOf(((alta << 32) | baixa) / 10000.0);
                }
                case SMALLMONEY:
                    return Double.valueOf(BancoMdf.u32(b, 0) / 10000.0);
                case DECIMAL: case NUMERIC:
                    return decimal(b, c.escala);
                case DATETIME: {
                    if (b.length < 8) return null;
                    int dias = BancoMdf.u32(b, 0);
                    long tiques = BancoMdf.u32(b, 4) & 0xFFFFFFFFL;
                    return data(dias, (long) (tiques / TIQUES_POR_SEGUNDO));
                }
                case SMALLDATETIME: {
                    if (b.length < 4) return null;
                    return data(BancoMdf.u16(b, 0), BancoMdf.u16(b, 2) * 60L);
                }
                default:
                    return null;
            }
        } catch (Exception e) {
            return null;        // coluna torta não derruba a linha inteira
        }
    }

    /**
     * {@code decimal}/{@code numeric}: 1 byte de sinal (0 = negativo) e o resto é a mantissa
     * em little-endian, com {@code escala} casas decimais.
     */
    private static Double decimal(byte[] b, int escala) {
        if (b.length < 2) return null;
        byte[] mantissa = new byte[b.length - 1];
        for (int i = 0; i < mantissa.length; i++) mantissa[i] = b[b.length - 1 - i];  // vira big-endian
        BigInteger n = new BigInteger(1, mantissa);
        BigDecimal v = new BigDecimal(n, escala);
        if (b[0] == 0) v = v.negate();
        return Double.valueOf(v.doubleValue());
    }

    private static java.sql.Date data(long dias, long segundos) {
        Calendar c = new GregorianCalendar(ANO_BASE, Calendar.JANUARY, 1, 0, 0, 0);
        c.set(Calendar.MILLISECOND, 0);
        c.add(Calendar.DATE, (int) dias);
        c.add(Calendar.SECOND, (int) segundos);
        return new java.sql.Date(c.getTimeInMillis());
    }

    private static long i64(byte[] b, int i) {
        long v = 0;
        for (int k = 7; k >= 0; k--) v = (v << 8) | (b[i + k] & 0xFFL);
        return v;
    }

    /** {@code char} vem preenchido com espaço até o tamanho; o do fim não é dado. */
    private static String semEspacoNoFim(String s) {
        int fim = s.length();
        while (fim > 0 && (s.charAt(fim - 1) == ' ' || s.charAt(fim - 1) == '\0')) fim--;
        return s.substring(0, fim);
    }
}

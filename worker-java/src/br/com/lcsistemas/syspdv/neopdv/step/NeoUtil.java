package br.com.lcsistemas.syspdv.neopdv.step;

import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Helpers do pacote NEOPDV.
 *
 * <p>Isolado: nada aqui é compartilhado com outro sistema. O NEOPDV é Firebird 2.5 (ODS 11.2)
 * e o texto legado pode trazer byte fora do WIN-1252, por isso as colunas de texto são lidas
 * em {@code CHARACTER SET OCTETS} e passam pelo {@code octets()} do StepBase.
 */
final class NeoUtil {

    private NeoUtil() { }

    /** Texto aparado; nunca nulo. */
    static String txt(String v) { return v == null ? "" : v.trim(); }

    /** Data da origem como {@code yyyy-MM-dd}; {@code padrao} quando vier nula. */
    static String data(ResultSet rs, String col, String padrao) {
        try {
            Date d = rs.getDate(col);
            return d != null ? d.toString() : padrao;
        } catch (SQLException e) {
            return padrao;
        }
    }

    /** Inteiro da origem; 0 quando nulo ou não numérico. */
    static int inteiro(ResultSet rs, String col) {
        try { int v = rs.getInt(col); return rs.wasNull() ? 0 : v; }
        catch (SQLException e) { return 0; }
    }

    /**
     * NCM só vale com 8 dígitos; o NEOPDV guarda com ou sem pontuação e usa '0' para "sem NCM".
     */
    static String normNcm(String bruto) {
        String s = txt(bruto).replaceAll("[^0-9]", "");
        if (s.length() != 8) return "";
        return "00000000".equals(s) ? "" : s;
    }

    /** O código de barras do NEOPDV é o {@code PRODUTO_CODOPCIONAL.OPCIONAL}. */
    static String barras(String bruto, int maxLen) {
        String s = txt(bruto);
        return s.length() > maxLen ? "" : s;
    }
}

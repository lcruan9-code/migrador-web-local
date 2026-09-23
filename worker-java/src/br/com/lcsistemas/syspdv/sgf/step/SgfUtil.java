package br.com.lcsistemas.syspdv.sgf.step;

import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.SimpleDateFormat;

/**
 * Pedaços comuns dos steps do SGF: texto, datas e as chaves de ligação.
 *
 * <p>As chaves do SGF são <b>texto com zeros à esquerda</b> ({@code '0001'}, {@code '00327'}) e
 * o produto guarda {@code '0'} quando não tem ligação nenhuma. Por isso o de-para é feito por
 * uma chave normalizada (sem zeros à esquerda), e não pelo texto cru.
 */
final class SgfUtil {

    private SgfUtil() { }

    static String txt(String v) { return v == null ? "" : v.trim(); }

    /** Chave de ligação: sem espaços e sem zeros à esquerda; "0" e "" viram vazio (sem ligação). */
    static String chave(String v) {
        String s = txt(v);
        int i = 0;
        while (i < s.length() && s.charAt(i) == '0') i++;
        s = s.substring(i);
        return s;
    }

    static String hoje() {
        return new SimpleDateFormat("yyyy-MM-dd").format(new java.util.Date());
    }

    static String agora() {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new java.util.Date());
    }

    static String horaAgora() {
        return new SimpleDateFormat("HH:mm:ss").format(new java.util.Date());
    }

    static String data(ResultSet rs, String coluna) {
        try {
            Date d = rs.getDate(coluna);
            return d == null ? null : d.toString();
        } catch (SQLException e) {
            return null;
        }
    }

    /** A data da origem com a hora de agora; sem data na origem, agora inteiro. */
    static String dataHora(ResultSet rs, String coluna) {
        String d = data(rs, coluna);
        return d == null ? agora() : d + " " + horaAgora();
    }

    /** true quando o texto é um GTIN plausível (8, 12, 13 ou 14 dígitos). */
    static boolean pareceGtin(String v) {
        String s = txt(v);
        if (!s.matches("[0-9]+")) return false;
        int n = s.length();
        return n == 8 || n == 12 || n == 13 || n == 14;
    }
}

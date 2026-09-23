package br.com.lcsistemas.syspdv.farmax.step;

import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.SimpleDateFormat;

/**
 * Pedaços comuns dos steps do FARMAX: texto sem espaço nas pontas e datas no formato que o
 * MySQL de destino aceita como texto.
 *
 * <p>O script monta {@code concat(dt_cadastro,' ',time(now()))} e {@code date(now())} dentro do
 * SQL; aqui os dois saem prontos do Java, porque origem (Firebird) e destino (MySQL) são
 * conexões separadas.
 */
final class FarmaxUtil {

    private FarmaxUtil() { }

    static String txt(String v) { return v == null ? "" : v.trim(); }

    static String hoje() {
        return new SimpleDateFormat("yyyy-MM-dd").format(new java.util.Date());
    }

    static String agora() {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new java.util.Date());
    }

    static String horaAgora() {
        return new SimpleDateFormat("HH:mm:ss").format(new java.util.Date());
    }

    /** {@code yyyy-MM-dd} da coluna, ou null quando a origem não tem data. */
    static String data(ResultSet rs, String coluna) {
        try {
            Date d = rs.getDate(coluna);
            return d == null ? null : d.toString();
        } catch (SQLException e) {
            return null;
        }
    }

    /** SCRIPT: a data da origem com a hora de agora; sem data na origem, agora inteiro. */
    static String dataHora(ResultSet rs, String coluna) {
        String d = data(rs, coluna);
        return d == null ? agora() : d + " " + horaAgora();
    }

    /** Só dígitos, sem zeros à esquerda — para comparar código de barras com código interno. */
    static String semZerosAEsquerda(String v) {
        String s = txt(v);
        int i = 0;
        while (i < s.length() - 1 && s.charAt(i) == '0') i++;
        return s.substring(i);
    }
}

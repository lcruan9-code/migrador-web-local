package br.com.lcsistemas.syspdv.ecocentauro.step;

import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.SimpleDateFormat;

/** Texto e datas dos steps do ECO CENTAURO. */
final class EcoUtil {

    /** O script confere a empresa em todo bloco; a base de referência tem uma só. */
    static final int EMPRESA_ORIGEM = 1;

    private EcoUtil() { }

    static String txt(String v) { return v == null ? "" : v.trim(); }

    static String hoje()  { return new SimpleDateFormat("yyyy-MM-dd").format(new java.util.Date()); }
    static String agora() { return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new java.util.Date()); }
    static String horaAgora() { return new SimpleDateFormat("HH:mm:ss").format(new java.util.Date()); }

    static String data(ResultSet rs, String coluna) {
        try {
            Date d = rs.getDate(coluna);
            return d == null ? null : d.toString();
        } catch (SQLException e) {
            return null;
        }
    }

    /** SCRIPT: a data da origem com a hora de agora. */
    static String dataHora(ResultSet rs, String coluna) {
        String d = data(rs, coluna);
        return d == null ? agora() : d + " " + horaAgora();
    }

    /** SCRIPT: {@code trim(leading 0 from parcela)}. */
    static String semZeros(String v) {
        String s = txt(v);
        int i = 0;
        while (i < s.length() - 1 && s.charAt(i) == '0') i++;
        return s.substring(i);
    }
}

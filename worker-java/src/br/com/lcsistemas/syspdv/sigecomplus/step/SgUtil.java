package br.com.lcsistemas.syspdv.sigecomplus.step;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/** Texto, datas e as correções de cadastro do SIGECOM PLUS. */
final class SgUtil {

    private SgUtil() { }

    static String txt(String v) { return v == null ? "" : v.trim(); }

    static String hoje()      { return new SimpleDateFormat("yyyy-MM-dd").format(new java.util.Date()); }
    static String agora()     { return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new java.util.Date()); }
    static String horaAgora() { return new SimpleDateFormat("HH:mm:ss").format(new java.util.Date()); }

    static String data(ResultSet rs, String coluna) {
        try {
            String v = rs.getString(coluna);
            if (v == null || v.trim().length() < 10) return null;
            return v.trim().substring(0, 10);
        } catch (SQLException e) {
            return null;
        }
    }

    /** A data da origem com a hora de agora; sem data, agora. */
    static String dataHora(ResultSet rs, String coluna) {
        String d = data(rs, coluna);
        return d == null ? agora() : d + " " + horaAgora();
    }

    /**
     * SCRIPT: a unidade vem com lixo digitado — vírgula, hífen e número solto viram UN. O
     * {@code trim} não é detalhe: no banco de referência os valores são {@code "UN "} e
     * {@code "QG "}, com espaço no fim, e sem cortar isso a unidade entra duplicada.
     */
    private static final Set<String> VIRA_UN = new HashSet<String>(Arrays.asList(
        ",", "-", "12", "457", "7", "01", "02", "03", "04", "05", "06", "07", "08", "09",
        "1", "2", "3", "4", "5"));

    static String unidade(String raw) {
        String u = txt(raw).toUpperCase();
        if (u.isEmpty()) return "";
        return VIRA_UN.contains(u) ? "UN" : u;
    }

    /** SCRIPT: o NCM vem com ponto ({@code 1101.00.10}) e espaço. */
    static String ncm(String raw) {
        String so = txt(raw).replaceAll("[^0-9]", "");
        return (so.length() == 8 && !"00000000".equals(so)) ? so : "";
    }

    static String cest(String raw) {
        String so = txt(raw).replaceAll("[^0-9]", "");
        return (so.length() == 7 && !"0000000".equals(so)) ? so : "";
    }

    /** Só a parte inteira ({@code "102.000"} &rarr; {@code "102"}), sem zero à esquerda. */
    static String semDecimal(String raw) {
        String v = txt(raw);
        int ponto = v.indexOf('.');
        if (ponto >= 0) v = v.substring(0, ponto);
        v = v.replaceAll("[^0-9]", "");
        int i = 0;
        while (i < v.length() && v.charAt(i) == '0') i++;
        return v.substring(i);
    }

    /** O {@code ativo} do Sigecom é 'S'/'N'. */
    static boolean ativoSN(String raw) { return "S".equalsIgnoreCase(txt(raw)); }
}

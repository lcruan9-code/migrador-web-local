package br.com.lcsistemas.syspdv.jc.step;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/** Texto, datas e as correções de digitação do JC Sistemas. */
final class JcUtil {

    private JcUtil() { }

    static String txt(String v) { return v == null ? "" : v.trim(); }

    static String hoje()      { return new SimpleDateFormat("yyyy-MM-dd").format(new java.util.Date()); }
    static String agora()     { return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new java.util.Date()); }
    static String horaAgora() { return new SimpleDateFormat("HH:mm:ss").format(new java.util.Date()); }

    static String data(ResultSet rs, String coluna) {
        try {
            java.sql.Date d = rs.getDate(coluna);
            return d == null ? null : d.toString();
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
     * SCRIPT (bloco CORREÇÃO): a unidade do JC está cheia de digitação errada — número, letra
     * solta, espaço no meio. Tudo o que está nesta lista vira UN, e a segunda lista vira CX.
     * O que não está em nenhuma das duas entra como veio.
     */
    private static final Set<String> VIRA_UN = new HashSet<String>(Arrays.asList(
        ",UN", "0", "178", "1UN", "G", "UU", "UI", "M", "N", "U", "201", "U N", "36", "789",
        "02", "1", "10", "100", "10G", "12", "2", "20", "200", "28", "280", "3", "300", "360",
        "4", "5", "50", "6", "60", "8", "IN", "INI", "UNI", "UNID"));

    private static final Set<String> VIRA_CX = new HashSet<String>(Arrays.asList(
        "CX", "VX", "C", "CCX"));

    /** Unidade já corrigida e em maiúscula; vazio quando não dá para aproveitar. */
    static String unidade(String raw) {
        String u = txt(raw).toUpperCase();
        if (u.isEmpty()) return "";
        if (VIRA_UN.contains(u)) return "UN";
        if (VIRA_CX.contains(u)) return "CX";
        return u;
    }

    /** SCRIPT: NCM sem vírgula, completado com zero à esquerda até 8. */
    static String ncm(String raw) {
        String v = txt(raw).replaceAll("[^0-9]", "");
        if (v.length() == 6) v = "00" + v;
        else if (v.length() == 7) v = "0" + v;
        return (v.length() == 8 && !"00000000".equals(v)) ? v : "";
    }

    /** SCRIPT: CEST sem vírgula nem ponto, completado com zero à esquerda até 7. */
    static String cest(String raw) {
        String v = txt(raw).replaceAll("[^0-9]", "");
        if (v.length() == 5) v = "00" + v;
        else if (v.length() == 6) v = "0" + v;
        return (v.length() == 7 && !"0000000".equals(v)) ? v : "";
    }

    /**
     * O CST/CSOSN da origem ({@code PRODUTOS.DARF}) é um <b>float</b>: chega como "102.0".
     * Aqui vira só o dígito, sem a parte decimal e sem zero à esquerda.
     */
    static String darf(String raw) {
        String v = txt(raw);
        int ponto = v.indexOf('.');
        if (ponto >= 0) v = v.substring(0, ponto);
        int virgula = v.indexOf(',');
        if (virgula >= 0) v = v.substring(0, virgula);
        v = v.replaceAll("[^0-9]", "");
        int i = 0;
        while (i < v.length() && v.charAt(i) == '0') i++;
        return v.substring(i);
    }
}

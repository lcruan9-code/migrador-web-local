package br.com.lcsistemas.syspdv.smallsoft.step;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.SimpleDateFormat;

/** Texto, datas e limpezas do SMALLSOFT. */
final class SmUtil {

    private SmUtil() { }

    /**
     * SCRIPT: quem é cliente e quem é fornecedor sai do <b>tamanho do CGC formatado</b> —
     * CPF tem 14 (000.000.000-00) e CNPJ tem 18 (00.000.000/0000-00). A coluna {@code CLIFOR}
     * da origem existe mas vem <b>nula em todas as linhas</b> (conferido: 0 valores distintos);
     * é o próprio script que a preenche por esse critério antes de usar.
     */
    static final int TAM_CNPJ = 18;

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

    static boolean ehJuridica(String cgc) { return txt(cgc).length() >= TAM_CNPJ; }

    /** SCRIPT: o NCM (coluna {@code CF}) vem com ponto, espaço, hífen, vírgula, barra e asterisco. */
    static String ncm(String raw) {
        String so = txt(raw).replaceAll("[^0-9]", "");
        return (so.length() == 8 && !"00000000".equals(so)) ? so : "";
    }

    static String cest(String raw) {
        String so = txt(raw).replaceAll("[^0-9]", "");
        return (so.length() == 7 && !"0000000".equals(so)) ? so : "";
    }

    /** Dois dígitos, para o CST: a origem grava {@code "0 "} e o LC espera {@code "00"}. */
    static String cst2(String raw) {
        String v = txt(raw).replaceAll("[^0-9]", "");
        int i = 0;
        while (i < v.length() - 1 && v.charAt(i) == '0') i++;
        v = v.substring(i);
        if (v.isEmpty()) return "00";
        return v.length() == 1 ? "0" + v : v;
    }

    /**
     * O SMALLSOFT grava {@code -922337203685477.5808} (o mínimo do Currency do Delphi) quando o
     * custo nunca foi informado — é lixo, não valor negativo.
     */
    static double custo(double v) { return (v < -900000000000.0 || Double.isNaN(v)) ? 0.0 : v; }
}

package br.com.lcsistemas.syspdv.gestorpdv.step;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Calendar;
import java.util.HashSet;
import java.util.Set;

/**
 * Texto e datas do Gestor PDV.
 *
 * <p><b>Datas.</b> O sistema é um app que grava tudo em SQLite, e data ali é
 * {@code epoch em milissegundos} ({@code 1784294312598} = 17/07/2026). Nada de
 * {@code rs.getDate}: o número vira data aqui.
 */
final class GpUtil {

    private GpUtil() { }

    /** Nome genérico que não vira cadastro (a base de referência só tem "Geral"). */
    static final Set<String> GENERICOS = new HashSet<String>(
        Arrays.asList("GERAL", "PADRAO", "PADRÃO", "DIVERSOS", "SEM CATEGORIA"));

    static String txt(String v) { return v == null ? "" : v.trim(); }

    static String hoje()      { return new SimpleDateFormat("yyyy-MM-dd").format(new java.util.Date()); }
    static String agora()     { return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new java.util.Date()); }
    static String horaAgora() { return new SimpleDateFormat("HH:mm:ss").format(new java.util.Date()); }

    /** Menor epoch aceito (01/01/2001): abaixo disso é lixo, não data. */
    private static final long EPOCH_MINIMO_MS = 978307200000L;

    /** {@code epoch ms} &rarr; {@code yyyy-MM-dd}; null quando não há data utilizável. */
    static String data(ResultSet rs, String coluna) {
        try {
            return data(rs.getString(coluna));
        } catch (SQLException e) {
            return null;
        }
    }

    /** Mesma conversão, para o valor já em memória. */
    static String data(String epochMs) {
        String v = txt(epochMs);
        if (v.isEmpty()) return null;
        int ponto = v.indexOf('.');
        if (ponto >= 0) v = v.substring(0, ponto);
        try {
            long ms = Long.parseLong(v);
            if (ms < EPOCH_MINIMO_MS) return null;
            Calendar c = Calendar.getInstance();
            c.setTimeInMillis(ms);
            return new SimpleDateFormat("yyyy-MM-dd").format(c.getTime());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** A data da origem com a hora de agora; sem data, agora. */
    static String dataHora(ResultSet rs, String coluna) {
        String d = data(rs, coluna);
        return d == null ? agora() : d + " " + horaAgora();
    }
}

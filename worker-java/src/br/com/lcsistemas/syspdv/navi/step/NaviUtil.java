package br.com.lcsistemas.syspdv.navi.step;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.SimpleDateFormat;

/**
 * Texto, datas e números dos steps do NAVI Vendas / PDV+.
 *
 * <p><b>Datas.</b> O SQLite não tem tipo de data: o NAVI grava ISO-8601 em texto
 * ({@code 2025-08-26T11:57:56.397689}). Por isso nada aqui usa {@code rs.getDate} — a data sai
 * por corte dos 10 primeiros caracteres, que é exatamente o {@code substring_index(...,"T",1)}
 * do script.
 */
final class NaviUtil {

    private NaviUtil() { }

    static String txt(String v) { return v == null ? "" : v.trim(); }

    static String hoje()      { return new SimpleDateFormat("yyyy-MM-dd").format(new java.util.Date()); }
    static String agora()     { return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new java.util.Date()); }
    static String horaAgora() { return new SimpleDateFormat("HH:mm:ss").format(new java.util.Date()); }

    /** SCRIPT: {@code substring_index(data_hora_criado,"T",1)} — só a parte da data. */
    static String data(ResultSet rs, String coluna) {
        try {
            return data(rs.getString(coluna));
        } catch (SQLException e) {
            return null;
        }
    }

    /** Mesmo corte, para texto já em memória. */
    static String data(String iso) {
        String v = txt(iso);
        if (v.length() < 10) return null;
        String d = v.substring(0, 10);
        return d.indexOf('-') > 0 ? d : null;
    }

    /** A data da origem com a hora de agora (o script faz {@code concat(data," ",time(now()))}). */
    static String dataHora(ResultSet rs, String coluna) {
        String d = data(rs, coluna);
        return d == null ? agora() : d + " " + horaAgora();
    }

    /** No NAVI toda linha tem {@code data_hora_deletado}: preenchido = registro apagado. */
    static boolean deletado(ResultSet rs, String coluna) {
        try {
            return !txt(rs.getString(coluna)).isEmpty();
        } catch (SQLException e) {
            return false;
        }
    }
}

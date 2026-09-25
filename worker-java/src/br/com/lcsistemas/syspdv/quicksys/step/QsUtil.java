package br.com.lcsistemas.syspdv.quicksys.step;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/** Texto, datas e as limpezas de cadastro do Quicksys. */
final class QsUtil {

    private QsUtil() { }

    /** O Quicksys é multiempresa; o script confere {@code codemp = 1} na tributação. */
    static final int EMPRESA_ORIGEM = 1;

    /** Nomes genéricos que não viram categoria, subcategoria nem fabricante. */
    static final Set<String> GENERICOS = new HashSet<String>(Arrays.asList(
        "PADRAO", "PADRÃO", "DIVERSOS", "GERAL", "NAO IDENTIFICADO", "NÃO IDENTIFICADO", ","));

    static String txt(String v) { return v == null ? "" : v.trim(); }

    static String hoje()      { return new SimpleDateFormat("yyyy-MM-dd").format(new java.util.Date()); }
    static String agora()     { return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new java.util.Date()); }
    static String horaAgora() { return new SimpleDateFormat("HH:mm:ss").format(new java.util.Date()); }

    static String data(ResultSet rs, String coluna) {
        try {
            java.sql.Date d = rs.getDate(coluna);
            return d == null ? null : d.toString();
        } catch (SQLException e) {
            return null;   // 0000-00-00 do MySQL chega como erro de conversão
        }
    }

    /** A data da origem com a hora de agora; sem data, agora. */
    static String dataHora(ResultSet rs, String coluna) {
        String d = data(rs, coluna);
        return d == null ? agora() : d + " " + horaAgora();
    }

    /**
     * SCRIPT: {@code replace(unipro,'PÃ‡','PÇ')} — a unidade "PÇ" foi gravada em UTF-8 dentro
     * de uma coluna latin1 e voltou com a barriga trocada. A correção vale para qualquer
     * unidade nessa situação, não só PÇ.
     */
    static String unidade(String raw) {
        String u = txt(raw).toUpperCase();
        return u.replace("Ã‡", "Ç").replace("Ãƒ", "Ã").replace("Ã•", "Õ").replace("Ã‰", "É");
    }

    /** O 1 do Quicksys é "ativo"; qualquer outra coisa é inativo. */
    static boolean ativo(String raw) { return "1".equals(txt(raw)); }
}

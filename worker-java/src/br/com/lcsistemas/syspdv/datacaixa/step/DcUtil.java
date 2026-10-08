package br.com.lcsistemas.syspdv.datacaixa.step;

import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Leituras do DATACAIXA TOP MASTER que se repetem em mais de um step.
 *
 * <p>Firebird 2.5 (ODS 11.2). Duas marcas do schema aparecem em quase toda tabela: a coluna
 * {@code EXCLUIDO} ('S'/'N'), que é como o sistema apaga sem apagar, e o {@code ID_FILIAL},
 * que no banco de referência é sempre 1.
 */
final class DcUtil {

    private DcUtil() { }

    static String txt(String v) { return v == null ? "" : v.trim(); }

    static String txt(ResultSet rs, String coluna) {
        try { return txt(rs.getString(coluna)); } catch (SQLException e) { return ""; }
    }

    /** Data em ISO, ou null quando a origem não tem. */
    static String data(ResultSet rs, String coluna) {
        try {
            java.sql.Date d = rs.getDate(coluna);
            return d == null ? null : d.toString();
        } catch (SQLException e) {
            return null;
        }
    }

    /** Só os dígitos, como inteiro. Serve para o código de município (IBGE). */
    static int inteiro(String v) {
        String so = txt(v).replaceAll("[^0-9]", "");
        if (so.isEmpty() || so.length() > 9) return 0;
        try { return Integer.parseInt(so); } catch (NumberFormatException e) { return 0; }
    }

    /** SCRIPT: {@code if(ativo='N',0,1)} — qualquer coisa que não seja 'N' é ativo. */
    static String ativo(String v) { return "N".equalsIgnoreCase(txt(v)) ? "0" : "1"; }

    /**
     * O nome que vai para o LC: o fantasia quando existe, senão a razão.
     *
     * <p>SCRIPT: {@code if(nome_fantasia='',nome,if(nome_fantasia is null,nome,nome_fantasia))}.
     */
    static String nomeUsual(String fantasia, String nome) {
        String f = txt(fantasia);
        return f.isEmpty() ? txt(nome) : f;
    }
}

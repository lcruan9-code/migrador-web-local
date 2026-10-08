package br.com.lcsistemas.syspdv.hera.step;

import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Leituras do HERA Sistemas / Gestão Fácil que se repetem em mais de um step.
 *
 * <p>O schema do HERA é Java/Hibernate: nomes em camelCase, booleano em {@code bit(1)} e
 * código de município como texto. Nada aqui tem SQL — é só leitura defensiva.
 */
final class HeraUtil {

    private HeraUtil() { }

    /** Schema restaurado no container. O dump do MySQL-Front não traz {@code USE}. */
    static final String SCHEMA = "hera";

    static String txt(String v) { return v == null ? "" : v.trim(); }

    /** Texto de uma coluna, já aparado. */
    static String txt(ResultSet rs, String coluna) {
        try { return txt(rs.getString(coluna)); } catch (SQLException e) { return ""; }
    }

    /**
     * Booleano de coluna {@code bit(1)}.
     *
     * <p>{@code rs.getString} num {@code bit} devolve o byte cru ("\0"/"\1"), que não dá para
     * comparar com "1" nem com "S" — é por isso que a leitura passa por aqui.
     */
    static boolean flag(ResultSet rs, String coluna) {
        try { return rs.getBoolean(coluna); } catch (SQLException e) { return false; }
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

    /** Só os dígitos — para o código do município, que chega como texto. */
    static int inteiro(String v) {
        String so = txt(v).replaceAll("[^0-9]", "");
        if (so.isEmpty() || so.length() > 9) return 0;
        try { return Integer.parseInt(so); } catch (NumberFormatException e) { return 0; }
    }

    /**
     * Ativo no LC: no HERA o cadastro morre de duas formas — {@code excluido = 'S'} (apagado
     * na tela) e {@code inativo} ligado. O script trata as duas como inativo.
     */
    static String ativo(String excluido, boolean inativo) {
        return ("S".equalsIgnoreCase(txt(excluido)) || inativo) ? "0" : "1";
    }

    /** O primeiro dos dois que tiver conteúdo — o HERA preenche ora um, ora outro. */
    static String primeiro(String a, String b) {
        String x = txt(a);
        return x.isEmpty() ? txt(b) : x;
    }

    /**
     * Nome de lookup que o script do setor descarta: os genéricos do HERA.
     *
     * <p>{@code Padrao}, {@code Diversos} e {@code Geral} são os grupos que o sistema cria
     * sozinho na instalação; migrá-los duplicaria a categoria 1 do LC, que já existe.
     * A comparação ignora caixa de propósito — na base de referência o grupo vem
     * {@code PADRAO} e o script escreve {@code Padrao}.
     */
    static boolean generico(String nome) {
        String n = txt(nome);
        return n.equalsIgnoreCase("Padrao") || n.equalsIgnoreCase("Padrão")
            || n.equalsIgnoreCase("Diversos") || n.equalsIgnoreCase("Geral");
    }
}

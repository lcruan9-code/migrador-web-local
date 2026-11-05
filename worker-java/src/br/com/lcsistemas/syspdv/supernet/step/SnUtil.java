package br.com.lcsistemas.syspdv.supernet.step;

import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Types;
import java.util.Map;

/**
 * Peças pequenas repetidas pelos steps do SUPERNET. Só o que é do SUPERNET — o que vale para
 * todo sistema está no {@code StepBase}.
 */
final class SnUtil {

    private SnUtil() { }

    /**
     * O registro apagado logicamente desta origem.
     *
     * <p>Toda tabela do SUPERNET tem {@code sr_deleted char(1)}: {@code ''} é registro vivo e
     * {@code 'T'} é apagado. <b>O script do setor só usa esse filtro no financeiro</b> — nos
     * cadastros ele não filtra, e por isso levava lixo junto. Medido nesta base: 45 produtos e
     * 3 clientes apagados, entre eles o próprio "CONSUMIDOR" (codigo 000001), que não deveria
     * mesmo entrar (contrato §5).
     */
    static final String VIVO = "sr_deleted = ''";

    /** Texto da origem sem espaço nas pontas; nunca null. */
    static String s(String v) { return v != null ? v.trim() : ""; }

    /** Só os dígitos. */
    static String digitos(String v) { return s(v).replaceAll("[^0-9]", ""); }

    /**
     * Código numérico de cadastro que serve de chave, ou {@code ""} se não houver.
     *
     * <p>O SUPERNET grava código com zeros à esquerda em {@code varchar} ({@code '000046'}).
     * Como {@code faturas.cliente} e {@code clientes.codigo} são os dois {@code varchar(6)} e
     * casam 28.605/28.605, a chave do mapa é a <b>string</b> normalizada, não o inteiro: assim
     * um cadastro com código não numérico continua casando com o título dele.
     */
    static String chave(String v) {
        String t = s(v);
        return t.isEmpty() ? "" : t.toUpperCase();
    }

    /**
     * {@code true} para código que existe de verdade — nem vazio nem só zeros.
     *
     * <p>Vale para NCM e CEST: nesta base 4.387 dos 6.314 produtos têm {@code ncm =
     * '00000000'}, que é o "sem NCM" do SUPERNET, não um NCM. Deixar passar criaria um NCM
     * zerado no cadastro do cliente e amarraria 4.387 produtos nele. É o {@code and ncm > 0}
     * do script do setor.
     */
    static boolean codigoUtil(String v, int tamanho) {
        String d = digitos(v);
        if (d.length() != tamanho) return false;
        for (int i = 0; i < d.length(); i++) if (d.charAt(i) != '0') return true;
        return false;
    }

    /** Corta o que estoura o {@code double(12,4)} do destino em vez de deixar o INSERT falhar. */
    static double clamp(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return 0;
        if (v > 99999999.9999 || v < -99999999.9999) return 0;
        return v;
    }

    /** Primeiro valor não vazio da lista; "" se todos forem vazios. */
    static String primeiroPreenchido(String... valores) {
        for (String v : valores) {
            String t = s(v);
            if (!t.isEmpty()) return t;
        }
        return "";
    }

    /** Só a parte da data de um timestamp em texto ({@code 2026-01-27 00:00:00}). */
    static String soData(String v) {
        if (v == null || v.trim().length() < 10) return null;
        return v.trim().substring(0, 10);
    }

    static void setIntOrNull(PreparedStatement pst, int idx, Integer v) throws SQLException {
        if (v != null) pst.setInt(idx, v.intValue()); else pst.setNull(idx, Types.INTEGER);
    }

    @SuppressWarnings("unchecked")
    static <K> Map<K, Integer> mapa(br.com.lcsistemas.syspdv.core.MigracaoContext ctx, String chave) {
        Object o = ctx.get(chave);
        return o instanceof Map ? (Map<K, Integer>) o : new java.util.HashMap<K, Integer>();
    }
}

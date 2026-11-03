package br.com.lcsistemas.syspdv.lestore.step;

import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Types;
import java.util.Map;

/**
 * Peças pequenas repetidas pelos steps do LE STORE. Só o que é do LE STORE — o que vale para
 * todo sistema está no {@code StepBase}.
 */
final class LeUtil {

    private LeUtil() { }

    /** Texto da origem sem espaço nas pontas; nunca null. */
    static String s(String v) { return v != null ? v.trim() : ""; }

    /** Só os dígitos — NCM e CEST do LE STORE vêm sem pontuação, mas não custa garantir. */
    static String digitos(String v) { return s(v).replaceAll("[^0-9]", ""); }

    /**
     * Código de PIS/COFINS com dois dígitos.
     *
     * <p>A origem guarda {@code pis_codigo_saida}/{@code cof_codigo_saida} como inteiro, então
     * o CST 01 chega como 1. O destino é {@code varchar(2)} e o LC lê a string: sem o zero à
     * esquerda o PDV não reconhece o CST. É o {@code if(length(x)=1, concat('0',x), x)} do
     * script do setor.
     */
    static String cstDoisDigitos(String v) {
        String d = digitos(v);
        if (d.isEmpty()) return "";
        return d.length() == 1 ? "0" + d : d;
    }

    /**
     * Booleano do Postgres. O driver entrega {@code "t"}/{@code "f"}; o script do setor comparava
     * com {@code '0'} porque rodava sobre a cópia em MySQL, onde a coluna virava tinyint.
     */
    static boolean isTrue(String v) {
        if (v == null) return false;
        String t = v.trim().toLowerCase();
        return t.equals("t") || t.equals("true") || t.equals("1") || t.equals("s") || t.equals("y");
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

    static void setIntOrNull(PreparedStatement pst, int idx, Integer v) throws SQLException {
        if (v != null) pst.setInt(idx, v.intValue()); else pst.setNull(idx, Types.INTEGER);
    }

    static void setDoubleOrNull(PreparedStatement pst, int idx, Double v) throws SQLException {
        if (v != null) pst.setDouble(idx, v.doubleValue()); else pst.setNull(idx, Types.DOUBLE);
    }

    @SuppressWarnings("unchecked")
    static <K> Map<K, Integer> mapa(br.com.lcsistemas.syspdv.core.MigracaoContext ctx, String chave) {
        Object o = ctx.get(chave);
        return o instanceof Map ? (Map<K, Integer>) o : new java.util.HashMap<K, Integer>();
    }
}

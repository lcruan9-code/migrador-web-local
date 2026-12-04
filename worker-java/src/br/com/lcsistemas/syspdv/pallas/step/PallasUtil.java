package br.com.lcsistemas.syspdv.pallas.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.HashMap;
import java.util.Map;

/**
 * Helpers comuns aos steps do PALLAS. Existe para não repetir o mesmo punhado de métodos
 * privados em dez arquivos — nada aqui é regra de negócio, só plumbing.
 *
 * <p>Isolado no pacote do sistema: nenhum outro sistema o usa, nenhum step de outro sistema
 * é tocado por mudança feita aqui.
 */
final class PallasUtil {

    private PallasUtil() { }

    /** Texto aparado; null vira "". */
    static String s(String v) { return v != null ? v.trim() : ""; }

    /** Texto aparado de uma coluna, sem estourar quando a coluna não existe. */
    static String txt(ResultSet rs, String col) {
        try { return s(rs.getString(col)); } catch (SQLException e) { return ""; }
    }

    /**
     * Corta valor fora da faixa do {@code double(12,4)} do destino. NaN/infinito e número
     * absurdo viram 0 — o LC recusa o INSERT inteiro se o valor não couber.
     */
    static double clamp(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return 0;
        if (v > 99999999.9999 || v < -99999999.9999) return 0;
        return v;
    }

    static Integer getIntObj(ResultSet rs, String col) {
        try { int v = rs.getInt(col); return rs.wasNull() ? null : v; } catch (SQLException e) { return null; }
    }

    static Timestamp safeGetTimestamp(ResultSet rs, String col) {
        try { return rs.getTimestamp(col); } catch (SQLException e) { return null; }
    }

    static java.sql.Date safeGetDate(ResultSet rs, String col) {
        try { return rs.getDate(col); } catch (SQLException e) { return null; }
    }

    static void setIntOrNull(PreparedStatement pst, int idx, Integer v) throws SQLException {
        if (v != null) pst.setInt(idx, v); else pst.setNull(idx, Types.INTEGER);
    }

    @SuppressWarnings("unchecked")
    static Map<String, Integer> mapa(MigracaoContext ctx, String chave) {
        Map<String, Integer> m = (Map<String, Integer>) ctx.get(chave);
        return m != null ? m : new HashMap<String, Integer>();
    }

    /**
     * Só os dígitos do começo do texto. O {@code produto.cod_aux} do PALLAS tem oito linhas com
     * lixo colado no fim do EAN ({@code 7896968301340UN19601}); o prefixo numérico recupera o
     * código de barras de verdade em vez de descartar a linha.
     */
    static String prefixoNumerico(String raw) {
        String t = s(raw);
        int i = 0;
        while (i < t.length() && t.charAt(i) >= '0' && t.charAt(i) <= '9') i++;
        return t.substring(0, i);
    }
}

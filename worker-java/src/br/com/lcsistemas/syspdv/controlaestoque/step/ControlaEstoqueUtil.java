package br.com.lcsistemas.syspdv.controlaestoque.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;

import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.HashMap;
import java.util.Map;

/**
 * Helpers comuns aos steps do CONTROLA ESTOQUE. Plumbing, nada de regra de negócio.
 *
 * <p>Isolado no pacote do sistema (CONTRATO §6): nenhum outro sistema o usa, e mexer aqui
 * não toca em step de mais ninguém.
 */
final class ControlaEstoqueUtil {

    /**
     * Data anterior a esta é sentinela de "vazio" do CONTROLA ESTOQUE, não data de verdade.
     * O sistema grava {@code 1900-01-01} em coluna {@code datetime} que ele não preencheu.
     */
    private static final long LIMITE_SENTINELA = -2208956400000L; // 1901-01-01

    private ControlaEstoqueUtil() { }

    /** Texto aparado; null vira "". */
    static String s(String v) { return v != null ? v.trim() : ""; }

    /** Texto aparado de uma coluna, sem estourar quando a coluna não existe. */
    static String txt(ResultSet rs, String col) {
        try { return s(rs.getString(col)); } catch (SQLException e) { return ""; }
    }

    /**
     * Corta valor fora da faixa do {@code double(12,4)} do destino. NaN/infinito e número
     * absurdo viram 0 — o LC recusa o INSERT inteiro se o valor não couber na coluna.
     */
    static double clamp(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return 0;
        if (v > 99999999.9999 || v < -99999999.9999) return 0;
        return v;
    }

    /**
     * Data da origem, com a sentinela {@code 1900-01-01} virando {@code null}.
     *
     * <p>O CONTROLA ESTOQUE não deixa {@code datetime} nulo em várias telas: grava o mínimo
     * do SQL Server. Migrar isso como data faria o LC mostrar nascimento e vencimento em
     * 1900 — pior que campo vazio, porque parece informação.
     */
    static Date data(ResultSet rs, String col) {
        try {
            Date d = rs.getDate(col);
            if (d == null || d.getTime() < LIMITE_SENTINELA) return null;
            return d;
        } catch (SQLException e) { return null; }
    }

    static void setData(PreparedStatement pst, int idx, Date d) throws SQLException {
        if (d != null) pst.setDate(idx, d); else pst.setNull(idx, Types.DATE);
    }

    static void setIntOrNull(PreparedStatement pst, int idx, Integer v) throws SQLException {
        if (v != null) pst.setInt(idx, v); else pst.setNull(idx, Types.INTEGER);
    }

    /** Chave de comparação de nome: aparado e em maiúscula. */
    static String chaveNome(String raw) { return s(raw).toUpperCase(); }

    @SuppressWarnings("unchecked")
    static Map<String, Integer> mapa(MigracaoContext ctx, String chave) {
        Map<String, Integer> m = (Map<String, Integer>) ctx.get(chave);
        return m != null ? m : new HashMap<String, Integer>();
    }
}

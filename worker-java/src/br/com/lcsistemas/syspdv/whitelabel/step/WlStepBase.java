package br.com.lcsistemas.syspdv.whitelabel.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.step.StepBase;
import br.com.lcsistemas.syspdv.whitelabel.EsquemaWhitelabel;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;

/**
 * Base dos steps do motor white-label (padrão DESTAK/INFORTEC {@code cXXXXXX}).
 *
 * <p><b>A lição que estes helpers carregam.</b> Nessas bases, colunas que parecem numéricas
 * ({@code codigo}, {@code codgrupo}, {@code codfornecedor}, {@code codcliente}, {@code situacao},
 * {@code usa_balanca}, {@code cod_municipio_ibge}) são <b>VARCHAR</b> e podem vir vazias ou não
 * numéricas. Um {@code rs.getInt()} direto lança "Error converting to int" no Jaybird e, se
 * estiver fora do try por linha, derruba o step inteiro — foi o que aconteceu na base salomão
 * em 22/06/2026. Por isso tudo passa por {@link #iCol} (lê texto e normaliza) e códigos que vão
 * para coluna VARCHAR no destino passam por {@link #sCol}, que preserva zeros à esquerda e
 * alfanuméricos.
 *
 * <p>Vale a regra geral do projeto: nunca {@code getInt}/{@code getDouble} direto na origem.
 */
public abstract class WlStepBase extends StepBase {

    /** O esquema sondado desta base; os steps montam o SELECT a partir dele. */
    protected static EsquemaWhitelabel esquema(MigracaoContext ctx) {
        return (EsquemaWhitelabel) ctx.get(EsquemaWhitelabel.CHAVE);
    }

    /** Trim seguro (null vira ""). */
    protected static String s(String v) { return v == null ? "" : v.trim(); }

    /** Lê coluna String já trimada (null/erro viram ""). */
    protected static String sCol(ResultSet rs, String col) {
        try { return s(rs.getString(col)); } catch (SQLException e) { return ""; }
    }

    /** Apenas dígitos. */
    protected static String digits(String v) { return v == null ? "" : v.replaceAll("[^0-9]", ""); }

    /** Valor numérico de um varchar (vazio vira 0, dígitos viram int, senão 0). */
    protected static int numVal(String v) {
        String d = digits(v);
        if (d.isEmpty()) return 0;
        try { return Integer.parseInt(d); } catch (NumberFormatException e) { return 0; }
    }

    /** Lê coluna como inteiro sem confiar no tipo declarado na origem. */
    protected static int iCol(ResultSet rs, String col) {
        try { return numVal(rs.getString(col)); } catch (SQLException e) { return 0; }
    }

    /** Lê coluna numérica tolerando texto e coluna ausente (projetada como NULL). */
    protected static double dCol(ResultSet rs, String col) {
        try { return clampD(rs.getDouble(col)); } catch (SQLException e) { return 0; }
    }

    /** Timestamp "agora" para colunas datahora_*. */
    protected static String agora() {
        return new java.sql.Timestamp(System.currentTimeMillis()).toString();
    }

    /** Saneia double (NaN/infinito/estouro viram 0). */
    protected static double clampD(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return 0;
        if (v > 999999999.999 || v < -999999999.999) return 0;
        return v;
    }

    /** setInt que aceita null. */
    protected static void setIntOrNull(PreparedStatement pst, int idx, Integer v) throws SQLException {
        if (v == null) pst.setNull(idx, Types.INTEGER); else pst.setInt(idx, v);
    }
}

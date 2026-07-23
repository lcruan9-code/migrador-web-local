package br.com.lcsistemas.syspdv.athenas.step;

import br.com.lcsistemas.syspdv.step.StepBase;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Base ISOLADA dos steps do ATHENAS - WHITELABEL (Firebird 2.5 / ODS 11.2 → lc_sistemas).
 * Apenas as classes Athenas*Step estendem esta — nenhum outro sistema é afetado.
 *
 * <p>Origem = base ATHENAS (Firebird 2.5). As tabelas têm nomes em MAIÚSCULAS e SEM schema
 * (C000025, C000017, ...). Os mapeamentos de coluna seguem o script legado MySQL fornecido
 * com o banco (fonte de verdade), conferidos contra {@code banco_novo.sql}.
 *
 * <p>REGRA FIREBIRD: nunca compare coluna de código texto com número (ex.: WHERE
 * classificacao_fiscal &gt; 0) — leia como VARCHAR e filtre vazio/zero no Java (erro 22018).
 * Resolução de FK SEMPRE por mapa em memória (origem é somente-leitura).
 */
public abstract class AthenasStepBase extends StepBase {

    /** Trim seguro (null → ""). */
    protected static String s(String v) { return v == null ? "" : v.trim(); }

    /** Lê coluna String já trimada (null/erro → ""). */
    protected static String sCol(ResultSet rs, String col) {
        try { return s(rs.getString(col)); } catch (SQLException e) { return ""; }
    }

    /** Apenas dígitos. */
    protected static String digits(String v) { return v == null ? "" : v.replaceAll("[^0-9]", ""); }

    /** Valor numérico de um varchar (""→0, dígitos→int, senão 0). */
    protected static int numVal(String v) {
        String d = digits(v);
        if (d.isEmpty()) return 0;
        try { return Integer.parseInt(d); } catch (NumberFormatException e) { return 0; }
    }

    /** Lê coluna como inteiro de forma segura (lê como String e parseia; vazio/não-numérico/erro → 0). */
    protected static int iCol(ResultSet rs, String col) {
        try { return numVal(rs.getString(col)); } catch (SQLException e) { return 0; }
    }

    /** Timestamp "agora" como string para colunas datahora_alteracao/datahora_cadastro. */
    protected static String agora() {
        return new java.sql.Timestamp(System.currentTimeMillis()).toString();
    }

    /** Saneia double (NaN/Infinito/estouro → 0). */
    protected static double clampD(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return 0;
        if (v > 999999999.999 || v < -999999999.999) return 0;
        return v;
    }
}

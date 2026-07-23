package br.com.lcsistemas.syspdv.sief.step;

import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Base ISOLADA dos steps do SIEF (Firebird 3.0 / ODS 12 → lc_sistemas).
 * Apenas as classes Sief*Step estendem esta — nenhum outro sistema é afetado.
 *
 * <p>Origem = banco SIEF.FDB (ODS 12 / FB3). As tabelas têm nomes em MAIÚSCULAS e SEM
 * schema (o prefixo {@code siaf.} do .txt era só o schema de staging no MySQL). Os
 * mapeamentos de coluna seguem o arquivo SCRIPT.txt (fonte de verdade), conferidos
 * contra banco_novo.sql.
 *
 * <p>Os campos de endereço em CLIENTES/FORNECEDORES são CHAR fixo no Firebird; o helper
 * {@link #s(String)}/{@link #sCol} faz TRIM sempre.
 */
public abstract class SiefStepBase extends StepBase {

    /** Trib padrão SIEF: todos os produtos têm CST=40 → codigotributario '300' (tabela 'B'). */
    protected static final String CST_CODIGOTRIBUTARIO = "300";
    /** CFOP padrão SIEF (id em lc_sistemas.cfop) conforme SCRIPT.txt. */
    protected static final int ID_CFOP_PADRAO = 289;

    /** Trim seguro (null → ""). */
    protected static String s(String v) { return v == null ? "" : v.trim(); }

    /** Lê coluna String já trimada (null/erro → ""). */
    protected static String sCol(ResultSet rs, String col) {
        try { return s(rs.getString(col)); } catch (SQLException e) { return ""; }
    }

    /** Apenas dígitos. */
    protected static String digits(String v) { return v == null ? "" : v.replaceAll("[^0-9]", ""); }

    /** Valor numérico de um varchar de código fiscal: ""→0, dígitos→int, senão 0. */
    protected static int numVal(String v) {
        String d = digits(v);
        if (d.isEmpty()) return 0;
        try { return Integer.parseInt(d); } catch (NumberFormatException e) { return 0; }
    }

    /** Timestamp "agora" como string para colunas datahora_alteracao. */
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

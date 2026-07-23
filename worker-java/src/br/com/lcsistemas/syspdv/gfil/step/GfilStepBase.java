package br.com.lcsistemas.syspdv.gfil.step;

import br.com.lcsistemas.syspdv.step.StepBase;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Base ISOLADA dos steps do GFIL (Firebird 4 liberado → lc_sistemas).
 * Apenas as classes Gfil*Step estendem esta — nenhum outro sistema é afetado.
 *
 * <p>Origem = banco GFIL liberado (BD_BloqueadoParaGFIL.fdb, ODS 13). As tabelas
 * no Firebird têm nomes em MAIÚSCULAS e SEM schema (o prefixo {@code gfil.} do .txt
 * era apenas o schema de staging no MySQL). Os mapeamentos de coluna seguem o
 * arquivo "2 - script direto das tabelas do sql do sistema.txt" (fonte de verdade).
 */
public abstract class GfilStepBase extends StepBase {

    /** Filial padrão GFIL para produto/preço/estoque/tributação = 1 (matriz).
     *  A base anterior usava 2 por engano; o .txt novo padroniza tudo em filial 1. */
    protected static final int FILIAL_PRODUTOS = 1;
    /** Filial dos títulos financeiros (contas a receber/pagar) — conforme o .txt. */
    protected static final int FILIAL_CONTAS   = 1;

    /** Trim seguro (null → ""). */
    protected static String s(String v) { return v == null ? "" : v.trim(); }

    /** Lê coluna String já trimada (null/erro → ""). */
    protected static String sCol(ResultSet rs, String col) {
        try { return s(rs.getString(col)); } catch (SQLException e) { return ""; }
    }

    /** Apenas dígitos. */
    protected static String digits(String v) { return v == null ? "" : v.replaceAll("[^0-9]", ""); }

    /** Valor numérico de um varchar de código fiscal: ""→0, dígitos→int, senão 0 (espelha a coerção do MySQL). */
    protected static int numVal(String v) {
        String d = digits(v);
        if (d.isEmpty()) return 0;
        try { return Integer.parseInt(d); } catch (NumberFormatException e) { return 0; }
    }

    /** Padroniza NCM: 6→"00"+x, 7→"0"+x, senão inalterado (regra do .txt GFIL). */
    protected static String padNcm(String ncm) {
        String n = s(ncm);
        if (n.length() == 6) return "00" + n;
        if (n.length() == 7) return "0"  + n;
        return n;
    }

    /** Padroniza CEST: 6→"0"+x, senão inalterado (regra do .txt GFIL). */
    protected static String padCest(String cest) {
        String c = s(cest);
        if (c.length() == 6) return "0" + c;
        return c;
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

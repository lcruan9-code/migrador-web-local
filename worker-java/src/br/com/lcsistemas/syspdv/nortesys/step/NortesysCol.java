package br.com.lcsistemas.syspdv.nortesys.step;

import java.util.Set;

/**
 * NORTESYS — utilitários de projeção adaptativa e normalização, isolados no pacote.
 *
 * <p><b>Por que projeção adaptativa.</b> O SCRIPT de NORTESYS foi escrito contra um
 * <i>staging</i> MySQL (por isso as tabelas aparecem como {@code nortesys.<tabela>});
 * no SQL Server real elas são {@code dbo.<tabela>}. O conjunto de colunas de cada versão
 * do NORTESYS em campo não é conhecido linha a linha — só o que o script usa. Pedir uma
 * coluna que não existe derruba o job inteiro depois de restaurar o .MDF; por isso cada
 * step sonda a tabela com {@code probeColumns} e projeta {@code CAST(NULL AS tipo) AS
 * apelido} para o que faltar (mesmo idioma de {@code hiper/HiperVariante} e
 * {@code whitelabel/EsquemaWhitelabel}).
 *
 * <p><b>Por que tudo vira texto.</b> Regra da casa: nada de {@code rs.getInt()} /
 * {@code rs.getDouble()} direto na origem — coluna com cara de número costuma vir VARCHAR
 * e vazia. Tudo é lido como String e convertido por {@code StepBase.numBR} /
 * {@code StepBase.toIntOrNull} / {@link #chave(String)}.
 */
public final class NortesysCol {

    private NortesysCol() {}

    /** A coluna existe no conjunto sondado? (comparação case-insensitive) */
    public static boolean tem(Set<String> cols, String coluna) {
        return cols != null && coluna != null && cols.contains(coluna.trim().toUpperCase());
    }

    /**
     * Projeção textual: {@code CAST(alias.coluna AS VARCHAR(len)) AS coluna} quando existe,
     * {@code CAST(NULL AS VARCHAR(len)) AS coluna} quando não. O apelido é sempre o nome da
     * coluna, então o step lê sempre pelo mesmo nome.
     */
    public static String txt(Set<String> cols, String alias, String coluna, int len) {
        String tipo = "VARCHAR(" + len + ")";
        if (!tem(cols, coluna)) return "CAST(NULL AS " + tipo + ") AS " + coluna;
        return "CAST(" + ref(alias, coluna) + " AS " + tipo + ") AS " + coluna;
    }

    /** Projeção de data/hora sem CAST (para ler com {@code safeGetDate}). */
    public static String data(Set<String> cols, String alias, String coluna) {
        if (!tem(cols, coluna)) return "CAST(NULL AS DATETIME) AS " + coluna;
        return ref(alias, coluna) + " AS " + coluna;
    }

    private static String ref(String alias, String coluna) {
        return (alias == null || alias.isEmpty()) ? coluna : alias + "." + coluna;
    }

    /** trim seguro (null → ""). */
    public static String s(String v) {
        return v != null ? v.trim() : "";
    }

    /**
     * Normaliza um "código" de origem para servir de CHAVE de mapa em memória.
     *
     * <p>O mesmo código pode chegar como {@code "12"}, {@code "012"} ou {@code "12.000"}
     * dependendo do tipo real da coluna no SQL Server (int, char(n) ou numeric). Sem
     * normalizar, o JOIN em memória (que substitui os {@code UPDATE ... INNER JOIN} do
     * script) erraria em silêncio e o produto ficaria sem fabricante/fornecedor.
     */
    public static String chave(String v) {
        String t = s(v);
        if (t.isEmpty()) return "";
        int ponto = t.indexOf('.');
        String base = ponto >= 0 ? t.substring(0, ponto) : t;
        try {
            return String.valueOf(Long.parseLong(base.trim()));
        } catch (NumberFormatException e) {
            return t.toUpperCase();
        }
    }

    /** Protege colunas double(12,4) do destino contra NaN/infinito/estouro. */
    public static double clamp(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return 0;
        if (v > 99999999.9999 || v < -99999999.9999) return 0;
        return v;
    }

    /**
     * CORREÇÃO do SCRIPT ("CORRIGIR CODIGOS INCOMPLETOS"): código de situação tributária
     * com 1 dígito recebe '0' à esquerda ({@code '1' → '01'}).
     */
    public static String pad2(String v) {
        String t = s(v);
        return t.length() == 1 ? "0" + t : t;
    }
}

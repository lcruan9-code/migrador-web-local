package br.com.lcsistemas.syspdv.unificador.dedup;

/**
 * Normalização das chaves de deduplicação.
 *
 * Existe em um lugar só porque o mesmo tratamento precisa valer para os dois lados
 * da comparação. Bancos LC diferentes guardam a mesma descrição com espaços à
 * direita e caixa diferente; comparar cru devolve "tudo novo" em silêncio.
 */
public final class Chaves {

    private Chaves() {}

    /**
     * Nome usado como chave: sem espaços nas pontas e em caixa alta.
     * Nome vazio NUNCA é chave — senão todos os produtos sem descrição casariam
     * entre si e viriam a ser um cadastro só.
     */
    public static String nome(String bruto) {
        if (bruto == null) return "";
        String s = bruto.trim();
        if (s.isEmpty()) return "";
        return s.toUpperCase();
    }

    /**
     * Código de barras usado como chave: sem espaços nas pontas. Vazio não é chave.
     *
     * A regra é exatamente "não vazio", igual à do {@code PreviaDedupCalculador}
     * (que faz {@code LENGTH(IFNULL(codigo_barras,'')) >= 1}). Se um dia isso mudar
     * — por exemplo, para descartar também barras só de zeros — os dois lugares
     * precisam mudar juntos, senão a prévia mostrada ao operador passa a mentir.
     */
    public static String barras(String bruto) {
        if (bruto == null) return "";
        return bruto.trim();
    }
}

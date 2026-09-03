package br.com.lcsistemas.syspdv.unificador;

/**
 * Regras de documento (CPF/CNPJ) para deduplicação entre bancos LC.
 *
 * Documento zerado NUNCA pode ser chave de casamento. Na unificação de 2026-09-03 a
 * filial tinha CLIENTE FINAL e SAIDAS com CPF 00000000000, e a matriz tinha dois
 * clientes reais com o mesmo CPF zerado — casar pelo documento cru ligaria o balcão
 * da filial a uma pessoa física.
 */
public final class Documentos {

    private Documentos() {}

    /** Apenas os dígitos do documento. Nulo vira string vazia. */
    public static String normalizar(String bruto) {
        if (bruto == null) return "";
        StringBuilder sb = new StringBuilder(bruto.length());
        for (int i = 0; i < bruto.length(); i++) {
            char c = bruto.charAt(i);
            if (c >= '0' && c <= '9') sb.append(c);
        }
        return sb.toString();
    }

    /** True só para CPF (11) ou CNPJ (14) que não seja sequência de zeros. */
    public static boolean ehChaveValida(String bruto) {
        String d = normalizar(bruto);
        if (d.length() != 11 && d.length() != 14) return false;
        for (int i = 0; i < d.length(); i++) {
            if (d.charAt(i) != '0') return true;
        }
        return false;
    }
}

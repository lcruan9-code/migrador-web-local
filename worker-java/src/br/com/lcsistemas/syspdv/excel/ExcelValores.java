package br.com.lcsistemas.syspdv.excel;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Utilitários de leitura/normalização de valores das linhas da planilha.
 *
 * <p>As linhas chegam do portal já <b>chaveadas pelo campo do LC</b> (o mapeamento
 * visual é aplicado no navegador). Aqui só extraímos e normalizamos os valores.
 */
public final class ExcelValores {

    private ExcelValores() {}

    /** Valor de um campo do registro, trim; "" quando ausente/nulo. */
    public static String campo(Map<String, String> reg, String chave) {
        if (reg == null) return "";
        String v = reg.get(chave);
        return v != null ? v.trim() : "";
    }

    /** Só dígitos (remove pontuação/espaços). */
    public static String digits(String raw) {
        return raw == null ? "" : raw.replaceAll("[^0-9]", "");
    }

    /**
     * Extrai códigos de barras VÁLIDOS de um texto que pode conter 1 ou 2 (ou mais)
     * códigos juntos em qualquer separador (vírgula, espaço, barra, ponto-e-vírgula…),
     * e/ou códigos com dígitos demais. Quebra por qualquer não-dígito e mantém apenas
     * tokens com tamanho de GTIN válido: 8, 12, 13 ou 14 dígitos, na ordem de aparição.
     *
     * <p>Ex.: {@code "0001010000173,7898914262019"} → [0001010000173, 7898914262019];
     * {@code "123456789012345"} (15 díg.) → [] (nenhum válido).
     */
    public static List<String> codigosBarrasValidos(String raw) {
        List<String> out = new ArrayList<>();
        if (raw == null) return out;
        for (String tok : raw.split("[^0-9]+")) {
            int n = tok.length();
            if (n == 8 || n == 12 || n == 13 || n == 14) out.add(tok);
        }
        return out;
    }

    /**
     * Converte texto de número em double, tolerante a formatos:
     * "1.234,56" (pt-BR), "1,234.56" (en), "12,50", "1234.56", "R$ 1.234,56", vazio→0.
     * O separador decimal é o último símbolo (',' ou '.') que aparece.
     */
    public static double parseNumero(String raw) {
        if (raw == null) return 0;
        String v = raw.trim();
        if (v.isEmpty()) return 0;
        v = v.replaceAll("[^0-9,.-]", "");   // remove R$, espaços, letras
        if (v.isEmpty() || "-".equals(v)) return 0;

        boolean temVirg = v.indexOf(',') >= 0;
        boolean temPont = v.indexOf('.') >= 0;
        if (temVirg && temPont) {
            if (v.lastIndexOf(',') > v.lastIndexOf('.')) {
                v = v.replace(".", "").replace(",", ".");   // '.' milhar, ',' decimal
            } else {
                v = v.replace(",", "");                       // ',' milhar, '.' decimal
            }
        } else if (temVirg) {
            v = v.replace(",", ".");
        }
        try {
            return Double.parseDouble(v);
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}

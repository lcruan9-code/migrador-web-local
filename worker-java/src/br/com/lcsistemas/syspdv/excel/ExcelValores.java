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

    /** Tamanhos fixos dos códigos fiscais, usados para repor o zero que o Excel come. */
    private static final int DIGITOS_NCM  = 8;
    private static final int DIGITOS_CEST = 7;

    /**
     * Repõe os zeros à esquerda que a planilha perdeu.
     *
     * <p><b>Por que existe.</b> NCM e CEST são códigos de tamanho fixo, e os que começam
     * com zero (todo o capítulo 0X: carnes, peixes, laticínios, café, cereais…) são
     * gravados como número pelo Excel, que descarta o zero da frente. O arquivo chega com
     * {@code 2102000} onde o código é {@code 02102000}. Quem exportou não tem como evitar —
     * a perda acontece na célula, antes de qualquer exportação — então a correção é aqui.
     *
     * <p>Medido no produtos.csv do cliente em 14/09/2026 (7.600 linhas):
     * 280 NCMs com 7 dígitos e 304 CESTs com 6. Conferido contra a tabela oficial:
     * {@code 2102000} → {@code 02102000} (0210.20.00, carne salgada) no produto
     * "CHARQUE KG"; {@code 7133399} → {@code 07133399} (0713.33.99, feijão) no
     * "FEIJAO G. LOPES CARIOCA". A inversão bate com o produto.
     *
     * <p>Vazio continua vazio — NCM ausente não vira {@code 00000000}, que seria um código
     * inventado. Valor mais longo que o tamanho oficial passa intacto: não é zero comido,
     * é outra coisa (coluna trocada, código de barras no lugar do NCM), e truncar aqui
     * esconderia o problema em vez de mostrá-lo.
     */
    private static String zerosAEsquerda(String raw, int tamanho) {
        String d = digits(raw);
        if (d.isEmpty() || d.length() >= tamanho) return d;
        StringBuilder sb = new StringBuilder(tamanho);
        for (int i = d.length(); i < tamanho; i++) sb.append('0');
        return sb.append(d).toString();
    }

    /**
     * NCM da planilha, normalizado para 8 dígitos.
     *
     * <p>Usar SEMPRE este método, nunca {@code digits()} cru: o código entra tanto na
     * tabela {@code ncm} quanto na busca que liga o produto a ela. Se um lado padronizar
     * e o outro não, a ligação não casa e o produto sai sem NCM — em silêncio.
     */
    public static String ncm(String raw) {
        return zerosAEsquerda(raw, DIGITOS_NCM);
    }

    /** CEST da planilha, normalizado para 7 dígitos. Mesma regra do {@link #ncm(String)}. */
    public static String cest(String raw) {
        return zerosAEsquerda(raw, DIGITOS_CEST);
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

package br.com.lcsistemas.syspdv.hiper.step;

/**
 * Fixa qual sinonimo vira o codigo de barras do produto no HIPER.
 *
 * <p>O caso real: o produto 10310 ("BONECA MANDINHA NA BANHEIRA") tem dois sinonimos —
 * "10310" (codigo interno) e "7896557308187" (EAN). Ate' 18/09/2026 vencia o primeiro lido,
 * o corretor de GTIN reprovava depois e o operador via "faltou codigo de barras".
 *
 * <p>E, desde 17/12/2026, fixa a regra do Ruan: produto com mais de um codigo de barras vira
 * um produto POR codigo de barras (o 4740 MUCILON tem 7891000035832 e 7891000356890).
 */
public class HiperBarrasSmoke {

    private static int falhas = 0;

    public static void main(String[] args) {
        System.out.println("=== o caso do relato ===");
        ganha("7896557308187", "10310", "EAN-13 vence o codigo interno de 5 digitos");

        System.out.println("");
        System.out.println("=== comprimentos de GTIN ===");
        ganha("7896557308187", "12345678", "EAN-13 vence EAN-8");
        ganha("7896557308187", "78965573081", "13 digitos vence 11 (que nao e' GTIN)");
        ganha("12345678", "1234", "EAN-8 vence codigo interno de 4");

        System.out.println("");
        System.out.println("=== o que nao e' codigo de barras ===");
        eq(0, HiperProdutoStep.pontuarBarras("1234"), "4 digitos: codigo interno");
        eq(0, HiperProdutoStep.pontuarBarras("789655730818X"), "13 com letra nao e' GTIN");
        eq(0, HiperProdutoStep.pontuarBarras(""), "vazio");
        eq(0, HiperProdutoStep.pontuarBarras(null), "null nao quebra");
        eq(4, HiperProdutoStep.pontuarBarras(" 7896557308187 "), "espacos nao atrapalham");

        System.out.println("");
        System.out.println("=== um produto POR codigo de barras (regra do Ruan, 17/12/2026) ===");
        // O caso do relato: 4740 MUCILON MULTICEREAIS NESTLE SACHE 360G.
        listaIgual(new String[] { "7891000035832", "7891000356890" },
                   HiperProdutoStep.barrasQueViramProduto(
                       lista("4740", "7891000035832", "7891000356890")),
                   "os 2 EANs do MUCILON viram 2 produtos; o codigo interno 4740 nao vira");

        listaIgual(new String[] { "7896557308187" },
                   HiperProdutoStep.barrasQueViramProduto(lista("7896557308187", "10310")),
                   "um EAN so' continua gerando um produto so'");

        // Sem isso, um EAN com digito verificador errado criaria um produto repetido que o
        // corretor do AjusteGeral deixaria sem codigo de barras nenhum.
        listaIgual(new String[] { "7891000035832" },
                   HiperProdutoStep.barrasQueViramProduto(
                       lista("7891000035832", "7891000035833")),
                   "EAN com digito verificador errado NAO gera produto");

        listaIgual(new String[] { "1234" },
                   HiperProdutoStep.barrasQueViramProduto(lista("1234")),
                   "sem nenhum GTIN valido: uma linha so', com o melhor palpite");

        listaIgual(new String[] { "" },
                   HiperProdutoStep.barrasQueViramProduto(null),
                   "produto sem sinonimo: uma linha, sem codigo de barras");

        listaIgual(new String[] { "" },
                   HiperProdutoStep.barrasQueViramProduto(lista("123456789012345678")),
                   "sinonimo com mais de 14 digitos nao vai para o campo");

        listaIgual(new String[] { "7891000035832" },
                   HiperProdutoStep.barrasQueViramProduto(
                       lista("7891000035832", "7891000035832")),
                   "o mesmo EAN repetido na origem nao duplica o produto");

        System.out.println(falhas == 0 ? "\nSMOKE OK — escolha de codigo de barras conforme.\n"
                                       : "\nSMOKE FALHOU: " + falhas + " problema(s).\n");
        System.exit(falhas == 0 ? 0 : 1);
    }

    private static java.util.List<String> lista(String... v) {
        return new java.util.ArrayList<String>(java.util.Arrays.asList(v));
    }

    private static void listaIgual(String[] esperado, java.util.List<String> obtido, String msg) {
        boolean ok = obtido != null && obtido.size() == esperado.length;
        if (ok) for (int i = 0; i < esperado.length; i++) {
            if (!esperado[i].equals(obtido.get(i))) { ok = false; break; }
        }
        System.out.println((ok ? "  ok    " : "  FALHA ") + msg
            + (ok ? "" : "  (esperava " + java.util.Arrays.toString(esperado) + ", veio " + obtido + ")"));
        if (!ok) falhas++;
    }

    /** O vencedor deve pontuar MAIS que o perdedor. */
    private static void ganha(String vencedor, String perdedor, String msg) {
        boolean ok = HiperProdutoStep.pontuarBarras(vencedor) > HiperProdutoStep.pontuarBarras(perdedor);
        System.out.println((ok ? "  ok    " : "  FALHA ") + msg);
        if (!ok) falhas++;
    }

    private static void eq(int esperado, int obtido, String msg) {
        boolean ok = esperado == obtido;
        System.out.println((ok ? "  ok    " : "  FALHA ") + msg + (ok ? "" : "  (esperava " + esperado + ", veio " + obtido + ")"));
        if (!ok) falhas++;
    }
}

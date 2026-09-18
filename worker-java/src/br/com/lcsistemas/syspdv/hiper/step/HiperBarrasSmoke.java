package br.com.lcsistemas.syspdv.hiper.step;

/**
 * Fixa qual sinonimo vira o codigo de barras do produto no HIPER.
 *
 * <p>O caso real: o produto 10310 ("BONECA MANDINHA NA BANHEIRA") tem dois sinonimos —
 * "10310" (codigo interno) e "7896557308187" (EAN). Ate' 18/09/2026 vencia o primeiro lido,
 * o corretor de GTIN reprovava depois e o operador via "faltou codigo de barras".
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

        System.out.println(falhas == 0 ? "\nSMOKE OK — escolha de codigo de barras conforme.\n"
                                       : "\nSMOKE FALHOU: " + falhas + " problema(s).\n");
        System.exit(falhas == 0 ? 0 : 1);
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

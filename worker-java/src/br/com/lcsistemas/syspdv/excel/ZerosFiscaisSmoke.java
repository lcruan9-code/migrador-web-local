package br.com.lcsistemas.syspdv.excel;

/**
 * Fixa a reposição dos zeros à esquerda de NCM e CEST vindos de planilha.
 *
 * <p>O Excel grava código fiscal como número e come o zero da frente: o capítulo 0X do
 * NCM (carnes, peixes, laticínios, café, cereais) chega inteiro com 7 dígitos. No
 * produtos.csv do cliente, em 14/09/2026, eram 280 NCMs de 7 dígitos e 304 CESTs de 6,
 * em 7.600 linhas.
 *
 * <p>O caso que este smoke existe para travar é o do vazio e o do comprido: NCM ausente
 * não pode virar "00000000" (código inventado) e valor mais longo que o oficial não pode
 * ser truncado (não é zero comido — é coluna trocada, e truncar esconderia isso).
 */
public class ZerosFiscaisSmoke {

    private static int falhas = 0;

    public static void main(String[] args) {
        oNcm();
        oCest();
        oQueNaoPodeSerMexido();
        osCasosReaisDoCliente();

        System.out.println(falhas == 0 ? "\nSMOKE OK — zeros fiscais conforme.\n"
                                       : "\nSMOKE FALHOU: " + falhas + " problema(s).\n");
        System.exit(falhas == 0 ? 0 : 1);
    }

    private static void oNcm() {
        System.out.println("=== NCM: 8 digitos ===");
        eq("02102000", ExcelValores.ncm("2102000"),  "7 digitos ganham 1 zero");
        eq("00102000", ExcelValores.ncm("102000"),   "6 digitos ganham 2 zeros");
        eq("22011000", ExcelValores.ncm("22011000"), "8 digitos passam intactos");
        eq("02102000", ExcelValores.ncm("0210.20.00"), "pontuacao sai antes de contar");
        eq("02102000", ExcelValores.ncm(" 2102000 "),  "espaco em volta nao atrapalha");
    }

    private static void oCest() {
        System.out.println("\n=== CEST: 7 digitos ===");
        eq("0300200", ExcelValores.cest("300200"),  "6 digitos ganham 1 zero");
        eq("0017002", ExcelValores.cest("17002"),   "5 digitos ganham 2 zeros");
        eq("1706000", ExcelValores.cest("1706000"), "7 digitos passam intactos");
        eq("0300200", ExcelValores.cest("03.002.00"), "pontuacao sai antes de contar");
    }

    private static void oQueNaoPodeSerMexido() {
        System.out.println("\n=== o que nao pode ser inventado nem truncado ===");
        eq("", ExcelValores.ncm(""),    "NCM vazio continua vazio, nao vira 00000000");
        eq("", ExcelValores.cest(""),   "CEST vazio continua vazio");
        eq("", ExcelValores.ncm(null),  "nulo nao estoura e nao inventa codigo");
        eq("", ExcelValores.cest(null), "nulo no CEST tambem");
        eq("", ExcelValores.ncm("   "), "so espaco continua vazio");
        eq("", ExcelValores.ncm("-"),   "so pontuacao continua vazio");

        // Comprido = coluna trocada (codigo de barras no lugar do NCM). Passa intacto
        // para o problema aparecer, em vez de virar um NCM plausivel por truncamento.
        eq("7896040709835", ExcelValores.ncm("7896040709835"), "13 digitos passam sem truncar");
        eq("63079090",      ExcelValores.cest("63079090"),     "CEST de 8 digitos passa sem truncar");
    }

    private static void osCasosReaisDoCliente() {
        System.out.println("\n=== casos do produtos.csv, conferidos contra a tabela oficial ===");
        // 0210.20.00 = carne salgada/seca -> confere com o produto "CHARQUE KG"
        eq("02102000", ExcelValores.ncm("2102000"), "CHARQUE KG -> 0210.20.00 (carne seca)");
        // 0713.33.99 = feijao -> confere com "FEIJAO G. LOPES CARIOCA T1 1KG"
        eq("07133399", ExcelValores.ncm("7133399"), "FEIJAO -> 0713.33.99 (feijao)");
        // O CEST mais repetido do arquivo, em 304 linhas
        eq("0300200", ExcelValores.cest("300200"), "CEST de 304 linhas -> 0300200");
    }

    private static void eq(String esperado, String obtido, String msg) {
        boolean ok = esperado.equals(obtido);
        System.out.println((ok ? "  ok    " : "  FALHA ") + msg
            + (ok ? "" : "  (esperava \"" + esperado + "\", veio \"" + obtido + "\")"));
        if (!ok) falhas++;
    }
}

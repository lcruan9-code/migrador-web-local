package br.com.lcsistemas.syspdv.siscomsql;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Qual coluna de preço da origem vira o preço 1, 2, 3 e 4 do LC.
 *
 * <p><b>Por que é escolha do operador, e não regra fixa.</b> Esta origem tem quatro faixas de
 * preço calculadas sobre o mesmo custo, cada uma com a sua margem:
 * <pre>
 *   C_INICIAL 13,50 → C_FINAL 17,55   (custo + 30%)
 *   VENDA         35,10 = C_FINAL × 2,00   ← MARGEM4 = 100%
 *   PRECO_MINIMO  43,88 = C_FINAL × 2,50   ← MARGEM3 = 150%
 *   PRECO2        52,65 = C_FINAL × 3,00   ← MARGEM2 = 200%
 *   VENDAV        61,42 = C_FINAL × 3,50   ← MARGEM1 = 250%
 * </pre>
 * Os <b>nomes mentem</b> ({@code PRECO_MINIMO} não é o menor, {@code PRECO2} não é o preço 2),
 * e <b>cada loja usa as faixas de um jeito</b> — uma vende no balcão pela mais cara, outra
 * trabalha com duas só. Chumbar o de-para acertaria num cliente e erraria no seguinte, que é
 * exatamente o defeito que este projeto já pagou caro em outros sistemas.
 *
 * <p>O custo não entra nessa escolha porque não é ambíguo: {@code C_INICIAL} é o preço de
 * compra e {@code C_FINAL} é o custo, sempre.
 *
 * <p>Formato que vem do portal: quatro nomes separados por vírgula, na ordem preço 1, 2, 3, 4.
 * <b>Posição vazia = não migrar aquele preço</b> — por exemplo {@code "VENDAV,PRECO2,,"} leva
 * só dois. Vazio ou inválido cai no padrão, que é a escada inteira do mais caro ao mais barato.
 */
public final class SiscomSqlPrecos {

    private static final Logger LOG = Logger.getLogger(SiscomSqlPrecos.class.getName());

    /** As colunas de preço da origem, do mais caro para o mais barato, com o rótulo da tela. */
    public static final Map<String, String> COLUNAS;
    static {
        Map<String, String> m = new LinkedHashMap<String, String>();
        m.put("VENDAV",       "VENDAV — a mais cara (margem 1)");
        m.put("PRECO2",       "PRECO2 — margem 2");
        m.put("PRECO_MINIMO", "PRECO_MINIMO — margem 3");
        m.put("VENDA",        "VENDA — a mais barata (margem 4)");
        COLUNAS = Collections.unmodifiableMap(m);
    }

    /** Sem escolha do operador, a escada inteira: do mais caro para o mais barato. */
    public static final List<String> PADRAO =
        Collections.unmodifiableList(Arrays.asList("VENDAV", "PRECO2", "PRECO_MINIMO", "VENDA"));

    /** Quantos preços o LC tem. */
    public static final int QUANTOS = 4;

    private final List<String> escolha;

    private SiscomSqlPrecos(List<String> escolha) { this.escolha = escolha; }

    /**
     * Lê a escolha do portal. Devolve sempre quatro posições; a vazia significa "não migrar".
     * Nome que não existe na origem é descartado — melhor o preço não ir do que ir zerado
     * sem ninguém notar.
     */
    public static SiscomSqlPrecos de(String bruto) {
        if (bruto == null || bruto.trim().isEmpty()) {
            LOG.info("[SiscomSqlPrecos] sem escolha do operador — usando o padrao " + PADRAO);
            return new SiscomSqlPrecos(PADRAO);
        }
        String[] partes = bruto.split(",", -1);
        List<String> saida = new java.util.ArrayList<String>(QUANTOS);
        for (int i = 0; i < QUANTOS; i++) {
            String v = i < partes.length ? partes[i].trim().toUpperCase() : "";
            if (!v.isEmpty() && !COLUNAS.containsKey(v)) {
                LOG.warning("[SiscomSqlPrecos] coluna de preco desconhecida no preco "
                    + (i + 1) + ": '" + v + "' — esse preco nao vai.");
                v = "";
            }
            saida.add(v);
        }
        LOG.info("[SiscomSqlPrecos] preco 1..4 = " + saida);
        return new SiscomSqlPrecos(saida);
    }

    /** Coluna da origem para o preço {@code n} (1 a 4), ou vazio se o operador não quis. */
    public String coluna(int n) {
        if (n < 1 || n > QUANTOS) return "";
        return escolha.get(n - 1);
    }

    /** {@code true} se algum preço foi escolhido — se nenhum for, o produto vai sem preço. */
    public boolean algum() {
        for (String c : escolha) if (!c.isEmpty()) return true;
        return false;
    }

    @Override public String toString() { return escolha.toString(); }
}

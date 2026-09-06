package br.com.lcsistemas.syspdv.extracao;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Soma o saldo por produto.
 *
 * Em BigDecimal, não double: somar milhares de quantidades em double acumula erro
 * além da tolerância de 0,0001 que a própria conferência usa — o step passaria a
 * reprovar a si mesmo em bancos grandes.
 */
public final class SaldoPorEmpresa {

    private SaldoPorEmpresa() {}

    /** @param linhas cada item é {@code {idProduto (Integer), quantidade (BigDecimal)}} */
    public static Map<Integer, BigDecimal> agregar(List<Object[]> linhas) {
        Map<Integer, BigDecimal> total = new LinkedHashMap<Integer, BigDecimal>();
        if (linhas == null) return total;

        for (Object[] linha : linhas) {
            Integer id = (Integer) linha[0];
            BigDecimal q = (BigDecimal) linha[1];
            if (id == null || q == null || q.compareTo(BigDecimal.ZERO) <= 0) continue;
            BigDecimal atual = total.get(id);
            total.put(id, atual == null ? q : atual.add(q));
        }
        return total;
    }

    /** Soma geral do agregado — o número que a conferência do step compara. */
    public static BigDecimal total(Map<Integer, BigDecimal> agregado) {
        BigDecimal soma = BigDecimal.ZERO;
        if (agregado == null) return soma;
        for (BigDecimal v : agregado.values()) soma = soma.add(v);
        return soma;
    }
}

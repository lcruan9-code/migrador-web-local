package br.com.lcsistemas.syspdv.unificador.dedup;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Soma o saldo da filial por produto de DESTINO.
 *
 * Dois produtos da filial podem ter casado no mesmo produto da matriz (por barras
 * iguais, por nome, ou por serem líder e seguidor do mesmo nome). Sem somar antes
 * de gravar, um saldo sobrescreve o outro e a diferença some sem nenhum erro —
 * foi a armadilha nº 3 da unificação de 2026-09-03.
 *
 * Soma em {@link BigDecimal} porque {@code estoquesaldo.quantidade} é
 * {@code double(12,4)} e a conferência exige diferença menor que 0,0001: somar
 * milhares de {@code double} acumula erro maior que essa tolerância.
 */
public final class AgregadorEstoque {

    /** Casas decimais de {@code double(12,4)} no schema do LC. */
    public static final int ESCALA = 4;

    private AgregadorEstoque() {}

    /**
     * @param saldos saldos da filial, um por produto de origem
     * @return quantidade somada por produto de destino, em ordem de id de destino.
     *         Saldos zerados ou negativos são descartados na entrada, e um grupo
     *         cuja soma não seja positiva também não entra no resultado.
     */
    public static Map<Integer, BigDecimal> agregar(List<SaldoOrigem> saldos) {
        Map<Integer, BigDecimal> soma = new LinkedHashMap<Integer, BigDecimal>();

        for (SaldoOrigem s : saldos) {
            if (!(s.getQuantidade() > 0)) continue;    // NaN cai aqui também
            Integer chave = Integer.valueOf(s.getIdDestino());
            BigDecimal q  = BigDecimal.valueOf(s.getQuantidade()).setScale(ESCALA, RoundingMode.HALF_UP);
            BigDecimal ac = soma.get(chave);
            soma.put(chave, ac == null ? q : ac.add(q));
        }

        Map<Integer, BigDecimal> ordenado = new LinkedHashMap<Integer, BigDecimal>();
        soma.keySet().stream().sorted().forEach(k -> {
            BigDecimal v = soma.get(k);
            if (v.signum() > 0) ordenado.put(k, v);
        });
        return ordenado;
    }

    /** Total geral do que será gravado — usado pela conferência do step. */
    public static BigDecimal total(Map<Integer, BigDecimal> agregado) {
        BigDecimal t = BigDecimal.ZERO.setScale(ESCALA);
        for (BigDecimal v : agregado.values()) t = t.add(v);
        return t;
    }
}

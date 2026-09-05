package br.com.lcsistemas.syspdv.unificador.dedup;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Sem a soma por produto de destino, um saldo sobrescreve o outro e a diferença
 * some sem erro nenhum — foi a armadilha nº 3 da unificação de 2026-09-03.
 */
class AgregadorEstoqueTest {

    private static SaldoOrigem s(int idOrigem, int idDestino, double qtd) {
        return new SaldoOrigem(idOrigem, idDestino, qtd);
    }

    @Test
    void soma_dois_produtos_da_filial_que_casaram_no_mesmo_destino() {
        Map<Integer, BigDecimal> r = AgregadorEstoque.agregar(
                Arrays.asList(s(10, 100, 3), s(11, 100, 4.5), s(12, 200, 1)));

        assertEquals(2, r.size());
        assertEquals(0, new BigDecimal("7.5000").compareTo(r.get(100)));
        assertEquals(0, new BigDecimal("1.0000").compareTo(r.get(200)));
    }

    @Test
    void saldo_negativo_fica_de_fora() {
        Map<Integer, BigDecimal> r = AgregadorEstoque.agregar(
                Arrays.asList(s(10, 100, -5), s(11, 200, 2)));

        assertFalse(r.containsKey(Integer.valueOf(100)));
        assertTrue(r.containsKey(Integer.valueOf(200)));
    }

    @Test
    void saldo_zerado_fica_de_fora() {
        assertTrue(AgregadorEstoque.agregar(Arrays.asList(s(10, 100, 0))).isEmpty());
    }

    @Test
    void um_negativo_nao_derruba_o_positivo_do_mesmo_destino() {
        // O negativo é descartado na entrada — não é abatido do irmão.
        Map<Integer, BigDecimal> r = AgregadorEstoque.agregar(
                Arrays.asList(s(10, 100, 8), s(11, 100, -3)));

        assertEquals(0, new BigDecimal("8.0000").compareTo(r.get(100)));
    }

    @Test
    void soma_grande_fica_dentro_da_tolerancia_da_conferencia() {
        // Somar 10 mil doubles de 0,1 acumula erro maior que 0,0001 — daí BigDecimal.
        List<SaldoOrigem> saldos = new ArrayList<SaldoOrigem>();
        for (int i = 0; i < 10_000; i++) saldos.add(s(i, 100, 0.1));

        BigDecimal total = AgregadorEstoque.total(AgregadorEstoque.agregar(saldos));

        assertTrue(total.subtract(new BigDecimal("1000")).abs()
                        .compareTo(new BigDecimal("0.0001")) <= 0,
                "somou " + total.toPlainString());
    }

    @Test
    void arredonda_para_as_quatro_casas_do_schema() {
        Map<Integer, BigDecimal> r = AgregadorEstoque.agregar(
                Arrays.asList(s(10, 100, 1.00005)));

        assertEquals(AgregadorEstoque.ESCALA, r.get(100).scale());
    }

    @Test
    void devolve_em_ordem_de_produto_de_destino() {
        Map<Integer, BigDecimal> r = AgregadorEstoque.agregar(
                Arrays.asList(s(1, 300, 1), s(2, 100, 1), s(3, 200, 1)));

        assertEquals(Arrays.asList(100, 200, 300), new ArrayList<Integer>(r.keySet()));
    }

    @Test
    void total_de_lista_vazia_e_zero() {
        assertEquals(0, BigDecimal.ZERO.compareTo(
                AgregadorEstoque.total(AgregadorEstoque.agregar(new ArrayList<SaldoOrigem>()))));
    }
}

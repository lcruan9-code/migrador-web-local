package br.com.lcsistemas.syspdv.extracao;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class SaldoPorEmpresaTest {

    private static List<Object[]> linhas(Object[]... l) {
        List<Object[]> r = new ArrayList<Object[]>();
        for (Object[] x : l) r.add(x);
        return r;
    }

    @Test
    void soma_quando_o_mesmo_produto_aparece_em_mais_de_um_local() {
        Map<Integer, BigDecimal> m = SaldoPorEmpresa.agregar(linhas(
                new Object[]{ 7, new BigDecimal("10.5000") },
                new Object[]{ 7, new BigDecimal("4.5000") }));
        assertEquals(0, m.get(7).compareTo(new BigDecimal("15.0000")));
    }

    @Test
    void saldo_zero_ou_negativo_fica_de_fora() {
        Map<Integer, BigDecimal> m = SaldoPorEmpresa.agregar(linhas(
                new Object[]{ 1, new BigDecimal("0.0000") },
                new Object[]{ 2, new BigDecimal("-3.0000") },
                new Object[]{ 3, new BigDecimal("1.0000") }));
        assertFalse(m.containsKey(1));
        assertFalse(m.containsKey(2));
        assertTrue(m.containsKey(3));
    }

    @Test
    void soma_em_BigDecimal_nao_perde_centesimo_em_volume() {
        List<Object[]> muitas = new ArrayList<Object[]>();
        for (int i = 0; i < 10000; i++) muitas.add(new Object[]{ 1, new BigDecimal("0.0001") });
        assertEquals(0, SaldoPorEmpresa.agregar(muitas).get(1).compareTo(new BigDecimal("1.0000")));
    }
}

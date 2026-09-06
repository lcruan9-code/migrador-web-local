package br.com.lcsistemas.syspdv.extracao;

import org.junit.jupiter.api.Test;
import br.com.lcsistemas.syspdv.extracao.modelo.EmpresaAlvo;
import java.util.Arrays;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class PlanoEmpresasTest {

    @Test
    void empresa_1_usa_a_coluna_estoque_e_o_local_1() {
        List<EmpresaAlvo> plano = PlanoEmpresas.montar(Arrays.asList(1));
        assertEquals(1, plano.size());
        assertEquals(1, plano.get(0).getIdEmpresa());
        assertEquals(1, plano.get(0).getIdLocalEstoque());
        assertEquals("estoque", plano.get(0).getColunaEstoque());
    }

    @Test
    void empresas_seguintes_ganham_coluna_propria_e_local_de_mesmo_numero() {
        List<EmpresaAlvo> plano = PlanoEmpresas.montar(Arrays.asList(1, 2, 3));
        assertEquals("estoque2", plano.get(1).getColunaEstoque());
        assertEquals(2, plano.get(1).getIdLocalEstoque());
        assertEquals("estoque3", plano.get(2).getColunaEstoque());
        assertEquals(3, plano.get(2).getIdLocalEstoque());
    }

    @Test
    void a_ordem_segue_o_id_da_empresa_mesmo_fora_de_ordem_na_entrada() {
        List<EmpresaAlvo> plano = PlanoEmpresas.montar(Arrays.asList(3, 1, 2));
        assertEquals(1, plano.get(0).getIdEmpresa());
        assertEquals(3, plano.get(2).getIdEmpresa());
    }

    @Test
    void banco_sem_empresa_nenhuma_devolve_plano_vazio() {
        assertTrue(PlanoEmpresas.montar(java.util.Collections.<Integer>emptyList()).isEmpty());
    }
}

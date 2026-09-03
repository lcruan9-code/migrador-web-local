package br.com.lcsistemas.syspdv.unificador.modelo;

import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EmpresaEncontradaTest {

    @Test
    void empresa_sem_nenhum_movimento_e_cadastrada_vazia() {
        EmpresaEncontrada e = new EmpresaEncontrada(2, "MDV COMERCIAL LTDA",
                "16.595.887/0002-29", 0, 0, 0, 0, 0);
        assertEquals(EstadoEmpresa.CADASTRADA_VAZIA, e.getEstado());
        assertEquals(0, e.getTotalMovimento());
    }

    @Test
    void empresa_com_produto_esta_em_uso() {
        EmpresaEncontrada e = new EmpresaEncontrada(1, "MDV COMERCIAL LTDA",
                "16.595.887/0001-48", 47980, 0, 0, 0, 0);
        assertEquals(EstadoEmpresa.EM_USO, e.getEstado());
    }

    @Test
    void um_unico_titulo_a_receber_ja_coloca_a_empresa_em_uso() {
        EmpresaEncontrada e = new EmpresaEncontrada(3, "FILIAL", "", 0, 0, 1, 0, 0);
        assertEquals(EstadoEmpresa.EM_USO, e.getEstado());
        assertEquals(1, e.getTotalMovimento());
    }

    @Test
    void total_de_movimento_soma_todas_as_contagens() {
        EmpresaEncontrada e = new EmpresaEncontrada(1, "X", "", 10, 20, 30, 40, 50);
        assertEquals(150, e.getTotalMovimento());
    }

    @Test
    void dump_encontra_o_local_ativo_da_empresa() {
        // Armadilha real: o local da empresa 2 e o id 3; o id 2 e da empresa 1 e esta inativo.
        DumpInspecionado d = new DumpInspecionado("matriz", "matriz", "matriz.sql",
                Collections.<EmpresaEncontrada>emptyList(),
                Arrays.asList(
                        new LocalEstoqueEncontrado(1, 1, "LOJA", true),
                        new LocalEstoqueEncontrado(2, 1, "FILIAL", false),
                        new LocalEstoqueEncontrado(3, 2, "LOJA", true)));

        assertTrue(d.localAtivoDaEmpresa(2).isPresent());
        assertEquals(3, d.localAtivoDaEmpresa(2).get().getId());
    }

    @Test
    void dump_nao_devolve_local_inativo() {
        DumpInspecionado d = new DumpInspecionado("matriz", "matriz", "matriz.sql",
                Collections.<EmpresaEncontrada>emptyList(),
                Collections.singletonList(new LocalEstoqueEncontrado(2, 4, "DESATIVADO", false)));

        assertFalse(d.localAtivoDaEmpresa(4).isPresent());
    }

    @Test
    void dump_sem_local_da_empresa_devolve_vazio() {
        DumpInspecionado d = new DumpInspecionado("matriz", "matriz", "matriz.sql",
                Collections.<EmpresaEncontrada>emptyList(),
                Collections.singletonList(new LocalEstoqueEncontrado(1, 1, "LOJA", true)));

        assertFalse(d.localAtivoDaEmpresa(9).isPresent());
    }

    @Test
    void dump_nao_enxerga_adicao_posterior_na_lista_de_empresas_original() {
        List<EmpresaEncontrada> empresas = new ArrayList<EmpresaEncontrada>();
        empresas.add(new EmpresaEncontrada(1, "MATRIZ", "", 0, 0, 0, 0, 0));

        DumpInspecionado d = new DumpInspecionado("matriz", "matriz", "matriz.sql",
                empresas,
                Collections.<LocalEstoqueEncontrado>emptyList());

        empresas.add(new EmpresaEncontrada(2, "FILIAL", "", 0, 0, 0, 0, 0));

        assertEquals(1, d.getEmpresas().size());
    }

    @Test
    void dump_nao_enxerga_adicao_posterior_na_lista_de_locais_original() {
        List<LocalEstoqueEncontrado> locais = new ArrayList<LocalEstoqueEncontrado>();
        locais.add(new LocalEstoqueEncontrado(1, 1, "LOJA", true));

        DumpInspecionado d = new DumpInspecionado("matriz", "matriz", "matriz.sql",
                Collections.<EmpresaEncontrada>emptyList(),
                locais);

        locais.add(new LocalEstoqueEncontrado(2, 1, "FILIAL", true));

        assertEquals(1, d.getLocais().size());
        assertEquals(1, d.localAtivoDaEmpresa(1).get().getId());
    }
}

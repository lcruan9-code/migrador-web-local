package br.com.lcsistemas.syspdv.unificador;

import br.com.lcsistemas.syspdv.unificador.modelo.AlocacaoProposta;
import br.com.lcsistemas.syspdv.unificador.modelo.DumpInspecionado;
import br.com.lcsistemas.syspdv.unificador.modelo.EmpresaEncontrada;
import br.com.lcsistemas.syspdv.unificador.modelo.LocalEstoqueEncontrado;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AlocadorEmpresaTest {

    /** Matriz do caso real: empresa 1 em uso, empresa 2 cadastrada e vazia. */
    private static DumpInspecionado matrizDoCasoReal() {
        return new DumpInspecionado("matriz", "matriz", "matriz.sql",
                Arrays.asList(
                        new EmpresaEncontrada(1, "MDV COMERCIAL LTDA", "16.595.887/0001-48",
                                47980, 23510, 509293, 4775, 100000),
                        new EmpresaEncontrada(2, "MDV COMERCIAL LTDA", "16.595.887/0002-29",
                                0, 0, 0, 0, 0)),
                Arrays.asList(
                        new LocalEstoqueEncontrado(1, 1, "LOJA", true),
                        new LocalEstoqueEncontrado(2, 1, "FILIAL", false),
                        new LocalEstoqueEncontrado(3, 2, "LOJA", true)));
    }

    private static DumpInspecionado filial(String schema) {
        return new DumpInspecionado("filial", schema, schema + ".sql",
                Collections.singletonList(
                        new EmpresaEncontrada(1, "FILIAL LTDA", "16.595.887/0003-00",
                                2681, 2670, 2045, 182, 5000)),
                Collections.singletonList(new LocalEstoqueEncontrado(1, 1, "LOJA", true)));
    }

    @Test
    void primeira_filial_reaproveita_a_empresa_cadastrada_e_vazia() {
        List<AlocacaoProposta> p = AlocadorEmpresa.propor(
                matrizDoCasoReal(), Collections.singletonList(filial("f1")));

        assertEquals(1, p.size());
        assertEquals(2, p.get(0).getIdEmpresa());
        assertFalse(p.get(0).isCriarEmpresa());
    }

    @Test
    void filial_que_reaproveita_empresa_usa_o_local_ativo_dela() {
        List<AlocacaoProposta> p = AlocadorEmpresa.propor(
                matrizDoCasoReal(), Collections.singletonList(filial("f1")));

        // O local da empresa 2 e o 3 - nao o 2, que e da empresa 1 e esta inativo.
        assertEquals(Integer.valueOf(3), p.get(0).getIdLocalEstoque());
        assertFalse(p.get(0).isCriarLocal());
    }

    @Test
    void tres_filiais_recebem_ids_sequenciais_apos_o_slot_vazio() {
        List<DumpInspecionado> filiais = Arrays.asList(filial("f1"), filial("f2"), filial("f3"));

        List<AlocacaoProposta> p = AlocadorEmpresa.propor(matrizDoCasoReal(), filiais);

        assertEquals(3, p.size());
        assertEquals(2, p.get(0).getIdEmpresa());
        assertEquals(3, p.get(1).getIdEmpresa());
        assertEquals(4, p.get(2).getIdEmpresa());
        assertFalse(p.get(0).isCriarEmpresa());
        assertTrue(p.get(1).isCriarEmpresa());
        assertTrue(p.get(2).isCriarEmpresa());
    }

    @Test
    void filial_em_empresa_nova_nao_tem_local_e_precisa_criar() {
        List<AlocacaoProposta> p = AlocadorEmpresa.propor(
                matrizDoCasoReal(), Arrays.asList(filial("f1"), filial("f2")));

        assertNull(p.get(1).getIdLocalEstoque());
        assertTrue(p.get(1).isCriarLocal());
    }

    @Test
    void empresa_com_movimento_nunca_e_reaproveitada() {
        DumpInspecionado matriz = new DumpInspecionado("matriz", "matriz", "matriz.sql",
                Arrays.asList(
                        new EmpresaEncontrada(1, "A", "", 10, 0, 0, 0, 0),
                        new EmpresaEncontrada(2, "B", "", 0, 0, 5, 0, 0)),
                Collections.singletonList(new LocalEstoqueEncontrado(1, 1, "LOJA", true)));

        List<AlocacaoProposta> p = AlocadorEmpresa.propor(
                matriz, Collections.singletonList(filial("f1")));

        assertEquals(3, p.get(0).getIdEmpresa());
        assertTrue(p.get(0).isCriarEmpresa());
    }

    @Test
    void validar_aceita_a_propria_proposta() {
        DumpInspecionado matriz = matrizDoCasoReal();
        List<AlocacaoProposta> p = AlocadorEmpresa.propor(
                matriz, Arrays.asList(filial("f1"), filial("f2")));

        assertTrue(AlocadorEmpresa.validar(matriz, p).isEmpty());
    }

    @Test
    void validar_recusa_filial_apontada_para_empresa_em_uso() {
        // Empresa 3 ja tem movimento real: nao pode receber uma filial.
        DumpInspecionado matriz = new DumpInspecionado("matriz", "matriz", "matriz.sql",
                Arrays.asList(
                        new EmpresaEncontrada(1, "MATRIZ", "", 47980, 0, 0, 0, 0),
                        new EmpresaEncontrada(3, "LOJA CENTRO", "", 1200, 800, 300, 40, 900)),
                Collections.singletonList(new LocalEstoqueEncontrado(1, 1, "LOJA", true)));

        List<AlocacaoProposta> escolhas = new ArrayList<AlocacaoProposta>();
        escolhas.add(new AlocacaoProposta("f1", 3, null, false, true, "escolha manual"));

        List<String> erros = AlocadorEmpresa.validar(matriz, escolhas);

        assertEquals(1, erros.size());
        assertTrue(erros.get(0).contains("em uso"));
        assertTrue(erros.get(0).contains("LOJA CENTRO"));
    }

    @Test
    void validar_recusa_duas_filiais_na_mesma_empresa() {
        List<AlocacaoProposta> escolhas = new ArrayList<AlocacaoProposta>();
        escolhas.add(new AlocacaoProposta("f1", 3, null, true, true, "manual"));
        escolhas.add(new AlocacaoProposta("f2", 3, null, true, true, "manual"));

        List<String> erros = AlocadorEmpresa.validar(matrizDoCasoReal(), escolhas);

        assertEquals(1, erros.size());
        assertTrue(erros.get(0).contains("mais de uma filial"));
    }

    @Test
    void validar_recusa_a_empresa_um_que_e_a_matriz() {
        List<AlocacaoProposta> escolhas = new ArrayList<AlocacaoProposta>();
        escolhas.add(new AlocacaoProposta("f1", 1, 1, false, false, "manual"));

        List<String> erros = AlocadorEmpresa.validar(matrizDoCasoReal(), escolhas);

        assertEquals(1, erros.size());
        assertTrue(erros.get(0).contains("matriz"));
    }
}

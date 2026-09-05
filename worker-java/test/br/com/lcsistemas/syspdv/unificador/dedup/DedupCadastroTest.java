package br.com.lcsistemas.syspdv.unificador.dedup;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DedupCadastroTest {

    private static LinhaCadastro c(int id, String doc, String nome) {
        return new LinhaCadastro(id, doc, nome);
    }

    private static DestinoCadastro acha(List<DestinoCadastro> lista, int idOrigem) {
        for (DestinoCadastro d : lista) if (d.getIdOrigem() == idOrigem) return d;
        throw new AssertionError("sem linha de de-para para " + idOrigem);
    }

    // ── Cliente ─────────────────────────────────────────────────────────────

    @Test
    void cliente_casa_por_documento_ignorando_a_mascara() {
        // Bancos LC diferentes guardam o mesmo CPF com e sem pontuação.
        List<DestinoCadastro> r = DedupCadastro.resolverCliente(
                Arrays.asList(c(10, "111.444.777-35", "MARIA")),
                Arrays.asList(c(4, "11144477735", "MARIA SOUZA")));

        assertEquals(Integer.valueOf(4), acha(r, 10).getIdDestino());
        assertEquals(DestinoCadastro.POR_DOCUMENTO, acha(r, 10).getCriterio());
    }

    @Test
    void cpf_zerado_repetido_nos_dois_lados_nao_pode_casar() {
        // A armadilha nº 1 de 2026-09-03: casar pelo documento cru ligaria o balcão
        // da filial a uma pessoa física real da matriz.
        List<DestinoCadastro> r = DedupCadastro.resolverCliente(
                Arrays.asList(c(10, "00000000000", "JOSE DA SILVA")),
                Arrays.asList(c(4, "00000000000", "ANA PEREIRA")));

        assertNull(acha(r, 10).getIdDestino());
        assertTrue(acha(r, 10).ehNovo());
    }

    @Test
    void documento_curto_demais_nao_e_chave() {
        List<DestinoCadastro> r = DedupCadastro.resolverCliente(
                Arrays.asList(c(10, "12345", "JOSE")),
                Arrays.asList(c(4, "12345", "ANA")));

        assertTrue(acha(r, 10).ehNovo());
    }

    @Test
    void cliente_de_balcao_nao_e_migrado() {
        List<DestinoCadastro> r = DedupCadastro.resolverCliente(
                Arrays.asList(c(10, "00000000000", "CLIENTE FINAL"),
                              c(11, "00000000000", " saidas "),
                              c(12, "11144477735", "MARIA")),
                new ArrayList<LinhaCadastro>());

        assertTrue(acha(r, 10).ehIgnorado());
        assertTrue(acha(r, 11).ehIgnorado());
        assertFalse(acha(r, 12).ehIgnorado());
    }

    @Test
    void cliente_nao_casa_por_nome() {
        // Homônimo é comum; juntar duas pessoas diferentes não tem desfazer.
        List<DestinoCadastro> r = DedupCadastro.resolverCliente(
                Arrays.asList(c(10, "", "JOAO DA SILVA")),
                Arrays.asList(c(4, "", "JOAO DA SILVA")));

        assertTrue(acha(r, 10).ehNovo());
    }

    @Test
    void cliente_com_documento_repetido_na_matriz_desempata_pelo_menor_id() {
        List<DestinoCadastro> r = DedupCadastro.resolverCliente(
                Arrays.asList(c(10, "11144477735", "MARIA")),
                Arrays.asList(c(9, "11144477735", "MARIA"), c(2, "111.444.777-35", "MARIA S")));

        assertEquals(Integer.valueOf(2), acha(r, 10).getIdDestino());
    }

    // ── Fornecedor ──────────────────────────────────────────────────────────

    @Test
    void fornecedor_cai_no_nome_quando_o_documento_e_zerado() {
        // PADRAO e AJUSTE DE ESTOQUE existem nos dois lados com 00.000.000/0000-00.
        List<DestinoCadastro> r = DedupCadastro.resolverFornecedor(
                Arrays.asList(c(10, "00.000.000/0000-00", "PADRAO"),
                              c(11, "00.000.000/0000-00", "AJUSTE DE ESTOQUE")),
                Arrays.asList(c(1, "00.000.000/0000-00", "PADRAO"),
                              c(2, "00.000.000/0000-00", "AJUSTE DE ESTOQUE")));

        assertEquals(Integer.valueOf(1), acha(r, 10).getIdDestino());
        assertEquals(Integer.valueOf(2), acha(r, 11).getIdDestino());
        assertEquals(DestinoCadastro.POR_NOME, acha(r, 10).getCriterio());
    }

    @Test
    void fornecedor_prefere_o_documento_ao_nome() {
        List<DestinoCadastro> r = DedupCadastro.resolverFornecedor(
                Arrays.asList(c(10, "16.595.887/0001-48", "ACME LTDA")),
                Arrays.asList(c(1, "", "ACME LTDA"), c(5, "16595887000148", "ACME COMERCIO")));

        assertEquals(Integer.valueOf(5), acha(r, 10).getIdDestino());
        assertEquals(DestinoCadastro.POR_DOCUMENTO, acha(r, 10).getCriterio());
    }

    @Test
    void fornecedor_sem_documento_e_sem_nome_conhecido_e_novo() {
        List<DestinoCadastro> r = DedupCadastro.resolverFornecedor(
                Arrays.asList(c(10, "", "DISTRIBUIDORA NOVA")),
                Arrays.asList(c(1, "", "PADRAO")));

        assertTrue(acha(r, 10).ehNovo());
    }
}

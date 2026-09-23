package br.com.lcsistemas.syspdv.unificador.dedup;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A cascata de produto é onde um erro corrompe dados sem dar erro: dois produtos
 * viram um, ou o mesmo item vira dois cadastros e um sobrescreve o estoque do outro.
 * Cada caso aqui é uma das armadilhas registradas na spec de 2026-09-03.
 */
class DedupProdutoTest {

    private static LinhaProduto p(int id, String barras, String nome) {
        return new LinhaProduto(id, barras, nome);
    }

    private static DestinoProduto acha(List<DestinoProduto> lista, int idOrigem) {
        for (DestinoProduto d : lista) if (d.getIdOrigem() == idOrigem) return d;
        throw new AssertionError("sem linha de de-para para o produto " + idOrigem);
    }

    @Test
    void casa_pelo_codigo_de_barras_antes_de_qualquer_outra_coisa() {
        List<DestinoProduto> r = DedupProduto.resolver(
                Arrays.asList(p(10, "7891", "MARTELO CABO MADEIRA")),
                Arrays.asList(p(1, "7891", "MARTELO"), p(2, "", "MARTELO CABO MADEIRA")),
                true);

        // Nome idêntico ao produto 2, mas o código de barras manda.
        assertEquals(Integer.valueOf(1), acha(r, 10).getIdDestino());
        assertEquals(DestinoProduto.POR_BARRAS, acha(r, 10).getCriterio());
    }

    @Test
    void codigo_de_barras_vazio_nunca_e_chave() {
        List<DestinoProduto> r = DedupProduto.resolver(
                Arrays.asList(p(10, "  ", "FURADEIRA")),
                Arrays.asList(p(1, "", "PARAFUSO"), p(2, null, "SERROTE")),
                true);

        // Se o vazio casasse, FURADEIRA viraria PARAFUSO.
        assertTrue(acha(r, 10).ehLider());
    }

    @Test
    void nome_ambiguo_desempata_pelo_menor_id() {
        List<DestinoProduto> r = DedupProduto.resolver(
                Arrays.asList(p(10, "", "ARROZ 5KG")),
                Arrays.asList(p(7, "", "ARROZ 5KG"), p(3, "", "arroz 5kg"), p(9, "", "ARROZ 5KG")),
                true);

        assertEquals(Integer.valueOf(3), acha(r, 10).getIdDestino());
        assertEquals(DestinoProduto.POR_NOME, acha(r, 10).getCriterio());
    }

    @Test
    void dedup_por_nome_desligada_cria_produto_novo() {
        List<DestinoProduto> r = DedupProduto.resolver(
                Arrays.asList(p(10, "", "ARROZ 5KG")),
                Arrays.asList(p(3, "", "ARROZ 5KG")),
                false);

        assertNull(acha(r, 10).getIdDestino());
        assertTrue(acha(r, 10).ehLider());
    }

    @Test
    void nome_repetido_dentro_da_filial_elege_um_lider_so() {
        List<DestinoProduto> r = DedupProduto.resolver(
                Arrays.asList(p(20, "", "SABAO EM PO"), p(11, "", "sabao em po"), p(30, "", "SABAO EM PO")),
                new ArrayList<LinhaProduto>(),
                true);

        assertTrue(acha(r, 11).ehLider());
        assertFalse(acha(r, 20).ehLider());
        assertFalse(acha(r, 30).ehLider());
        assertEquals(11, acha(r, 20).getIdLider());
        assertEquals(11, acha(r, 30).getIdLider());
        assertEquals(DestinoProduto.SEGUIDOR, acha(r, 30).getCriterio());
    }

    @Test
    void lider_interno_vale_mesmo_com_a_dedup_por_nome_desligada() {
        // Desligar o nível 2 diz "não junte com a MATRIZ por nome" — não autoriza
        // duplicar o mesmo item dentro da própria filial.
        List<DestinoProduto> r = DedupProduto.resolver(
                Arrays.asList(p(20, "", "SABAO EM PO"), p(11, "", "SABAO EM PO")),
                new ArrayList<LinhaProduto>(),
                false);

        assertTrue(acha(r, 11).ehLider());
        assertEquals(11, acha(r, 20).getIdLider());
    }

    @Test
    void produto_sem_nome_e_sem_barras_e_sempre_o_proprio_lider() {
        List<DestinoProduto> r = DedupProduto.resolver(
                Arrays.asList(p(20, "", "   "), p(21, "", null)),
                new ArrayList<LinhaProduto>(),
                true);

        // Nome vazio não é chave: senão todo produto sem descrição viraria um só.
        assertTrue(acha(r, 20).ehLider());
        assertTrue(acha(r, 21).ehLider());
    }

    @Test
    void a_terceira_loja_reaproveita_o_produto_que_a_primeira_criou() {
        // Loja 1 cria o produto; a matriz cresce; loja 2 e loja 3 casam nele.
        List<LinhaProduto> matriz = new ArrayList<LinhaProduto>();
        matriz.add(p(1, "", "PICANHA KG"));   // criado pela filial 1

        List<DestinoProduto> loja2 = DedupProduto.resolver(
                Arrays.asList(p(50, "", "PICANHA KG")), matriz, true);
        assertEquals(Integer.valueOf(1), acha(loja2, 50).getIdDestino());

        List<DestinoProduto> loja3 = DedupProduto.resolver(
                Arrays.asList(p(80, "", "PICANHA KG")), matriz, true);
        assertEquals(Integer.valueOf(1), acha(loja3, 80).getIdDestino());
    }

    @Test
    void devolve_uma_linha_por_produto_da_filial_em_ordem_de_id() {
        List<DestinoProduto> r = DedupProduto.resolver(
                Arrays.asList(p(30, "7891", "A"), p(10, "", "B"), p(20, "", "B")),
                Arrays.asList(p(1, "7891", "A")),
                true);

        assertEquals(3, r.size());
        assertEquals(10, r.get(0).getIdOrigem());
        assertEquals(20, r.get(1).getIdOrigem());
        assertEquals(30, r.get(2).getIdOrigem());
    }

    @Test
    void barra_repetida_dentro_da_filial_elege_um_lider_so() {
        // Caso real (23/09/2026): um arquivo trazia a mesma barra em tres produtos,
        // com nomes diferentes. Sem agrupar por barra, os tres entravam como tres
        // cadastros e a Conferencia recusava a entrega por barra duplicada.
        List<DestinoProduto> r = DedupProduto.resolver(
                Arrays.asList(p(10, "7891022242003", "ARROZ TIPO 1"),
                              p(11, "7891022242003", "ARROZ TIPO1 5KG"),
                              p(12, "7891022242003", "ARROZ")),
                new ArrayList<LinhaProduto>(),
                true);

        assertEquals(DestinoProduto.LIDER,     acha(r, 10).getCriterio());
        assertEquals(DestinoProduto.SEGUIDOR,  acha(r, 11).getCriterio());
        assertEquals(DestinoProduto.SEGUIDOR,  acha(r, 12).getCriterio());
        assertEquals(10, acha(r, 11).getIdLider());
        assertEquals(10, acha(r, 12).getIdLider());
    }

    @Test
    void a_barra_manda_mais_que_o_nome_tambem_no_lider_interno() {
        // Mesmo nome, barras diferentes: sao itens diferentes e cada um e' o seu lider.
        List<DestinoProduto> r = DedupProduto.resolver(
                Arrays.asList(p(20, "7891111111111", "REFRIGERANTE"),
                              p(21, "7892222222222", "REFRIGERANTE")),
                new ArrayList<LinhaProduto>(),
                true);

        assertEquals(DestinoProduto.LIDER, acha(r, 20).getCriterio());
        assertEquals(DestinoProduto.LIDER, acha(r, 21).getCriterio());
    }
}

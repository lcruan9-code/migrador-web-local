package br.com.lcsistemas.syspdv.step;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * SYSPDV: o código de barras quando a tabela auxiliar não tem nada.
 *
 * <p>Um cliente reclamou que, depois da migração, <b>o código de barras aparecia no campo
 * "código"</b> do produto e o campo de barras vinha vazio. A base explicou (medido em
 * 10/11/2026): {@code PRODUTOAUX} com <b>zero linhas</b> em 70.770 produtos, e
 * <b>64.668 (91%)</b> com {@code PROCOD} que é GTIN escaneável — o cliente cadastra o EAN
 * como código do produto.
 */
class ProdutoBarrasTest {

    /** Um EAN-13 de verdade, dos medidos na base do cliente. */
    private static final String EAN13 = "7898422750176";
    /** Um EAN-8 de verdade, do mesmo cliente (o PROCOD era "00000078901919"). */
    private static final String EAN8 = "78901919";

    /**
     * <b>A correção.</b> Sem auxiliar e com código escaneável, o próprio código vira o
     * código de barras — é o que faz o produto bipar no caixa.
     */
    @Test
    void sem_auxiliar_o_codigo_escaneavel_vira_o_codigo_de_barras() {
        assertEquals(Collections.singletonList(EAN13),
            ProdutoStep.barrasDoProduto(null, EAN13, false));
        assertEquals(Collections.singletonList(EAN8),
            ProdutoStep.barrasDoProduto(Collections.<String>emptyList(), EAN8, false));
    }

    /**
     * <b>A exceção que o Ruan pediu (10/11/2026): balança não se toca.</b> O código do item
     * de balança é reescrito em formato próprio porque é assim que a balança acha o produto.
     * São 2.332 itens na base medida, 973 com código escaneável — todos ficam como estavam.
     */
    @Test
    void item_de_balanca_fica_exatamente_como_estava() {
        assertEquals(Collections.singletonList(""),
            ProdutoStep.barrasDoProduto(null, EAN13, true));
        assertEquals(Collections.singletonList(""),
            ProdutoStep.barrasDoProduto(Collections.<String>emptyList(), EAN8, true));
    }

    /**
     * Quem usa a {@code PRODUTOAUX} normalmente não é afetado: havendo auxiliar, ele manda,
     * e o código do produto não entra na conta. É o que mantém os outros clientes do SYSPDV
     * com o comportamento de sempre.
     */
    @Test
    void havendo_auxiliar_ele_manda_e_nada_muda() {
        List<String> aux = Arrays.asList("7891234567895", "7899876543210");
        assertEquals(aux, ProdutoStep.barrasDoProduto(aux, EAN13, false));
        assertEquals(aux, ProdutoStep.barrasDoProduto(aux, EAN13, true));
        // Um auxiliar só também manda — inclusive quando é diferente do codigo do produto.
        List<String> um = Collections.singletonList("7891234567895");
        assertEquals(um, ProdutoStep.barrasDoProduto(um, EAN13, false));
    }

    /**
     * Código que <b>não</b> é GTIN continua sem virar código de barras. É o que impede a
     * correção de transformar código interno sequencial em barras inventado.
     */
    @Test
    void codigo_que_nao_e_gtin_nao_vira_barras() {
        String[] naoSao = {
            "123",            // curto demais
            "1234567890",     // 10 digitos: nao e' comprimento de GTIN
            "7898422750177",  // 13 digitos, digito verificador ERRADO
            "ABC123",         // tem letra
            "",               // vazio
        };
        for (String cod : naoSao) {
            assertEquals(Collections.singletonList(""),
                ProdutoStep.barrasDoProduto(null, cod, false),
                "nao devia virar codigo de barras: [" + cod + "]");
        }
        assertEquals(Collections.singletonList(""),
            ProdutoStep.barrasDoProduto(null, null, false));
    }

    /**
     * O critério da regra é o {@code escaneavel} do {@link GtinValidator} — o mesmo que o
     * {@code AjusteGeralStep} usa para decidir o que fica em {@code codigo_barras}. Ele
     * dispensa a lista de prefixos do validador legado, que envelhece: comprimento e dígito
     * verificador corretos bastam para o código bipar no PDV.
     *
     * <p>O teste amarra a regra ao predicado em vez de repetir a conta do dígito
     * verificador: trocar o critério por engano faz este teste cair.
     */
    @Test
    void a_regra_segue_exatamente_o_predicado_escaneavel() {
        String[] codigos = {EAN13, EAN8, "20000011", "7898422750177", "1234567890", "ABC123", ""};
        for (String cod : codigos) {
            List<String> esperado = GtinValidator.escaneavel(cod)
                ? Collections.singletonList(cod)
                : Collections.singletonList("");
            assertEquals(esperado, ProdutoStep.barrasDoProduto(null, cod, false),
                "a regra discordou do escaneavel para [" + cod + "]");
        }
    }
}

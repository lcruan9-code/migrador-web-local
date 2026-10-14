package br.com.lcsistemas.syspdv.unificador.step;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * O escopo vem da tela com os nomes do catálogo de grupos, que não são os nomes das
 * entidades. Um step que não reconhece o apelido simplesmente não roda — e não
 * gravar em silêncio é pior que falhar.
 */
class UnificadorContextoTest {

    private static UnificadorContexto ctx(Set<String> tabelas) {
        return ctx(tabelas, false);
    }

    private static UnificadorContexto ctx(Set<String> tabelas, boolean mesmaEmpresa) {
        return new UnificadorContexto(null, "matriz", "f1", 2, 3, mesmaEmpresa, true, tabelas, null);
    }

    /**
     * Matriz + filial NAO e' mesma empresa — e nao pode virar por descuido.
     *
     * <p>Com o sinal ligado, estoque e titulos passam a SOMAR no que ja esta na empresa
     * de destino em vez de exigirem destino vazio. Numa filial de verdade essa exigencia
     * e' a unica coisa que separa "primeira carga" de "carga repetida": ligado por engano,
     * um reenvio dobraria o estoque e a divida do cliente sem erro nenhum.
     */
    @Test
    void mesma_empresa_e_desligado_por_padrao() {
        assertFalse(ctx(null).isMesmaEmpresa());
        assertTrue(ctx(null, true).isMesmaEmpresa());
    }

    @Test
    void escopo_vazio_quer_tudo() {
        UnificadorContexto c = ctx(Collections.<String>emptySet());
        assertTrue(c.quer("PRODUTO"));
        assertTrue(c.quer("PAGAR"));
    }

    @Test
    void escopo_nulo_quer_tudo() {
        assertTrue(ctx(null).quer("ESTOQUE"));
    }

    @Test
    void fornecedor_aceita_o_plural_que_a_tela_manda() {
        assertTrue(ctx(new HashSet<String>(Arrays.asList("FORNECEDORES"))).quer("FORNECEDOR"));
    }

    @Test
    void estoque_aceita_os_nomes_do_grupo_de_estoque() {
        assertTrue(ctx(new HashSet<String>(Arrays.asList("ESTOQUE_SALDO"))).quer("ESTOQUE"));
        assertTrue(ctx(new HashSet<String>(Arrays.asList("AJUSTE_ESTOQUE"))).quer("ESTOQUE"));
    }

    @Test
    void o_que_nao_foi_escolhido_fica_de_fora() {
        UnificadorContexto c = ctx(new HashSet<String>(Arrays.asList("PRODUTO")));
        assertTrue(c.quer("PRODUTO"));
        assertFalse(c.quer("RECEBER"));
        assertFalse(c.quer("CLIENTE"));
    }

    @Test
    void contadores_de_um_step_sao_acumulados_no_mesmo_registro() {
        UnificadorContexto c = ctx(null);
        c.contagem("Produto").inseridos(10);
        c.contagem("Produto").inseridos(5);
        c.contagem("Produto").ignorados(2);

        assertEquals(15, c.contagem("Produto").getInseridos());
        assertEquals(2, c.contagem("Produto").getIgnorados());
        assertEquals(1, c.getContagens().size());
    }

    @Test
    void a_amostra_de_erro_tem_teto_para_nao_inundar_o_relatorio() {
        UnificadorContexto c = ctx(null);
        for (int i = 0; i < UnificadorContexto.AMOSTRA_MAX + 10; i++) {
            c.guardarAmostraErro("Produto", "linha " + i);
        }
        assertEquals(UnificadorContexto.AMOSTRA_MAX, c.getAmostraErros().size());
    }
}

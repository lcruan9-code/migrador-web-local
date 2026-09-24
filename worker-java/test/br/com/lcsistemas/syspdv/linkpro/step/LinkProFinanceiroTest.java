package br.com.lcsistemas.syspdv.linkpro.step;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Contrato do SQL do financeiro do Link Pro.
 *
 * <p>A consulta foi conferida contra o banco do cliente (269 títulos a receber, R$ 20.298,15 —
 * os mesmos do relatório que o cliente extraiu do sistema — e 40 a pagar, R$ 32.199,95). O que
 * estes testes protegem são as quatro decisões que, se alguém mexer sem querer, fazem a conta
 * voltar errada <b>sem quebrar nada</b>: o filtro do universo, o filtro de em-aberto, o lado do
 * plano de contas e a prioridade de quem identifica a contraparte.
 */
class LinkProFinanceiroTest {

    @Test
    void universo_e_o_da_view_do_proprio_link_pro() {
        for (String sql : new String[]{ LinkProFinanceiro.receber(), LinkProFinanceiro.pagar() }) {
            assertTrue(sql.contains("p.flutuante_destino"), "faltou flutuante_destino");
            assertTrue(sql.contains("p.destino_positiva"),  "faltou destino_positiva");
        }
    }

    @Test
    void so_entra_titulo_em_aberto() {
        assertTrue(LinkProFinanceiro.receber().contains("NOT p.liquidada"));
        assertTrue(LinkProFinanceiro.pagar().contains("NOT p.liquidada"));
    }

    @Test
    void o_lado_vem_do_plano_de_contas_e_nao_se_confunde() {
        String receber = LinkProFinanceiro.receber();
        String pagar   = LinkProFinanceiro.pagar();
        assertTrue(receber.contains("AND i.credito_ou_debito"));
        assertFalse(receber.contains("NOT i.credito_ou_debito"), "receber nao pode ser o lado do debito");
        assertTrue(pagar.contains("NOT i.credito_ou_debito"));
    }

    @Test
    void receber_procura_o_cliente_pelas_tres_portas() {
        String sql = LinkProFinanceiro.receber();
        assertTrue(sql.contains("f.id_cliente"),      "cliente direto");
        assertTrue(sql.contains("FROM nfe n"),        "cliente pela nota de saida");
        assertTrue(sql.contains("FROM negociacao g"), "cliente pela entrega");
    }

    @Test
    void pagar_procura_o_fornecedor_direto_e_pela_compra() {
        String sql = LinkProFinanceiro.pagar();
        assertTrue(sql.contains("f.id_fornecedor"));
        assertTrue(sql.contains("FROM compra c"));
    }

    @Test
    void entre_as_fontes_do_lancamento_ganha_a_que_identifica_alguem() {
        // Sem esta ordem, o DISTINCT ON pode ficar com uma fonte vazia e o titulo perde o dono.
        String ordem = " ORDER BY p.id_pc_lancamento_parcela, (x.id_contraparte IS NULL), "
                     + "x.id_pc_lancamento_fonte";
        assertTrue(LinkProFinanceiro.receber().endsWith(ordem));
        assertTrue(LinkProFinanceiro.pagar().endsWith(ordem));
    }

    @Test
    void um_titulo_por_parcela() {
        assertTrue(LinkProFinanceiro.receber().startsWith("SELECT DISTINCT ON (p.id_pc_lancamento_parcela)"));
        assertTrue(LinkProFinanceiro.pagar().startsWith("SELECT DISTINCT ON (p.id_pc_lancamento_parcela)"));
    }

    @Test
    void data_corta_o_timestamp_da_origem() {
        assertEquals("2015-01-27", LinkProReceberStep.data("2015-01-27 00:00:00"));
        assertEquals("2026-09-15", LinkProReceberStep.data("2026-09-15"));
        assertNull(LinkProReceberStep.data("2015"));
        assertNull(LinkProReceberStep.data(null));
    }
}

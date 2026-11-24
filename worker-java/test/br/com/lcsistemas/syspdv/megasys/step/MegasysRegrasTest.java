package br.com.lcsistemas.syspdv.megasys.step;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Regras do MEGASYS (Santana Software) que não dependem de banco.
 *
 * <p>Os números citados vêm da base do cliente DROGA MELO (Capoeiras/PE), medida em 24/11/2026:
 * 10.825 produtos, 577 clientes, 86 fornecedores, 28.901 parcelas de contas a receber — e do
 * relatório "Contas a Receber Detalhada" que o próprio MEGASYS gerou (703 títulos em aberto,
 * 177 clientes, R$ 15.835,44).
 */
class MegasysRegrasTest {

    /* ── Contas a receber: o filtro que decide quanto o cliente vai cobrar ──── */

    /**
     * O defeito que este teste impede: trocar o saldo por um status.
     *
     * <p>Na base de referência {@code CRD_STATUS} é 'V' em 17.433 parcelas, 'A' em 10.630 e NULL
     * em 838, <b>sem relação com o saldo</b>; {@code CRD_S} é 'A' nas 28.901; e 60 parcelas têm
     * {@code CRD_DATA_PGTO} preenchida com saldo ainda positivo (pagamento parcial). Qualquer um
     * desses como filtro entrega o contas a receber errado — e errado em dinheiro.
     */
    @Test
    void em_aberto_e_saldo_positivo_nao_e_status_nem_data_de_pagamento() {
        String sql = MegasysReceberStep.sqlParcelasEmAberto();
        assertTrue(sql.contains("d.CRD_SALDO > 0"),
                "em aberto e' saldo positivo: " + sql);
        assertFalse(sql.contains("CRD_STATUS ="),
                "CRD_STATUS nao tem relacao com o saldo: " + sql);
        assertFalse(sql.contains("CRD_S ="),
                "CRD_S e' 'A' em todas as 28.901 parcelas: " + sql);
        assertFalse(sql.contains("CRD_DATA_PGTO IS NULL"),
                "60 parcelas tem data de pagamento E saldo (pagamento parcial): " + sql);
    }

    /**
     * Só crediário. As 7 parcelas de cartão com saldo (R$ 177,80) ficam de fora: quem deve o
     * dinheiro é a operadora, não o cliente, e o {@code receber} do LC é dívida de cliente.
     */
    @Test
    void so_o_crediario_vira_titulo_do_cliente() {
        String sql = MegasysReceberStep.sqlParcelasEmAberto();
        assertTrue(sql.contains("c.REC_FORMA_PGTO IN (2, 3)"),
                "2 = '0+1 CREDIARIO' (693 titulos) e 3 = '1+1 CREDIARIO' (10): " + sql);
    }

    /** A parcela só encontra o cliente pelo título: sem o JOIN o step não tem REC_CLIENTE. */
    @Test
    void a_parcela_se_liga_ao_titulo_pelo_codigo() {
        String sql = MegasysReceberStep.sqlParcelasEmAberto();
        assertTrue(sql.contains("INNER JOIN CONTAS_RECEBER c ON c.REC_CODIGO = d.CRD_CODIGO"),
                "CRD_CODIGO = REC_CODIGO e' a unica ligacao parcela->titulo: " + sql);
        assertTrue(sql.contains("c.REC_CLIENTE"), "o cliente vem do titulo: " + sql);
    }

    /**
     * O saldo é o que migra, e o valor original tem de vir junto só para o step saber que houve
     * pagamento parcial — nunca para ir ao {@code valor_original} do LC.
     */
    @Test
    void o_saldo_e_o_valor_original_vem_os_dois_da_origem() {
        String sql = MegasysReceberStep.sqlParcelasEmAberto();
        assertTrue(sql.contains("d.CRD_SALDO"), "o saldo e' o que o LC vai cobrar: " + sql);
        assertTrue(sql.contains("d.CRD_VALOR"), "o valor original marca o pagamento parcial: " + sql);
    }

    /* ── Tributação: ramifica pelo regime da tela, nunca por heurística ────── */

    private static Map<String, Integer> cstB() {
        Map<String, Integer> m = new HashMap<String, Integer>();
        m.put("102", 15); m.put("201", 17); m.put("300", 21); m.put("500", 19); m.put("900", 23);
        return m;
    }

    private static Map<String, Integer> cstA() {
        Map<String, Integer> m = new HashMap<String, Integer>();
        m.put("00", 1); m.put("20", 4); m.put("40", 5); m.put("60", 8);
        return m;
    }

    /**
     * O caso de verdade desta base: {@code PRO_CST} é NULL em <b>9.925</b> dos 10.825 produtos.
     * Sem tributação na origem, o produto cai no padrão do regime — e não pode sair com
     * {@code id_cst} nulo, senão o {@code GrupoTributacaoStep} (INNER JOIN em cst) não gera grupo.
     */
    @Test
    void produto_sem_cst_na_origem_cai_no_padrao_do_regime() {
        assertArrayEquals(new int[]{15, 289}, MegasysProdutoStep.resolver(null, cstB(), true));
        assertArrayEquals(new int[]{15, 289}, MegasysProdutoStep.resolver("", cstB(), true));
        assertArrayEquals(new int[]{1, 289},  MegasysProdutoStep.resolver(null, cstA(), false));
        assertArrayEquals(new int[]{1, 289},  MegasysProdutoStep.resolver("", cstA(), false));
    }

    /** Os 900 produtos que têm CST na origem trazem '102', que é CSOSN da tabela 'B'. */
    @Test
    void no_simples_o_csosn_da_origem_e_usado_como_esta() {
        assertArrayEquals(new int[]{15, 289}, MegasysProdutoStep.resolver("102", cstB(), true));
        assertArrayEquals(new int[]{21, 289}, MegasysProdutoStep.resolver("300", cstB(), true));
    }

    /**
     * No NORMAL a tabela 'A' não tem CSOSN nenhum: levar o '102' para lá daria
     * {@code id_cst} nulo. Só a substituição tributária se traduz.
     */
    @Test
    void no_normal_o_csosn_nao_existe_e_so_a_st_se_traduz() {
        assertArrayEquals(new int[]{1, 289}, MegasysProdutoStep.resolver("102", cstA(), false));
        assertArrayEquals(new int[]{8, 355}, MegasysProdutoStep.resolver("500", cstA(), false));
        assertArrayEquals(new int[]{8, 355}, MegasysProdutoStep.resolver("60",  cstA(), false));
    }

    /** CFOP acompanha o CST: 355 quando há ST, 289 no resto (regra do contrato). */
    @Test
    void o_cfop_acompanha_a_substituicao_tributaria() {
        assertEquals(355, MegasysProdutoStep.resolver("500", cstB(), true)[1]);
        assertEquals(355, MegasysProdutoStep.resolver("201", cstB(), true)[1]);
        assertEquals(289, MegasysProdutoStep.resolver("102", cstB(), true)[1]);
        assertEquals(289, MegasysProdutoStep.resolver("300", cstB(), true)[1]);
    }

    /** Código que não existe na tabela do destino não pode deixar o produto sem tributação. */
    @Test
    void cst_desconhecido_cai_no_padrao_em_vez_de_virar_nulo() {
        assertArrayEquals(new int[]{15, 289}, MegasysProdutoStep.resolver("77", cstB(), true));
        assertArrayEquals(new int[]{1, 289},  MegasysProdutoStep.resolver("77", cstA(), false));
    }

    /* ── Campos do produto ──────────────────────────────────────────────────── */

    /** {@code PRO_CST_ORIGEM} é 0 nos 900 produtos com CST e NULL nos outros: NULL vira 0. */
    @Test
    void a_origem_do_produto_vira_zero_quando_a_base_nao_informa() {
        assertEquals("0", MegasysProdutoStep.origem(null));
        assertEquals("0", MegasysProdutoStep.origem(""));
        assertEquals("0", MegasysProdutoStep.origem("0"));
        assertEquals("3", MegasysProdutoStep.origem("3"));
        // origem_produto e' varchar(1): numero maior entra pelo primeiro digito, nao estoura
        assertEquals("1", MegasysProdutoStep.origem("10"));
    }

    /* ── Texto e número ─────────────────────────────────────────────────────── */

    @Test
    void o_documento_formatado_vira_so_digitos() {
        // CPF do cliente 3 na base: "476.226.524-15"; CNPJ do fornecedor vem sem mascara
        assertEquals("47622652415", MegasysUtil.digitos("476.226.524-15"));
        assertEquals("24455677000182", MegasysUtil.digitos("24455677000182"));
        assertEquals("", MegasysUtil.digitos(null));
    }

    @Test
    void cadastro_generico_nao_entra() {
        assertTrue(MegasysUtil.generico(""));
        assertTrue(MegasysUtil.generico("  "));
        assertTrue(MegasysUtil.generico("sem grupo"));
        assertFalse(MegasysUtil.generico("MEDICAMENTOS"));
    }

    @Test
    void valor_absurdo_nao_estoura_a_coluna_do_lc() {
        assertEquals(0.0, MegasysUtil.clamp(Double.NaN));
        assertEquals(0.0, MegasysUtil.clamp(1e12));
        assertEquals(13.9, MegasysUtil.clamp(13.9));
        // saldo negativo existe no estoque (produto 10216 = -1,000) e tem de passar: quem zera
        // e' o AjusteGeralStep, no fim, para todos os sistemas
        assertEquals(-1.0, MegasysUtil.clamp(-1.0));
    }
}

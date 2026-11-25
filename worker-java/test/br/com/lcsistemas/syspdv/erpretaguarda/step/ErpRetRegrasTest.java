package br.com.lcsistemas.syspdv.erpretaguarda.step;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Regras do ERP RETAGUARDA que não dependem de banco.
 *
 * <p>Os números vêm da base do cliente medida em 24/11/2026 (BREVES/PA): 2.475 produtos,
 * 361 pessoas, 20 grupos, 2 marcas, 3.374 títulos de contas a receber.
 */
class ErpRetRegrasTest {

    /* ── Contas a receber: o filtro que decide o dinheiro ───────────────────── */

    /**
     * O defeito que este teste impede: trocar o saldo pelo status.
     *
     * <p>Por {@code SITUACAO IN ('A','P')} seriam 571 títulos; por {@code VL_RESTANTE > 0} são
     * 570 — um título está marcado como aberto com saldo zero. Quem manda é o saldo.
     */
    @Test
    void em_aberto_e_o_saldo_restante_nao_o_status() {
        String sql = ErpRetReceberStep.sqlTitulosEmAberto();
        assertTrue(sql.contains("VL_RESTANTE > 0"),
                "em aberto e' saldo positivo: " + sql);
        assertFalse(sql.contains("SITUACAO ="),
                "um titulo 'A' tem saldo zero: status nao define o que cobrar: " + sql);
        assertFalse(sql.contains("DATA_RECEBIMENTO IS NULL"),
                "265 titulos 'P' tem recebimento parcial E saldo: " + sql);
    }

    /** O valor cheio vem junto só para detectar pagamento parcial, nunca para ser cobrado. */
    @Test
    void o_valor_cheio_vem_so_para_marcar_o_parcial() {
        String sql = ErpRetReceberStep.sqlTitulosEmAberto();
        assertTrue(sql.contains("VALOR"), "o valor original marca o pagamento parcial: " + sql);
        assertTrue(sql.contains("FKCLIENTE"), "o titulo aponta o cliente direto: " + sql);
    }

    /* ── Tributação: ramifica pelo regime, e cada regime lê a sua coluna ────── */

    private static Map<String, Integer> cstB() {
        Map<String, Integer> m = new HashMap<String, Integer>();
        m.put("102", 15); m.put("201", 17); m.put("300", 21); m.put("500", 19); m.put("900", 23);
        return m;
    }

    private static Map<String, Integer> cstA() {
        Map<String, Integer> m = new HashMap<String, Integer>();
        m.put("00", 1); m.put("10", 2); m.put("20", 4); m.put("40", 5); m.put("60", 8);
        return m;
    }

    /** A cascata é a do SCRIPT do setor, item por item. */
    @Test
    void a_cascata_de_csosn_e_a_do_script() {
        assertEquals("102", ErpRetProdutoStep.csosnDoCodigo("0"));
        assertEquals("102", ErpRetProdutoStep.csosnDoCodigo("10"));
        assertEquals("102", ErpRetProdutoStep.csosnDoCodigo("20"));
        assertEquals("300", ErpRetProdutoStep.csosnDoCodigo("40"));
        assertEquals("300", ErpRetProdutoStep.csosnDoCodigo("50"));
        assertEquals("300", ErpRetProdutoStep.csosnDoCodigo("51"));
        assertEquals("500", ErpRetProdutoStep.csosnDoCodigo("60"));
        assertEquals("900", ErpRetProdutoStep.csosnDoCodigo("90"));
        // o CSOSN desta base passa direto: e' '102' nos 2.475 produtos
        assertEquals("102", ErpRetProdutoStep.csosnDoCodigo("102"));
        assertEquals("102", ErpRetProdutoStep.csosnDoCodigo(null));
        assertEquals("102", ErpRetProdutoStep.csosnDoCodigo(""));
    }

    /**
     * O script do setor <b>só</b> resolvia o SIMPLES ({@code where c.tabela = 'B'}). Este teste é
     * o que garante que o NORMAL existe e não cai na tabela errada.
     */
    @Test
    void o_regime_normal_existe_e_usa_a_tabela_A() {
        // SIMPLES le o CSOSN e procura na 'B'
        assertArrayEquals(new int[]{15, 289}, ErpRetProdutoStep.resolver("102", cstB(), true));
        // NORMAL le o CSTICMS e procura na 'A' — '00' nos 2.475 produtos da base
        assertArrayEquals(new int[]{1, 289}, ErpRetProdutoStep.resolver("00", cstA(), false));
        assertArrayEquals(new int[]{8, 355}, ErpRetProdutoStep.resolver("60", cstA(), false));
        // CST de um digito ganha o zero a esquerda antes de procurar
        assertArrayEquals(new int[]{1, 289}, ErpRetProdutoStep.resolver("0", cstA(), false));
    }

    @Test
    void o_cfop_acompanha_a_substituicao_tributaria() {
        assertEquals(355, ErpRetProdutoStep.resolver("60", cstB(), true)[1]);   // vira CSOSN 500
        assertEquals(289, ErpRetProdutoStep.resolver("0", cstB(), true)[1]);
        assertEquals(355, ErpRetProdutoStep.resolver("10", cstA(), false)[1]);  // CST 10 e' ST
    }

    @Test
    void cst_desconhecido_cai_no_padrao_em_vez_de_virar_nulo() {
        // id_cst nulo faria o GrupoTributacaoStep (INNER JOIN em cst) nao gerar grupo nenhum
        assertArrayEquals(new int[]{15, 289}, ErpRetProdutoStep.resolver("77", cstB(), true));
        assertArrayEquals(new int[]{1, 289},  ErpRetProdutoStep.resolver("77", cstA(), false));
    }

    /* ── Telefone: a correção mais cara do script ───────────────────────────── */

    /**
     * O script fixava {@code whatsapp → fax}. Nesta base 153 das 361 pessoas <b>só têm
     * whatsapp</b> ({@code FONE1} vazio em TODAS, {@code CELULAR1} em 3): 150 clientes ficariam
     * com o único telefone que possuem num campo que ninguém olha para cobrar.
     */
    @Test
    void quem_so_tem_whatsapp_recebe_o_numero_no_telefone() {
        String[] r = ErpRetTelefones.escolher("", "91982171488", "");
        assertEquals("91982171488", r[0], "o unico numero tem de ir para o campo telefone");
        assertEquals("", r[1]);
        assertEquals("", r[2]);
    }

    @Test
    void o_celular_vem_antes_do_whatsapp_e_o_fixo_por_ultimo() {
        String[] r = ErpRetTelefones.escolher("91991111111", "91982222222", "9133333333");
        assertArrayEquals(new String[]{"91991111111", "91982222222", "9133333333"}, r);
    }

    /** O mesmo número em duas colunas não ocupa dois campos do LC. */
    @Test
    void numero_repetido_nao_entra_duas_vezes() {
        String[] r = ErpRetTelefones.escolher("91982171488", "91982171488", "");
        assertEquals("91982171488", r[0]);
        assertEquals("", r[1]);
    }

    @Test
    void sem_telefone_nenhum_nao_inventa_campo() {
        assertArrayEquals(new String[]{"", "", ""}, ErpRetTelefones.escolher("", "", ""));
        assertArrayEquals(new String[]{"", "", ""}, ErpRetTelefones.escolher(null, null, null));
    }

    /* ── Unidade: a lista fechada do script virou regra de forma ────────────── */

    /**
     * SCRIPT: {@code unidade IN ('0','789','1UN','.','%','','UN.','UN1','210',',UN','UND')} vira
     * 'UN'. A lista é dos clientes que o setor atendeu; a regra por forma cobre o lixo novo.
     */
    @Test
    void o_lixo_de_unidade_vira_un() {
        for (String lixo : new String[]{"0", "789", "210", ".", "%", "", " ", ","}) {
            assertEquals("UN", ErpRetUtil.unidade(lixo), "deveria virar UN: '" + lixo + "'");
        }
        for (String quase : new String[]{"UN.", "UN1", ",UN", "UND", "un", " UN "}) {
            assertEquals("UN", ErpRetUtil.unidade(quase), "deveria virar UN: '" + quase + "'");
        }
        assertEquals("UN", ErpRetUtil.unidade(null));
    }

    @Test
    void unidade_de_verdade_nao_e_estragada() {
        assertEquals("KG", ErpRetUtil.unidade("KG"));
        assertEquals("LT", ErpRetUtil.unidade("lt"));
        assertEquals("CX", ErpRetUtil.unidade("CX"));
        assertEquals("PC", ErpRetUtil.unidade("PC "));
    }

    /* ── Produto ────────────────────────────────────────────────────────────── */

    @Test
    void a_origem_do_produto_vira_zero_quando_a_base_nao_informa() {
        // ORIGEM e' '0' nos 2.475 produtos da base de referencia
        assertEquals("0", ErpRetProdutoStep.origem("0"));
        assertEquals("0", ErpRetProdutoStep.origem(null));
        assertEquals("0", ErpRetProdutoStep.origem(""));
        assertEquals("3", ErpRetProdutoStep.origem("3"));
    }

    /** NCM e CEST de enchimento não entram — é o {@code ncm > 0} do script. */
    @Test
    void ncm_e_cest_zerados_nao_sao_codigo() {
        assertEquals("", ErpRetNcmStep.norm("00000000"));   // os 2.475 produtos desta base
        assertEquals("", ErpRetNcmStep.norm("1234567"));    // 7 digitos nao e' NCM
        assertEquals("61091000", ErpRetNcmStep.norm("6109.10.00"));
        assertEquals("", ErpRetCestStep.norm("0000000"));
        assertEquals("", ErpRetCestStep.norm("1"));         // o unico "CEST" desta base
        assertEquals("2800100", ErpRetCestStep.norm("28.001.00"));
    }

    @Test
    void cadastro_generico_do_script_nao_entra() {
        // SCRIPT: descricao not in('Geral','Diversos','padrao') — e a marca 1 tambem e' DIVERSOS
        assertTrue(ErpRetUtil.generico("DIVERSOS"));
        assertTrue(ErpRetUtil.generico("Geral"));
        assertTrue(ErpRetUtil.generico("padrao"));
        assertFalse(ErpRetUtil.generico("VESTIDO LONGO"));
        assertFalse(ErpRetUtil.generico("MACAQUINHO CURTO"));
    }

    @Test
    void valor_absurdo_nao_estoura_a_coluna_do_lc() {
        assertEquals(0.0, ErpRetUtil.clamp(Double.NaN));
        assertEquals(0.0, ErpRetUtil.clamp(1e12));
        assertEquals(359.0, ErpRetUtil.clamp(359.0));
        // estoque negativo existe (312 produtos, -459,000) e tem de passar: quem zera e' o
        // AjusteGeralStep, no fim, para todos os sistemas
        assertEquals(-1.0, ErpRetUtil.clamp(-1.0));
    }
}

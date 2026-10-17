package br.com.lcsistemas.syspdv.solucaomendes.step;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * As regras dos steps do SOLUÇÃO MENDES que não dependem de banco.
 *
 * <p>Números da base de referência (out/2026, farmácia no CE, 80 MB): 4.420 produtos com NCM,
 * 4.391 com código de barras no {@code PRO_REFERENCIA}, 4 categorias, 464 laboratórios,
 * 7 clientes (um deles o BALCÃO), 41 fornecedores e <b>nenhum título no financeiro</b>.
 */
class SmRegrasTest {

    @Test
    void o_cst_vem_com_o_prefixo_colado() {
        // PRODUTO.PRO_CST e' "cst60" na base inteira; o LC quer so' o numero.
        assertEquals("60", SmUtil.cstDoTexto("cst60"));
        assertEquals("40", SmUtil.cstDoTexto("cst40"));
        assertEquals("", SmUtil.cstDoTexto(""));
        assertEquals("", SmUtil.cstDoTexto(null));
        // Codigo que ja' vem limpo passa direto.
        assertEquals("00", SmUtil.cstDoTexto("00"));
    }

    @Test
    void o_cst_a_nao_e_cst_e_sim_a_origem_da_mercadoria() {
        // A coluna tem nome enganoso: guarda um digito so', a origem da NF-e.
        assertEquals("0", SmUtil.origemMercadoria("0"));
        assertEquals("3", SmUtil.origemMercadoria("3"));
        assertEquals("4", SmUtil.origemMercadoria("4"));
        // Vazio e' mercadoria nacional, que e' o caso dos 1.131 sem preenchimento.
        assertEquals("0", SmUtil.origemMercadoria(""));
        assertEquals("0", SmUtil.origemMercadoria(null));
        // Qualquer coisa que nao seja um digito de origem tambem cai no nacional.
        assertEquals("0", SmUtil.origemMercadoria("cst60"));
        assertEquals("0", SmUtil.origemMercadoria("9"));
    }

    @Test
    void ncm_so_vale_com_oito_digitos() {
        assertEquals("21069030", SmUtil.normNcm("21069030"));
        assertEquals("30049073", SmUtil.normNcm("3004.90.73"));
        assertEquals("", SmUtil.normNcm("00000000"));
        assertEquals("", SmUtil.normNcm("2106903"));
        assertEquals("", SmUtil.normNcm(null));
    }

    @Test
    void o_balcao_nao_e_cliente() {
        // Na base de referencia o BALCAO e' o cliente de codigo 0.
        assertTrue(SmUtil.ehBalcao("BALCAO"));
        assertTrue(SmUtil.ehBalcao("BALCÃO"));
        assertTrue(SmUtil.ehBalcao(""));
        assertFalse(SmUtil.ehBalcao("MUNICIPIO DE QUITERIANOPOLIS"));
    }

    @Test
    void o_flag_que_tira_do_ar_e_o_S() {
        // PRO_INATIVO e CLI_BLOQUEADO: 'S' e' o que sai inativo no LC.
        assertFalse(SmUtil.ativo("S"));
        assertTrue(SmUtil.ativo("N"));
        assertTrue(SmUtil.ativo(""));
        assertTrue(SmUtil.ativo(null));
    }

    @Test
    void a_unidade_vale_pela_sigla_e_so_se_for_palavra_curta() {
        SmUnidadeStep u = new SmUnidadeStep();
        assertEquals("UN", u.normalizar("UN"));
        assertEquals("CX", u.normalizar(" cx "));
        assertEquals("PCT", u.normalizar("PCT"));
        assertEquals("", u.normalizar(""));
        assertEquals("", u.normalizar("CAIXA COM 12"));
        assertEquals("", u.normalizar("12"));
    }

    @Test
    void a_cidade_casa_sem_acento_e_sem_caixa() {
        // Reserva para quando o IBGE nao casar; a origem digita o nome a mao.
        assertEquals("QUITERIANOPOLIS", SmCidades.normalizar("Quiterianópolis"));
        assertEquals("FORTALEZA", SmCidades.normalizar("  FORTALEZA  "));
        assertEquals("", SmCidades.normalizar(null));
    }
}

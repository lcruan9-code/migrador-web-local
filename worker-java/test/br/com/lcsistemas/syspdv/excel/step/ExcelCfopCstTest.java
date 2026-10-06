package br.com.lcsistemas.syspdv.excel.step;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Qual CST/CSOSN sai do CFOP quando a planilha não traz situação tributária.
 *
 * <p>Os CFOPs e as quantidades vêm do relatório unificado de um cliente (9.249 linhas,
 * out/2026): 4.725 em 5405, 4.483 em 5102, 20 em 6102, 9 em 5101, 3 em 5401, 2 em 5403 e 2 em
 * 5202 — e <b>nenhuma</b> coluna de CST.
 */
class ExcelCfopCstTest {

    @Test
    void mercadoria_com_st_retida_e_csosn_500() {
        // Metade do cadastro do cliente. Sem isto, o produto entraria como venda tributada e o
        // PDV cobraria de novo o ICMS que já foi retido.
        assertEquals("500", ExcelCfopCst.codigoTributario("5405", true));
        assertEquals("60", ExcelCfopCst.codigoTributario("5405", false));
        assertEquals("500", ExcelCfopCst.codigoTributario("6405", true));
    }

    @Test
    void venda_como_substituto_e_csosn_201() {
        assertEquals("201", ExcelCfopCst.codigoTributario("5401", true));
        assertEquals("201", ExcelCfopCst.codigoTributario("5403", true));
        assertEquals("10", ExcelCfopCst.codigoTributario("5401", false));
    }

    @Test
    void venda_normal_e_csosn_102() {
        assertEquals("102", ExcelCfopCst.codigoTributario("5102", true));
        assertEquals("102", ExcelCfopCst.codigoTributario("5101", true));
        assertEquals("102", ExcelCfopCst.codigoTributario("5202", true));
        assertEquals("00", ExcelCfopCst.codigoTributario("5102", false));
    }

    @Test
    void o_primeiro_digito_so_diz_onde_a_operacao_acontece() {
        // 5 = dentro do estado, 6 = fora, 7 = exterior. A natureza é a mesma.
        assertEquals(ExcelCfopCst.codigoTributario("5102", true),
                     ExcelCfopCst.codigoTributario("6102", true));
        assertEquals(ExcelCfopCst.codigoTributario("5405", true),
                     ExcelCfopCst.codigoTributario("6405", true));
    }

    @Test
    void cfop_com_pontuacao_continua_valendo() {
        assertEquals("500", ExcelCfopCst.codigoTributario("5.405", true));
        assertEquals("5405", ExcelCfopCst.norm("5.405"));
    }

    @Test
    void o_que_nao_e_cfop_nao_decide_tributacao() {
        assertNull(ExcelCfopCst.codigoTributario("", true));
        assertNull(ExcelCfopCst.codigoTributario(null, true));
        assertNull(ExcelCfopCst.codigoTributario("51", true));
        assertNull(ExcelCfopCst.codigoTributario("51020", true));
        assertEquals("", ExcelCfopCst.norm("abc"));
    }
}

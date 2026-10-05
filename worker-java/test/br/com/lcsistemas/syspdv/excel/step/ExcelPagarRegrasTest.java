package br.com.lcsistemas.syspdv.excel.step;

import org.junit.jupiter.api.Test;

import java.sql.Date;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Regras do contas a pagar vindo de planilha: as datas e o código que liga o título ao
 * fornecedor.
 *
 * <p>Medido no relatório do MEU ERP Online (412 linhas, 02/10/2026): o vencimento vem como data
 * de verdade, 18 das 37 contrapartes não existem no cadastro de fornecedores e a última linha é
 * um total sem contraparte.
 */
class ExcelPagarRegrasTest {

    // ── datas ────────────────────────────────────────────────────────────────

    @Test
    void aceita_as_tres_formas_que_a_planilha_manda_data() {
        assertEquals(Date.valueOf("2026-12-05"), ExcelPagarStep.parseData("2026-12-05"));
        assertEquals(Date.valueOf("2026-12-05"), ExcelPagarStep.parseData("05/12/2026"));
        assertEquals(Date.valueOf("2026-12-05"), ExcelPagarStep.parseData("2026-12-05 00:00:00"));
    }

    @Test
    void serial_do_excel_vira_data() {
        // 46000 dias depois de 30/12/1899 — o formato que sobra quando a célula perde o formato.
        assertEquals(Date.valueOf("2025-12-23"), ExcelPagarStep.parseData("46014"));
    }

    @Test
    void o_que_nao_e_data_nao_vira_data() {
        assertNull(ExcelPagarStep.parseData(""));
        assertNull(ExcelPagarStep.parseData("Pendente"));
        assertNull(ExcelPagarStep.parseData(null));
        assertNull(ExcelPagarStep.parseData("32/13/2026"));
    }

    @Test
    void sem_emissao_o_titulo_nasce_trinta_dias_antes_de_vencer() {
        assertEquals(Date.valueOf("2026-11-05"),
            ExcelPagarStep.menosDias(Date.valueOf("2026-12-05"), 30));
    }

    // ── ligação com o fornecedor ─────────────────────────────────────────────

    @Test
    void o_codigo_da_origem_e_lido_de_volta_da_observacao() {
        // É assim que o título reencontra o fornecedor: o LC não tem coluna de código próprio.
        assertEquals("8422", ExcelPagarStep.codigoDaObs("CODIGO ORIGEM: 8422\nAPELIDO: BNB"));
        assertEquals("8422", ExcelPagarStep.codigoDaObs("CODIGO ORIGEM: 8422"));
    }

    @Test
    void fornecedor_sem_a_marca_do_codigo_nao_inventa_ligacao() {
        assertEquals("", ExcelPagarStep.codigoDaObs("fornecedor cadastrado a mao"));
        assertEquals("", ExcelPagarStep.codigoDaObs(""));
        assertEquals("", ExcelPagarStep.codigoDaObs(null));
    }
}

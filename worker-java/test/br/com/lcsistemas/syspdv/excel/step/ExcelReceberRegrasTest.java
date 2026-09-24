package br.com.lcsistemas.syspdv.excel.step;

import org.junit.jupiter.api.Test;

import java.sql.Date;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * A regra de emissão do contas a receber vindo de planilha.
 *
 * <p>Planilha de sistema que exporta contas costuma não ter data de emissão — só vencimento e
 * pagamento (é o caso do VELO). A emissão então é o vencimento menos 30 dias. O portal já faz
 * essa conta no preparo; isto aqui é a rede de segurança do worker, para quem manda o JSON
 * direto.
 */
class ExcelReceberRegrasTest {

    @Test
    void emissao_e_o_vencimento_menos_trinta_dias() {
        assertEquals(Date.valueOf("2024-05-14"),
            ExcelReceberStep.menosDias(Date.valueOf("2024-06-13"), 30));
    }

    @Test
    void a_conta_atravessa_a_virada_do_ano() {
        assertEquals(Date.valueOf("2023-12-16"),
            ExcelReceberStep.menosDias(Date.valueOf("2024-01-15"), 30));
    }

    @Test
    void a_conta_respeita_fevereiro_do_ano_bissexto() {
        // 2024 é bissexto: 30 dias antes de 20/03 cai em 19/02, não em 18/02.
        assertEquals(Date.valueOf("2024-02-19"),
            ExcelReceberStep.menosDias(Date.valueOf("2024-03-20"), 30));
    }
}

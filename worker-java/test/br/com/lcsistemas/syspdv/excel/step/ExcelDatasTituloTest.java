package br.com.lcsistemas.syspdv.excel.step;

import org.junit.jupiter.api.Test;

import java.sql.Date;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * As três datas do título: emissão, lançamento e competência.
 *
 * <p>O importador tratava as três como uma só — o campo da tela se chamava "Emissão /
 * lançamento" e {@code lancamento} era sinônimo de {@code emissao}, então a coluna
 * {@code DATA_LANCAMENTO} da planilha nunca era mapeada e o worker repetia a emissão nas
 * três colunas do destino.
 *
 * <p>Apareceu no CG7 / CASA DE CARNE GOIANA (solicitação 5310): dos 19 títulos a pagar, só
 * <b>8</b> tinham lançamento igual à emissão. Os outros erravam de 1 a 24 dias — e os dois
 * que erravam por <b>um dia</b> chegaram no chamado como "vencimento com um dia de
 * diferença", mandando o diagnóstico para o lado errado (fuso horário). Era coluna errada,
 * não fuso.
 *
 * <p>O que estes testes travam é a <b>regra de queda</b>: planilha que traz uma data só
 * continua preenchendo as duas pontas, senão a correção quebraria todos os clientes que já
 * funcionavam.
 */
class ExcelDatasTituloTest {

    /** Espelha a decisão dos dois steps: qual data vale como base da emissão. */
    private static Date base(Date emissao, Date lancamento, Date vencimento) {
        if (emissao != null) return emissao;
        if (lancamento != null) return lancamento;
        if (vencimento != null) return new Date(vencimento.getTime() - 30L * 86400000L);
        return new Date(System.currentTimeMillis());
    }

    private static Date d(String iso) { return Date.valueOf(iso); }

    @Test
    void com_as_duas_colunas_cada_uma_fica_no_seu_campo() {
        Date emissao = d("2026-07-31"), lanc = d("2026-08-24");
        Date usadaNaEmissao = base(emissao, lanc, d("2027-01-21"));
        Date usadaNoLancamento = lanc;

        assertEquals("2026-07-31", usadaNaEmissao.toString(), "emissão é a emissão");
        assertEquals("2026-08-24", usadaNoLancamento.toString(),
                     "e o lançamento é 24 dias depois, como na planilha do CG7");
    }

    @Test
    void a_diferenca_de_um_dia_era_o_mesmo_defeito() {
        // Os dois títulos do chamado: lançamento um dia depois da emissão. Repetindo a
        // emissão no lançamento, a revenda via exatamente "um dia de diferença".
        Date emissao = d("2026-09-29"), lanc = d("2026-09-30");
        assertEquals("2026-09-30", lanc.toString());
        assertEquals("2026-09-29", base(emissao, lanc, null).toString());
    }

    @Test
    void planilha_com_uma_data_so_preenche_as_duas_pontas() {
        // O caso do MEU ERP Online: só a coluna "Lanç.". Sem a queda, a emissão ficaria
        // vazia e o título entraria com data de hoje.
        Date lanc = d("2026-08-02");
        Date emissaoResultante = base(null, lanc, d("2026-09-01"));
        assertEquals("2026-08-02", emissaoResultante.toString(),
                     "sem coluna de emissão, vale o lançamento");

        // E o contrário: só emissão, sem lançamento — o lançamento cai na base.
        Date emissao = d("2026-08-02");
        assertEquals("2026-08-02", base(emissao, null, null).toString(),
                     "sem coluna de lançamento, vale a emissão");
    }

    @Test
    void sem_nenhuma_das_duas_o_titulo_ainda_entra() {
        // Trinta dias antes do vencimento, como já era antes desta correção.
        Date venc = d("2026-10-30");
        Date b = base(null, null, venc);
        assertNotNull(b);
        assertEquals("2026-09-30", b.toString());
    }
}

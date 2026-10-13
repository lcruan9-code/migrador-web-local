package br.com.lcsistemas.syspdv.acmil.step;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * O financeiro do ACMIL — as duas regras em que o script manual contraria o próprio sistema do
 * cliente, e a numeração de parcela.
 *
 * <p>Os números vêm do banco do cliente (out/2026): 54 linhas em aberto no TB_MOVRECEBER
 * (R$ 53.515,00) e 158 documentos pendentes no TB_DOCTOS_PAGAR (R$ 403.648,81, o "Total Geral"
 * do relatório de Documentos Pendentes que o cliente imprimiu do ACMIL).
 */
class AcmilFinanceiroTest {

    @Test
    void receber_nao_filtra_por_especie() {
        // O script traz `especie = 'PD'`, que pega 4 das 54 linhas em aberto. A coluna é texto
        // livre: no banco do cliente vem '1', 'NF', 'PD', '12', '16', '08' e 'LM' para linhas
        // da mesma natureza.
        assertFalse(AcmilReceberStep.SQL_EM_ABERTO.toUpperCase().contains("ESPECIE"),
            "ESPECIE nao pode entrar no filtro do a receber");
    }

    @Test
    void receber_e_debito_com_saldo_nao_cancelado_e_nao_apagado() {
        String sql = AcmilReceberStep.SQL_EM_ABERTO.toUpperCase();
        assertTrue(sql.contains("DEBCRE = 'D'"), "credito nao e titulo a receber");
        assertTrue(sql.contains("SALDO > 0"), "o que esta em aberto e o saldo");
        assertTrue(sql.contains("CANCELADO = 'N'"));
        assertTrue(sql.contains("COALESCE(EXCLUIDO,'') <> '*'"), "soft-delete do ACMIL");
    }

    @Test
    void pagar_nao_filtra_por_numlote() {
        // O script traz `numlote is not null`, que derruba 28 documentos e R$ 147.067,21 —
        // dinheiro que o relatorio do proprio cliente conta.
        assertFalse(AcmilPagarStep.SQL_PENDENTE.toUpperCase().contains("NUMLOTE"),
            "NUMLOTE nao pode entrar no filtro do a pagar");
    }

    @Test
    void pagar_segue_a_regra_da_view_do_acmil() {
        // VI_DOCTOS_PAGAR_PENDENTES: EXCLUIDO IS NULL AND DTBAIXA IS NULL AND VLRBAIXA >= 0.
        String sql = AcmilPagarStep.SQL_PENDENTE.toUpperCase();
        assertTrue(sql.contains("DTBAIXA IS NULL"), "documento com baixa nao esta pendente");
        assertTrue(sql.contains("VLRBAIXA"));
        assertTrue(sql.contains("COALESCE(EXCLUIDO,'') <> '*'"));
    }

    @Test
    void parcela_conta_tambem_as_ja_quitadas_da_mesma_venda() {
        // NUMAGRUP 67 do banco do cliente: venda em 6x da Karen, todas as 6 em aberto.
        Map<Integer, Integer> vendas = new HashMap<>();
        vendas.put(Integer.valueOf(67), Integer.valueOf(6));
        assertEquals("1/6", AcmilReceberStep.parcela(vendas, Integer.valueOf(67), 1));
        assertEquals("6/6", AcmilReceberStep.parcela(vendas, Integer.valueOf(67), 6));
    }

    @Test
    void venda_a_vista_com_numero_de_documento_repetido_sai_um_de_um() {
        // O CODCLI 60 tem duas vendas com NUMDOC '0000000001': a 58 em 2x (quitada) e a 73 a
        // vista (em aberto). Agrupar por NUMDOC faria a segunda sair como "1/2".
        Map<Integer, Integer> vendas = new HashMap<>();
        vendas.put(Integer.valueOf(58), Integer.valueOf(2));
        vendas.put(Integer.valueOf(73), Integer.valueOf(1));
        assertEquals("1/1", AcmilReceberStep.parcela(vendas, Integer.valueOf(73), 1));
        assertEquals("2/2", AcmilReceberStep.parcela(vendas, Integer.valueOf(58), 2));
    }

    @Test
    void sem_agrupamento_a_parcela_fecha_em_si_mesma() {
        Map<Integer, Integer> vendas = new HashMap<>();
        assertEquals("1/1", AcmilReceberStep.parcela(vendas, null, 1));
        assertEquals("3/3", AcmilReceberStep.parcela(vendas, Integer.valueOf(99), 3));
        assertEquals("1/1", AcmilReceberStep.parcela(null, Integer.valueOf(1), 0));
    }

    @Test
    void agrupamento_incoerente_nao_gera_parcela_impossivel() {
        // Se o grupo disser menos parcelas que o numero da propria parcela, "4/2" seria mentira.
        Map<Integer, Integer> vendas = new HashMap<>();
        vendas.put(Integer.valueOf(10), Integer.valueOf(2));
        assertEquals("4/4", AcmilReceberStep.parcela(vendas, Integer.valueOf(10), 4));
    }
}

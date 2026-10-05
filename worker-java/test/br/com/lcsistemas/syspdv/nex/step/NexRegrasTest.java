package br.com.lcsistemas.syspdv.nex.step;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Regras do NEX que não dependem de arquivo: código de barras, endereço, sexo e genéricos. */
class NexRegrasTest {

    private static Map<String, Object> reg(Object... kv) {
        Map<String, Object> m = new HashMap<String, Object>();
        for (int i = 0; i < kv.length; i += 2) m.put(String.valueOf(kv[i]), kv[i + 1]);
        return m;
    }

    // ── código de barras ─────────────────────────────────────────────────────

    @Test
    void o_ean_manda_quando_existe() {
        assertEquals("7894164005901",
            NexProdutoStep.codigoDeBarras("7894164005901", "000014"));
    }

    @Test
    void sem_ean_vale_o_codigo_se_tiver_cara_de_codigo_de_barras() {
        // Na farmácia de referência o código do produto É o EAN em 2.320 dos 2.377.
        assertEquals("7896004710464", NexProdutoStep.codigoDeBarras("", "7896004710464"));
    }

    @Test
    void codigo_curto_nao_vira_codigo_de_barras() {
        // "000014" é numeração interna: no PDV, bipar isso traria o produto errado.
        assertEquals("", NexProdutoStep.codigoDeBarras("", "000014"));
        assertEquals("", NexProdutoStep.codigoDeBarras("", ""));
        assertEquals("", NexProdutoStep.codigoDeBarras(null, null));
    }

    // ── cadastro ─────────────────────────────────────────────────────────────

    @Test
    void endereco_junta_as_duas_linhas_da_origem() {
        assertEquals("RUA A - APTO 2",
            NexFornecedorStep.endereco(reg("Endereco", "RUA A", "Endereco2", "APTO 2")));
        assertEquals("RUA A", NexFornecedorStep.endereco(reg("Endereco", "RUA A")));
    }

    @Test
    void sexo_vem_como_uma_letra() {
        assertEquals("Feminino", NexClienteStep.sexo("F"));
        assertEquals("Masculino", NexClienteStep.sexo("m"));
        assertNull(NexClienteStep.sexo(""));
        assertNull(NexClienteStep.sexo(null));
    }

    @Test
    void ncm_so_vale_com_oito_digitos() {
        assertEquals("30049099", NexNcmStep.norm("3004.90.99"));
        assertEquals("", NexNcmStep.norm("00000000"));
        assertEquals("", NexNcmStep.norm("3004"));
        assertEquals("", NexNcmStep.norm(null));
    }

    // ── leitura dos valores ──────────────────────────────────────────────────

    @Test
    void zero_no_nex_significa_sem_ligacao() {
        // Produto.Fornecedor = 0 não é o fornecedor de id 0: é "nenhum".
        assertNull(NexUtil.inteiro(reg("Fornecedor", Integer.valueOf(0)), "Fornecedor"));
        assertEquals(Integer.valueOf(42), NexUtil.inteiro(reg("Fornecedor", Integer.valueOf(42)), "Fornecedor"));
        assertNull(NexUtil.inteiro(reg(), "Fornecedor"));
    }

    @Test
    void valor_absurdo_vira_zero_para_nao_estourar_a_coluna() {
        assertEquals(0.0, NexUtil.num(reg("Preco", Double.valueOf(1e12)), "Preco"), 0.001);
        assertEquals(0.0, NexUtil.num(reg("Preco", Double.valueOf(Double.NaN)), "Preco"), 0.001);
        assertEquals(25.0, NexUtil.num(reg("Preco", Double.valueOf(25.0)), "Preco"), 0.001);
    }

    @Test
    void nome_generico_nao_vira_cadastro() {
        assertTrue(NexUtil.generico("PADRAO"));
        assertTrue(NexUtil.generico(""));
        assertFalse(NexUtil.generico("ANALGESICOS"));
    }
}

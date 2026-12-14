package br.com.lcsistemas.syspdv.sql;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Convênio só vai para o dump quando foi migrado (achado da prova do HARDCLUB, 14/12/2026).
 */
class LcSchemaConvenioTest {

    /**
     * O caso dos ~70 sistemas que não migram convênio: a tabela fica vazia e NÃO pode sair,
     * senão o DROP TABLE do dump apaga os convênios que o cliente já tem no LC.
     */
    @Test
    void convenio_vazio_nao_vai_para_o_dump() {
        assertFalse(LcSchema.exportaSePreenchida(0, null));
        assertFalse(LcSchema.exportaSePreenchida(0, Collections.<String>emptySet()));
    }

    /** HOS e HARDCLUB: preencheram, e o .sql tem de levar — o receber aponta para eles. */
    @Test
    void convenio_preenchido_vai_para_o_dump() {
        assertTrue(LcSchema.exportaSePreenchida(39, null));
        assertTrue(LcSchema.exportaSePreenchida(39, new HashSet<String>(
            Arrays.asList("produto", "cliente", "receber"))));
    }

    @Test
    void com_selecao_sem_cliente_o_convenio_fica_fora() {
        assertFalse(LcSchema.exportaSePreenchida(39, new HashSet<String>(
            Arrays.asList("produto"))));
    }

    @Test
    void convenio_nunca_entra_na_lista_fixa() {
        assertFalse(LcSchema.TABLE_ORDER.contains("convenio"));
        assertFalse(LcSchema.TABLE_ORDER.contains("conveniocliente"));
        assertTrue(LcSchema.TABELAS_SE_PREENCHIDAS.contains("convenio"));
        assertTrue(LcSchema.TABELAS_SE_PREENCHIDAS.contains("conveniocliente"));
    }
}

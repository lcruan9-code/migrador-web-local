package br.com.lcsistemas.syspdv.extracao.step;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class StepExtracaoBaseTest {

    @Test
    void o_carimbo_diz_o_que_foi_feito_e_quando() {
        String c = StepExtracaoBase.carimbo();
        assertTrue(c.startsWith("Extracao de Tabelas: "), "veio: " + c);
        assertTrue(c.length() > "Extracao de Tabelas: ".length(), "sem a data");
    }

    @Test
    void nome_de_tabela_vem_sempre_com_crase_para_nao_colidir_com_palavra_reservada() {
        assertEquals("`lc`.`produto`", StepExtracaoBase.tabela("lc", "produto"));
    }
}

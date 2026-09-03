package br.com.lcsistemas.syspdv.unificador;

import br.com.lcsistemas.syspdv.config.RegistroSistemas;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RegistroLcSistemasTest {

    @Test
    void lcsistemas_e_uma_origem_mysqldump() {
        RegistroSistemas.Origem o = RegistroSistemas.origem("lcsistemas");

        assertEquals("mysqldump",   o.tipo);
        assertEquals("",            o.schema);
        assertEquals("lc_sistemas", o.database);
    }
}

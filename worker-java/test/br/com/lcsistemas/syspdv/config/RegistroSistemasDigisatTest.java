package br.com.lcsistemas.syspdv.config;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * DIGISAT chega de duas formas, e quem decide é o arquivo.
 *
 * <p>O cliente que tem o sistema inteiro manda o banco, restaurado em MySQL. O que só quer o
 * cadastro manda os dois relatórios que o Digisat exporta — "Lista de produtos" e "Lista de
 * produtos com tributos" —, que o portal junta pelo código e envia como {@code planilha.json}.
 *
 * <p>Sem a variante, esse JSON cairia no caminho do banco e o job morreria no restore com
 * "PLANILHA.JSON is not a valid database" — exatamente o que aconteceu com o MEU ERP Online
 * quando ele estava registrado só no portal.
 */
class RegistroSistemasDigisatTest {

    @Test
    void banco_continua_sendo_mysql() {
        assertEquals("mysql", RegistroSistemas.origem("digisat").tipo);
        assertEquals("digisat", RegistroSistemas.origem("digisat").database);
        assertEquals("mysql", RegistroSistemas.origem("digisat", "C:/jobs/dump.sql").tipo);
        // Compactado não decide nada: o que vale é o arquivo de dentro.
        assertEquals("mysql", RegistroSistemas.origem("digisat", "C:/jobs/tudo.zip").tipo);
    }

    @Test
    void planilha_do_portal_vira_origem_excel() {
        assertEquals("excel", RegistroSistemas.origem("digisat", "C:/jobs/42/planilha.json").tipo);
        assertEquals("excel", RegistroSistemas.origem("digisat", "C:/jobs/42/Lista de produtos.xlsx").tipo);
    }

    @Test
    void o_json_do_portal_e_planilha_para_qualquer_sistema() {
        assertEquals("excel", RegistroSistemas.familiaDoArquivo("planilha.json"));
        assertEquals("excel", RegistroSistemas.familiaDoArquivo("C:/jobs/9/PLANILHA.JSON"));
    }

    @Test
    void sistema_sem_variante_nao_muda_por_causa_do_arquivo() {
        // ARPA só existe em PostgreSQL: mandar outra extensão é erro do operador, e quem
        // reclama é a conexão — com mensagem melhor que um chute de tipo aqui.
        assertEquals("postgres", RegistroSistemas.origem("arpa", "C:/jobs/planilha.json").tipo);
    }
}

package br.com.lcsistemas.syspdv.mysqldump;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Em qual schema o dump caiu.
 *
 * <p>O container nasce com o banco do {@code RegistroSistemas} e o restore usa esse nome
 * como default — mas um dump com {@code USE `outro`} sobrepõe o default e leva as tabelas
 * para o banco dele. A migração conectava no banco vazio e morria no primeiro step com
 * "Table ... doesn't exist".
 *
 * <p>Aconteceu com o I9 em 30/10/2026: ele <b>batiza o banco com o CNPJ do cliente</b>
 * ({@code _51056008000100}), então nenhum nome fixo serviria.
 */
class SchemaDoDumpTest {

    @Test
    void o_schema_registrado_ganha_quando_tem_tabela() {
        // E' o caso do STI3, SYSON e dos outros dumps que ja' funcionavam: nada muda.
        Map<String, Integer> contagem = new LinkedHashMap<String, Integer>();
        contagem.put("sti3database", Integer.valueOf(42));
        assertEquals("sti3database",
                     GerenciadorMysqlDump.escolherSchema("sti3database", contagem));
    }

    @Test
    void quando_o_registrado_esta_vazio_vale_o_schema_que_o_dump_criou() {
        // O caso do I9: o container criou i9erp (vazio) e o dump levou tudo para o CNPJ.
        Map<String, Integer> contagem = new LinkedHashMap<String, Integer>();
        contagem.put("_51056008000100", Integer.valueOf(181));
        assertEquals("_51056008000100",
                     GerenciadorMysqlDump.escolherSchema("i9erp", contagem));
    }

    @Test
    void com_mais_de_um_schema_vale_o_que_tem_mais_tabela() {
        Map<String, Integer> contagem = new LinkedHashMap<String, Integer>();
        contagem.put("sakila", Integer.valueOf(3));
        contagem.put("_51056008000100", Integer.valueOf(181));
        assertEquals("_51056008000100",
                     GerenciadorMysqlDump.escolherSchema("i9erp", contagem));
    }

    @Test
    void sem_nada_para_escolher_fica_o_registrado() {
        // Restore que nao criou tabela nenhuma: quem reclama e' o step, com o nome certo.
        assertEquals("i9erp", GerenciadorMysqlDump.escolherSchema("i9erp", null));
        assertEquals("i9erp", GerenciadorMysqlDump.escolherSchema(
            "i9erp", new LinkedHashMap<String, Integer>()));

        Map<String, Integer> zerado = new LinkedHashMap<String, Integer>();
        zerado.put("outro", Integer.valueOf(0));
        assertEquals("i9erp", GerenciadorMysqlDump.escolherSchema("i9erp", zerado));
    }

    @Test
    void a_saida_do_mysql_em_modo_batch_e_lida_com_a_ordem_preservada() {
        String saida = "_51056008000100\t181\nsakila\t3\n";
        Map<String, Integer> contagem = GerenciadorMysqlDump.lerContagemDeTabelas(saida);
        assertEquals(2, contagem.size());
        assertEquals(Integer.valueOf(181), contagem.get("_51056008000100"));
        assertEquals(Integer.valueOf(3), contagem.get("sakila"));
        assertEquals("_51056008000100", contagem.keySet().iterator().next());
    }

    @Test
    void o_aviso_de_senha_do_cliente_mysql_nao_vira_contagem() {
        // O cliente mysql escreve "Using a password on the command line..." no mesmo stream.
        String saida = "mysql: [Warning] Using a password on the command line interface can be insecure.\n"
                     + "_51056008000100\t181\n";
        Map<String, Integer> contagem = GerenciadorMysqlDump.lerContagemDeTabelas(saida);
        assertEquals(1, contagem.size());
        assertTrue(contagem.containsKey("_51056008000100"));
    }
}

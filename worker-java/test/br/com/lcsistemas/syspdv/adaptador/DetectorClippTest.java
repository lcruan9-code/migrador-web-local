package br.com.lcsistemas.syspdv.adaptador;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Quem escolhe entre o Clipp legado e o Clip Pro é o <b>banco</b>, não o operador.
 *
 * <p>O portal mostra uma entrada só ("Clipp Store / Clip Pro") porque o arquivo se chama
 * {@code CLIPP.FDB} nos dois e as 9 tabelas que o legado lê são <b>subconjunto</b> das 15 do
 * Pro — não há como o operador saber qual é. O {@code DetectorClipp} consulta o catálogo do
 * Firebird e a {@code FabricaMigracao} segue com o motor certo.
 *
 * <p><b>O caso que este teste existe para travar.</b> Lista vazia tinha dois significados
 * opostos: "é o legado" e "não consegui ler o catálogo". Enquanto havia duas opções na tela
 * isso era simétrico. Com uma entrada só, confundir os dois faria toda falha de leitura cair
 * no motor legado — que não migra contas a receber, a pagar nem lotes, e <b>some com elas sem
 * erro nenhum</b>, porque nem procura por essas tabelas.
 *
 * <p>Medição que sustenta a entrada única (13/11/2026, 23 jobs reais nos logs do worker): as
 * 13 migrações concluídas rodaram {@code MigracaoClipPro}, e <b>nenhuma base de cliente era o
 * Clipp legado</b> — o detector nunca precisou trocar nesse sentido.
 */
class DetectorClippTest {

    private Connection c;

    @AfterEach
    void fechar() throws Exception {
        if (c != null) c.close();
    }

    private Connection abrir(String nome) throws Exception {
        Class.forName("org.h2.Driver");
        c = DriverManager.getConnection("jdbc:h2:mem:" + nome + ";DB_CLOSE_DELAY=-1", "sa", "");
        return c;
    }

    /** Monta um RDB$RELATIONS de mentira com as tabelas que o banco teria. */
    private void catalogoCom(String... tabelas) throws Exception {
        try (Statement s = c.createStatement()) {
            s.execute("CREATE TABLE \"RDB$RELATIONS\" "
                + "(\"RDB$RELATION_NAME\" VARCHAR(64), \"RDB$SYSTEM_FLAG\" INT)");
            for (String t : tabelas) {
                s.execute("INSERT INTO \"RDB$RELATIONS\" VALUES ('" + t + "', 0)");
            }
        }
    }

    @Test
    void banco_com_as_tabelas_do_pro_e_pro() throws Exception {
        abrir("clipppro");
        catalogoCom("TB_EST_PRODUTO", "TB_CONTA_RECEBER", "TB_CONTA_PAGAR", "TB_LOTE");

        DetectorClipp.Impressao imp = DetectorClipp.sondar(c);
        assertTrue(imp.catalogoLegivel, "o catálogo foi lido");
        assertTrue(imp.ehPro(), "tem as marcas do Pro");
        assertFalse(imp.ehLegado());
        assertTrue(imp.marcasPro.contains("TB_CONTA_RECEBER"),
                   "o log precisa dizer QUAIS marcas achou");
        assertEquals(3, imp.marcasPro.size(), "TB_EST_PRODUTO existe nos dois e não conta");
    }

    @Test
    void banco_sem_as_tabelas_do_pro_e_o_legado() throws Exception {
        abrir("clipplegado");
        catalogoCom("TB_CLIENTE", "TB_EST_PRODUTO", "TB_EST_GRUPO", "TB_FORNECEDOR");

        DetectorClipp.Impressao imp = DetectorClipp.sondar(c);
        assertTrue(imp.catalogoLegivel);
        assertTrue(imp.ehLegado(), "só as tabelas do subconjunto: é o Clipp legado");
        assertFalse(imp.ehPro());
    }

    /**
     * O caso perigoso: sem {@code RDB$RELATIONS} a consulta estoura, e isso <b>não</b> pode
     * ser lido como "é o legado".
     */
    @Test
    void catalogo_ilegivel_nao_vira_legado() throws Exception {
        abrir("clippsemcatalogo");   // nenhum RDB$RELATIONS: a query falha

        DetectorClipp.Impressao imp = DetectorClipp.sondar(c);
        assertFalse(imp.catalogoLegivel, "a leitura falhou e isso tem de aparecer");
        assertFalse(imp.ehLegado(), "cair no legado aqui sumiria com o financeiro de um banco Pro");
        assertFalse(imp.ehPro(), "e também não dá para afirmar que é Pro");
        assertTrue(imp.marcasPro.isEmpty());
    }

    @Test
    void conexao_nula_nao_afirma_nada() {
        DetectorClipp.Impressao imp = DetectorClipp.sondar(null);
        assertFalse(imp.catalogoLegivel);
        assertFalse(imp.ehLegado());
        assertFalse(imp.ehPro());
    }
}

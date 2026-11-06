package br.com.lcsistemas.syspdv.step;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * A mesma tabela de acentos, mas pelo <b>outro</b> caminho de produção.
 *
 * <p>O {@link AjusteGeralStep} limpa o texto de duas formas, conforme o modo da migração: em
 * memória, com {@code String.replace} (coberto pelo {@code AjusteGeralAcentoTest}), e em SQL,
 * com um {@code UPDATE ... REPLACE(campo, de, para)} por entrada da tabela. Testar só a
 * primeira deixaria metade dos clientes sem prova.
 *
 * <p>O risco concreto deste caminho é a <b>caixa</b>: as entradas minúsculas só funcionam se
 * o {@code REPLACE} do destino distinguir maiúscula de minúscula. Se não distinguisse,
 * {@code REPLACE(nome,'Ç','C')} também pegaria o {@code ç} e devolveria {@code C} maiúsculo —
 * {@code Ação} viraria {@code ACao} em vez de {@code Acao}. Este teste é quem garante que não.
 *
 * <p>O destino é H2 em modo MySQL, igual ao do worker.
 */
class AjusteGeralAcentoH2Test {

    private static Connection h2;

    @BeforeAll
    static void montarDestino() throws Exception {
        Class.forName("org.h2.Driver");
        h2 = DriverManager.getConnection(
            "jdbc:h2:mem:acentoajuste;MODE=MySQL;DATABASE_TO_LOWER=TRUE;"
            + "CASE_INSENSITIVE_IDENTIFIERS=TRUE;DB_CLOSE_DELAY=-1", "sa", "");
        try (Statement s = h2.createStatement()) {
            s.execute("CREATE SCHEMA IF NOT EXISTS lc_sistemas");
            s.execute("SET SCHEMA lc_sistemas");
            s.execute("CREATE TABLE texto (id INT PRIMARY KEY, nome VARCHAR(250))");
        }
    }

    @AfterAll
    static void fechar() throws Exception {
        if (h2 != null) h2.close();
    }

    /**
     * Chama o <b>método de produção</b> ({@link AjusteGeralStep#aplicarSubs}), não uma cópia
     * dele: uma reimplementação no teste passaria mesmo que o SQL de verdade estivesse
     * errado — que é exatamente o defeito que este teste existe para pegar.
     */
    private static String limparPorSql(String entrada) throws Exception {
        try (Statement s = h2.createStatement()) {
            s.execute("DELETE FROM lc_sistemas.texto");
            try (java.sql.PreparedStatement p = h2.prepareStatement(
                    "INSERT INTO lc_sistemas.texto(id, nome) VALUES (1, ?)")) {
                p.setString(1, entrada);
                p.executeUpdate();
            }
            new AjusteGeralStep().aplicarSubs(h2, "lc_sistemas.texto", "nome");
            try (ResultSet r = s.executeQuery("SELECT nome FROM lc_sistemas.texto WHERE id = 1")) {
                return r.next() ? r.getString(1) : null;
            }
        }
    }

    /**
     * <b>A trava que cobre a tabela inteira, entrada por entrada</b> — inclusive as que
     * forem acrescentadas depois.
     *
     * <p>Cada entrada é exercitada dentro de um texto e os dois caminhos de produção têm de
     * devolver a mesma coisa. É isto que garante que o {@code WHERE ... LIKE} do caminho SQL
     * (que existe para não reescrever a tabela inteira) nunca deixe uma troca de fora, e que
     * entrada com aspa ou com curinga continue funcionando.
     */
    @Test
    void cada_entrada_da_tabela_funciona_igual_nos_dois_caminhos() throws Exception {
        for (String[] sub : AjusteGeralStep.subsNaOrdemParaTeste()) {
            String texto = "INICIO" + sub[0] + "FIM";
            assertEquals(AjusteGeralStep.applyAllSubs(texto), limparPorSql(texto),
                "a entrada \"" + sub[0] + "\" se comporta diferente no SQL");
        }
    }

    /**
     * A entrada que remove a tag {@code <span>} tem uma aspa simples dentro. Sem escape ela
     * gerava SQL invalido e morria calada no {@code execIgnore} — era a segunda entrada morta
     * desta tabela.
     */
    @Test
    void entrada_com_aspa_simples_funciona() throws Exception {
        assertEquals("DIPIRONA 500MG",
            limparPorSql("<span id='product_description'>DIPIRONA 500MG"));
    }

    /**
     * <b>A trava da caixa.</b> Se o REPLACE do destino ignorasse maiúscula/minúscula, o
     * resultado aqui viria {@code ACao} — e o cadastro de todos os sistemas sairia com a
     * caixa embaralhada.
     */
    @Test
    void o_replace_do_destino_distingue_caixa() throws Exception {
        assertEquals("Acao", limparPorSql("Ação"));
        assertEquals("ACAO", limparPorSql("AÇÃO"));
        assertEquals("Jose", limparPorSql("José"));
        assertEquals("JOSE", limparPorSql("JOSÉ"));
    }

    /** O caminho SQL tem de dar o mesmo resultado que o caminho em memória. */
    @Test
    void os_dois_caminhos_concordam() throws Exception {
        String[] casos = {
            "ADOCYL ADOÇANTE DIETETIC 200ML",
            "DERMAGLÓS CRE CORPORAL 175G",
            "ÁGAR-ÁGAR FITOWAY C/60 CAPS",
            "Conceição de Matões",
            "SOLUÃ§Ã£o",
            "PARACETAMOL 500MG C/20 CP"
        };
        for (String caso : casos) {
            assertEquals(AjusteGeralStep.applyAllSubs(caso), limparPorSql(caso),
                "caminho SQL discorda do caminho em memoria para: " + caso);
        }
    }

    /** Nenhuma letra acentuada sobrevive também pelo SQL. */
    @Test
    void nenhuma_letra_acentuada_sobrevive_no_sql() throws Exception {
        String acentuadas =
            "ÀÁÂÃÇÉÊÍÑÓÔÕÚÜ"
          + "àáâãçéêíñóôõúü";
        String saida = limparPorSql(acentuadas);
        for (int i = 0; i < saida.length(); i++) {
            assertEquals(true, saida.charAt(i) < 128,
                "sobrou U+" + Integer.toHexString(saida.charAt(i)).toUpperCase()
                + " na saida do SQL: " + saida);
        }
    }
}

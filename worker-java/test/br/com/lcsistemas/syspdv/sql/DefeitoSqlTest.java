package br.com.lcsistemas.syspdv.sql;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * O classificador tem de separar o <b>defeito do nosso SQL</b> do <b>uso legítimo</b> do
 * {@code execIgnore} — e a prova é contra um H2 de verdade, não contra códigos de erro
 * copiados à mão.
 *
 * <p>Escrever os códigos numa constante e conferir a constante no teste provaria apenas que
 * sei copiar número. O que precisa ser verdade é que o H2, ao receber cada SQL, devolve o
 * código que o classificador espera — então cada caso abaixo <b>executa o SQL</b> e classifica
 * a exceção que o banco levantou.
 *
 * <p>Os dois primeiros casos são os defeitos que chegaram ao cliente em novembro de 2026:
 * {@code TIME(NOW())}, que deixou {@code ajusteestoque} e {@code estoque} vazias em todas as
 * migrações, e {@code CHAR(13,10)}, que matou o realocador de GTIN.
 */
class DefeitoSqlTest {

    private static Connection c;

    @BeforeAll
    static void abrir() throws Exception {
        Class.forName("org.h2.Driver");
        c = DriverManager.getConnection(
            "jdbc:h2:mem:defeitosql;MODE=MySQL;DATABASE_TO_UPPER=FALSE", "sa", "");
        c.createStatement().execute("CREATE TABLE t (id INT, nome VARCHAR(20))");
    }

    @AfterAll
    static void fechar() throws Exception {
        if (c != null) c.close();
    }

    @BeforeEach
    void zerar() { DefeitoSql.limpar(); }

    /** Roda o SQL e devolve a exceção que o banco levantou (falha se não levantar nenhuma). */
    private static SQLException erroDe(String sql) {
        try (Statement s = c.createStatement()) {
            s.execute(sql);
        } catch (SQLException e) {
            return e;
        } catch (Exception e) {
            fail("erro inesperado: " + e);
        }
        fail("esperava que o H2 recusasse: " + sql);
        return null;
    }

    /* ── O que É defeito nosso ────────────────────────────────────────────── */

    @Test
    void funcaoInexistenteEhDefeito() {
        // O caso real: TIME não existe no H2, e o INSERT da ajusteestoque morria aqui.
        assertTrue(DefeitoSql.ehDefeito(erroDe("SELECT TIME(NOW()) FROM t")),
            "funcao inexistente tem de ser tratada como defeito");
    }

    @Test
    void erroDeSintaxeEhDefeito() {
        // O caso real: CHAR com dois argumentos é MySQL; no H2 é erro de sintaxe.
        assertTrue(DefeitoSql.ehDefeito(erroDe("SELECT CHAR(13,10) FROM t")),
            "erro de sintaxe tem de ser tratado como defeito");
    }

    @Test
    void tipoDesconhecidoEhDefeito() {
        assertTrue(DefeitoSql.ehDefeito(erroDe("SELECT CAST('1' AS UNSIGNED)")),
            "tipo de dado que o destino nao conhece tem de ser tratado como defeito");
    }

    /* ── O que NÃO é: o uso legítimo do execIgnore ────────────────────────── */

    @Test
    void colunaQueJaExisteNaoEhDefeito() {
        // O worker tenta o ALTER e segue se já estiver feito. É para isso que o execIgnore serve.
        assertFalse(DefeitoSql.ehDefeito(erroDe("ALTER TABLE t ADD COLUMN nome VARCHAR(20)")),
            "coluna duplicada e' uso legitimo do execIgnore, nao defeito");
    }

    @Test
    void tabelaQueNaoExisteNaoEhDefeito() {
        assertFalse(DefeitoSql.ehDefeito(erroDe("DELETE FROM tabela_que_nao_existe")),
            "tabela ausente e' uso legitimo do execIgnore, nao defeito");
    }

    @Test
    void colunaQueNaoExisteNaoEhDefeito() {
        assertFalse(DefeitoSql.ehDefeito(erroDe("UPDATE t SET nao_existe = 1")),
            "coluna ausente e' uso legitimo do execIgnore, nao defeito");
    }

    /* ── Contagem e resumo ────────────────────────────────────────────────── */

    @Test
    void soODefeitoEntraNaContagem() {
        DefeitoSql.registrar(erroDe("SELECT TIME(NOW()) FROM t"), "PassoX", "d", "sql");
        DefeitoSql.registrar(erroDe("DELETE FROM tabela_que_nao_existe"), "PassoX", "d", "sql");
        assertEquals(1, DefeitoSql.total("PassoX"),
            "so' o defeito conta; o uso legitimo nao pode inflar o numero");
    }

    @Test
    void oResumoZeraOContadorDoStep() {
        DefeitoSql.registrar(erroDe("SELECT CHAR(13,10) FROM t"), "PassoY", "d", "sql");
        assertEquals(1, DefeitoSql.total("PassoY"));
        DefeitoSql.resumir("PassoY");
        assertEquals(0, DefeitoSql.total("PassoY"),
            "depois de publicar o resumo, o step nao pode continuar contando o mesmo defeito");
    }

    @Test
    void stepSemDefeitoNaoDizNada() {
        assertEquals(0, DefeitoSql.total("PassoLimpo"));
        DefeitoSql.resumir("PassoLimpo");   // não pode explodir nem registrar nada
        assertEquals(0, DefeitoSql.total("PassoLimpo"));
    }

    @Test
    void excecaoNulaNaoQuebra() {
        assertFalse(DefeitoSql.ehDefeito(null));
    }
}

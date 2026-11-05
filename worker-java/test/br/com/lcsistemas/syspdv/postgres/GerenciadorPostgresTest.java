package br.com.lcsistemas.syspdv.postgres;

import org.junit.jupiter.api.Test;

import java.net.ServerSocket;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A subida da instância Postgres — o caminho que o SUPERNET quebrou em produção no dia em que
 * foi publicado (05/11/2026).
 *
 * <p>O container subiu certo e a migração morreu assim mesmo: a sonda de prontidão chamava
 * {@code pg_isready}, que <b>só existe a partir do PostgreSQL 9.3</b>. O backup do cliente era
 * 9.1.14. Medido no container {@code postgres:9.1}:
 * <pre>
 *   $ docker exec c pg_isready -U postgres
 *   Error: pg_wrapper: pg_isready was not found in /usr/lib/postgresql/9.1/bin   (exit 1)
 *   $ docker exec c psql -U postgres -c "SELECT 1"                               (exit 0, 12s)
 * </pre>
 * O servidor estava de pé em 12 segundos; o worker gastou os 120 s do timeout perguntando por
 * um binário ausente e reportou "servidor não ficou pronto a tempo".
 */
class GerenciadorPostgresTest {

    /**
     * A trava que fecha o buraco: a sonda é JDBC puro, sem Docker e sem binário do container.
     * Porta fechada tem que devolver erro — e devolver <b>rápido</b>, senão cada tentativa
     * comeria o timeout inteiro e a espera viraria uma tentativa só.
     */
    @Test
    void a_sonda_responde_sozinha_em_porta_fechada() {
        int porta = portaProvavelmenteFechada();
        long t0 = System.currentTimeMillis();
        String erro = GerenciadorPostgres.sondar("127.0.0.1", porta, "migrador");
        long gasto = System.currentTimeMillis() - t0;

        assertNotNull(erro, "porta fechada nao pode ser reportada como servidor pronto");
        assertTrue(gasto < 15000, "a sonda demorou " + gasto + "ms — connectTimeout nao pegou");
    }

    /**
     * O driver tem que estar no classpath. Se sumir do {@code lib/}, a sonda nunca passa e
     * <b>toda</b> migração PostgreSQL morre na subida — não só a do cliente da vez.
     */
    @Test
    void o_driver_postgres_existe_no_classpath() throws Exception {
        assertNotNull(Class.forName("org.postgresql.Driver"));
    }

    /**
     * O mapeamento que levou a produção até o 9.1: versão 9.x usa {@code major.minor} na tag,
     * 10+ usa só o major. É esta linha que escolhe a imagem baixada.
     */
    @Test
    void a_versao_do_backup_do_cliente_vira_a_tag_da_imagem() {
        assertEquals("9.1", DetectorPostgres.imagemTag("9.1.14"), "backup real do SUPERNET");
        assertEquals("9.6", DetectorPostgres.imagemTag("9.6.6"));
        assertEquals("13", DetectorPostgres.imagemTag("13.21"));
    }

    /** Pega uma porta do sistema e devolve logo em seguida — fica livre na prática. */
    private static int portaProvavelmenteFechada() {
        try (ServerSocket s = new ServerSocket(0)) {
            return s.getLocalPort();
        } catch (Exception e) {
            return 65123;
        }
    }
}

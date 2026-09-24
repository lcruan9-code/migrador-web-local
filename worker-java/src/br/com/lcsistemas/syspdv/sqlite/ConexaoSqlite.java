package br.com.lcsistemas.syspdv.sqlite;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.logging.Logger;

/**
 * Abre um banco <b>SQLite</b> de origem — o arquivo enviado pelo operador é o banco inteiro.
 *
 * <p>Diferente de todos os outros tipos de origem, aqui não há servidor para subir, container
 * para preparar nem backup para restaurar: o driver lê o arquivo no disco. A conexão é aberta
 * em modo <b>somente leitura</b>, que é a regra da casa para origem — e também a garantia de
 * que o arquivo do cliente volta byte a byte igual ao que chegou.
 *
 * <p>Usado pelo NAVI Vendas / PDV+ ({@code navi_db.db}).
 */
public final class ConexaoSqlite {

    private static final Logger LOG = Logger.getLogger(ConexaoSqlite.class.getName());

    /** Recebe as mensagens de progresso da engine. */
    public interface Log { void log(String msg); }

    private ConexaoSqlite() { }

    /** Abre o arquivo como banco SQLite (somente leitura). */
    public static Connection conectar(String arquivo, Log log) throws SQLException {
        if (arquivo == null || arquivo.trim().isEmpty()) {
            throw new SQLException("Nenhum arquivo de origem informado para o SQLite.");
        }
        File f = new File(arquivo);
        if (!f.isFile()) {
            throw new SQLException("Arquivo SQLite não encontrado: " + arquivo);
        }
        try {
            Class.forName("org.sqlite.JDBC");
        } catch (ClassNotFoundException e) {
            LOG.warning("Driver SQLite (org.sqlite.JDBC) não encontrado no classpath!");
            throw new SQLException("Driver SQLite (sqlite-jdbc) ausente no worker.", e);
        }

        String url = "jdbc:sqlite:" + f.getAbsolutePath();
        java.util.Properties props = new java.util.Properties();
        props.setProperty("open_mode", "1");   // SQLITE_OPEN_READONLY
        Connection c = DriverManager.getConnection(url, props);
        if (log != null) {
            log("      Origem OK: " + url + " (somente leitura, " + f.length() / 1024 / 1024 + " MB)", log);
        }
        return c;
    }

    private static void log(String msg, Log log) { log.log(msg); }
}

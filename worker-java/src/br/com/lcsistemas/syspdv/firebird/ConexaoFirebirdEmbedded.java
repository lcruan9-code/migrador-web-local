package br.com.lcsistemas.syspdv.firebird;

import br.com.lcsistemas.syspdv.config.MigracaoConfig;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.util.logging.Logger;

/**
 * Abre o .FDB pelo engine <b>embedded</b> do Firebird — sem servidor e sem login.
 *
 * <p><b>Por que existe.</b> As instalações do Firebird 4 e 5 que o worker carrega em
 * {@code FIREBIRD/} vêm do pacote oficial, e nesse pacote o banco de segurança
 * ({@code security4.fdb} / {@code security5.fdb}) <b>não tem o SYSDBA definido</b> — quem
 * instala é que cria a senha. Então, para um banco ODS 13.x, o worker subia o servidor certo,
 * conectava e levava {@code "Your user name and password are not defined"} (SQLState 28000):
 * o banco do cliente estava perfeito, mas a migração parava antes do primeiro step.
 *
 * <p>O engine embedded abre o arquivo localmente, como o dono, e <b>dispensa autenticação</b>
 * (confiança local) — o mesmo caminho que o GFIL já usava para fugir do cadeado de role. Não
 * escreve nada no .fdb do cliente e não depende de senha nenhuma.
 *
 * <p>Usado como <b>plano B</b>: o caminho normal continua sendo o servidor.
 */
public final class ConexaoFirebirdEmbedded {

    private static final Logger LOG = Logger.getLogger(ConexaoFirebirdEmbedded.class.getName());

    /** Embedded ignora a senha; o usuário entra só como identidade. */
    private static final String USUARIO = "SYSDBA";
    private static final String SENHA_PLACEHOLDER = "x";

    private ConexaoFirebirdEmbedded() { }

    /**
     * true quando o erro é "usuário/senha não definidos" no banco de segurança do servidor —
     * o caso em que vale a pena tentar o embedded.
     */
    public static boolean ehLoginNaoDefinido(String mensagem) {
        if (mensagem == null) return false;
        String m = mensagem.toLowerCase();
        return m.contains("335544472")
            || m.contains("user name and password are not defined")
            || m.contains("nome de usu");
    }

    /**
     * Conecta ao {@code config.fbArquivo} pelo engine embedded compatível com o ODS do arquivo.
     *
     * @throws Exception se a lib nativa não estiver disponível ou o banco não abrir.
     */
    public static Connection conectar(MigracaoConfig config, GerenciadorFirebird.LogCallback log)
            throws Exception {

        File pastaFirebird = new File(config.getPastaFirebird());
        File fdb = new File(config.getFbArquivo());

        File engine = EngineEmbedded.escolherPasta(pastaFirebird, fdb, new java.util.function.Consumer<String>() {
            public void accept(String m) { if (log != null) log.log(m); }
        });
        File nativo = EngineEmbedded.dirNativo(engine);
        EngineEmbedded.validarArquitetura(nativo);
        prependPath("jna.library.path", nativo.getAbsolutePath());

        Class.forName("org.firebirdsql.jdbc.FBDriver");
        String caminho = fdb.getAbsolutePath().replace('\\', '/');
        String url = "jdbc:firebirdsql:embedded:" + caminho + "?charSet=Cp1252";

        if (log != null) {
            log.log("[Firebird] Abrindo o banco pelo engine EMBEDDED (sem servidor, sem login): " + url);
        }
        LOG.info("[ConexaoFirebirdEmbedded] " + url);
        return DriverManager.getConnection(url, USUARIO, SENHA_PLACEHOLDER);
    }

    /** Prepende um diretório a uma system property de path (sem duplicar). */
    private static void prependPath(String prop, String dir) {
        String prev = System.getProperty(prop, "");
        if (prev.isEmpty()) { System.setProperty(prop, dir); return; }
        if (!prev.contains(dir)) System.setProperty(prop, dir + File.pathSeparator + prev);
    }
}

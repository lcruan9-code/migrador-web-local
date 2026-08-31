package br.com.lcsistemas.syspdv.gfil;

import br.com.lcsistemas.syspdv.config.MigracaoConfig;
import br.com.lcsistemas.syspdv.firebird.EngineEmbedded;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.util.function.Consumer;
import java.util.logging.Logger;

/**
 * Conexão NATIVA e não-destrutiva ao banco GFIL travado, 100% dentro do worker (sem GUI,
 * sem ferramenta externa, sem servidor Firebird, sem senha do fornecedor) — e cross-platform
 * (mesmo código roda no Linux, trocando fbclient.dll por libfbclient.so).
 *
 * <p><b>Como o cadeado funciona</b> (investigado): o banco tem um <i>role</i> {@code SYSDBA}
 * que colide com o login SYSDBA (erro 28000) e um <i>trigger</i> anti-violação
 * {@code GET_DADOS_DIV} que dispara para usuários que não sejam o dono. Conectar como SYSDBA
 * (mesmo após DROP ROLE) cai na armadilha. <b>Solução:</b> o engine <b>embedded</b> do Firebird
 * acessa o arquivo localmente como o <b>DONO</b> ({@code GFILMASTER}, nome público em MON$OWNER)
 * e <b>dispensa senha</b> (confiança local). Como dono, lê tudo e o trigger não dispara.
 * Nada é modificado no .fdb (o GFIL do cliente continua funcionando).
 */
public class GfilConexao {

    private static final Logger LOG = Logger.getLogger(GfilConexao.class.getName());
    /** Dono padrão dos bancos GFIL (MON$OWNER). Não é senha — é a identidade pública do owner. */
    private static final String OWNER = "GFILMASTER";

    public Connection conectarEmbedded(MigracaoConfig config, Consumer<String> log) throws Exception {
        File engine = EngineEmbedded.escolherPasta(
            new File(config.getPastaFirebird()), new File(config.getFbArquivo()), log);
        File nativo = EngineEmbedded.dirNativo(engine);
        File fbclientWin = new File(nativo, "fbclient.dll");
        File fbclientLin = new File(nativo, "libfbclient.so");
        if (!fbclientWin.isFile() && !fbclientLin.isFile()) {
            throw new IllegalStateException("Biblioteca nativa do Firebird nao encontrada em "
                + nativo + " (esperado fbclient.dll no Windows ou libfbclient.so no Linux).");
        }
        EngineEmbedded.validarArquitetura(nativo);

        // jna.library.path -> onde o JNA acha o fbclient (a lib ALVO). NAO mexer em
        // jna.boot.library.path (e o jnidispatch do proprio JNA, auto-extraido do jar).
        // O fbclient acha engine+firebird.conf na propria pasta dele.
        prependPath("jna.library.path", nativo.getAbsolutePath());

        Class.forName("org.firebirdsql.jdbc.FBDriver");

        String fdb = new File(config.getFbArquivo()).getAbsolutePath().replace('\\', '/');
        String url = "jdbc:firebirdsql:embedded:" + fdb + "?charSet=Cp1252";
        log.accept("[GFIL] Acesso embedded como dono (" + OWNER + ") — não-destrutivo, sem servidor/GUI.");
        log.accept("[GFIL] URL: " + url);

        try {
            // Embedded ignora a senha (confiança local); enviamos um placeholder.
            Connection c = DriverManager.getConnection(url, OWNER, "x");
            log.accept("[GFIL] Conectado ao banco GFIL via engine embedded.");
            return c;
        } catch (UnsatisfiedLinkError le) {
            throw new IllegalStateException("Falha ao carregar a lib nativa do Firebird (JNA). "
                + "Confirme fbclient + plugins em " + nativo + " e o JNA no classpath. Detalhe: " + le.getMessage(), le);
        }
    }

    /** Prepende um diretório a uma system property de path (sem duplicar separadores). */
    private static void prependPath(String prop, String dir) {
        String prev = System.getProperty(prop, "");
        if (prev.isEmpty()) { System.setProperty(prop, dir); return; }
        if (!prev.contains(dir)) System.setProperty(prop, dir + File.pathSeparator + prev);
    }
}

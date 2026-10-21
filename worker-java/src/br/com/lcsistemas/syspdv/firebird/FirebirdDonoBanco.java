package br.com.lcsistemas.syspdv.firebird;

import br.com.lcsistemas.syspdv.config.MigracaoConfig;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

/**
 * Entra num banco Firebird que <b>tranca o SYSDBA</b>.
 *
 * <p>O truque do fabricante é um {@code ROLE} chamado SYSDBA. O Firebird recusa qualquer login
 * cujo nome seja igual ao de um role, e devolve o 28000:
 *
 * <pre>Your login SYSDBA is same as one of the SQL role name.</pre>
 *
 * <p>Não dá para apagar o role (apagar exige entrar) nem para adivinhar a senha do fabricante.
 * O que resta é a outra porta: <b>o dono do banco tem os mesmos poderes do SYSDBA</b>, e o nome
 * dele não é segredo — está em {@code RDB$RELATIONS.RDB$OWNER_NAME}, que qualquer usuário
 * autenticado lê, porque tabela de sistema é pública.
 *
 * <p>Daí o caminho, em três passos, todos contra o <b>servidor Firebird do próprio worker</b>
 * (o {@code security2.fdb} do pacote, nunca o do cliente):
 *
 * <ol>
 *   <li>cadastra um usuário descartável e entra com ele — o nome não colide com role nenhum;</li>
 *   <li>lê o dono em {@code RDB$RELATIONS};</li>
 *   <li>cadastra o dono com uma senha nossa e reconecta como ele.</li>
 * </ol>
 *
 * <p>O arquivo {@code .fdb} do cliente <b>não é tocado</b>: o que muda é o cadastro de usuários
 * do nosso servidor, que é descartável e vive dentro da pasta do worker.
 *
 * <p>Medido no TEK Sistemas (out/2026, ODS 11.0): dono {@code D84$Y5}, nome ofuscado de
 * propósito, impossível de chutar. Mesmo cadeado do SYMAC. O GFIL tem este <i>e mais</i> um
 * gatilho anti-violação, por isso continua no caminho próprio ({@code GfilConexao}).
 */
public final class FirebirdDonoBanco {

    private static final Logger LOG = Logger.getLogger(FirebirdDonoBanco.class.getName());

    /** Usuário descartável, só para ler o nome do dono. Não existe no banco do cliente. */
    private static final String SONDA = "LCSONDA";
    /** Senha dos usuários que criamos no NOSSO security2.fdb. Não é segredo de ninguém. */
    private static final String SENHA = "lcmigra";
    private static final long TIMEOUT_GSEC_S = 30;

    private FirebirdDonoBanco() { }

    /** O 28000 de colisão entre o login e um role — o cadeado, e só ele. */
    public static boolean ehColisaoDeRole(SQLException e) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            String m = t.getMessage();
            if (m == null) continue;
            String s = m.toLowerCase();
            if (s.contains("same as one of the sql role")) return true;
        }
        return false;
    }

    /**
     * Abre o banco como o dono, depois que o SYSDBA foi recusado.
     *
     * @param original o erro do SYSDBA, relançado com explicação se este caminho também falhar
     */
    public static Connection conectar(MigracaoConfig config, SQLException original)
            throws SQLException {
        // A pasta da VERSAO que esta' no ar, nao a FIREBIRD/ inteira: o security2.fdb que
        // interessa e' o do servidor que esta' atendendo.
        File engine = pastaDoServidorNoAr(config);
        if (engine == null) {
            throw naoDeu(original, "não sei qual instalação do Firebird está no ar");
        }
        File gsec = executavel(engine, "gsec");
        if (gsec == null) {
            throw naoDeu(original, "o gsec não foi encontrado em " + new File(engine, "bin"));
        }

        LOG.info("[Firebird] Banco com ROLE SYSDBA (login do SYSDBA recusado). "
               + "Entrando como o dono do banco.");

        if (!cadastrar(gsec, config, engine, SONDA)) {
            throw naoDeu(original, "não consegui cadastrar o usuário de sondagem no"
                + " security2.fdb do worker");
        }

        String dono;
        Connection sonda = null;
        try {
            sonda = DriverManager.getConnection(config.buildUrlFirebird(), SONDA, SENHA);
            dono = lerDono(sonda);
        } catch (SQLException e) {
            throw naoDeu(original, "não consegui entrar nem com o usuário de sondagem: "
                + e.getMessage());
        } finally {
            fechar(sonda);
        }

        if (dono == null || dono.isEmpty()) {
            throw naoDeu(original, "não achei o dono do banco em RDB$RELATIONS");
        }
        if ("SYSDBA".equalsIgnoreCase(dono)) {
            // Dono SYSDBA + role SYSDBA = o banco se trancou para sempre; não há porta.
            throw naoDeu(original, "o dono do banco é o próprio SYSDBA, que o role bloqueia");
        }

        LOG.info("[Firebird] Dono do banco: " + dono + ". Reconectando com esse nome.");
        if (!cadastrar(gsec, config, engine, dono)) {
            throw naoDeu(original, "não consegui cadastrar o dono '" + dono + "' no"
                + " security2.fdb do worker");
        }
        try {
            Connection c = DriverManager.getConnection(config.buildUrlFirebird(), dono, SENHA);
            LOG.info("[Firebird] Conectado como o dono (" + dono + ").");
            return c;
        } catch (SQLException e) {
            throw naoDeu(original, "entrei no cadastro mas o banco recusou o dono '" + dono
                + "': " + e.getMessage());
        }
    }

    /**
     * O dono do banco: o {@code RDB$OWNER_NAME} que mais se repete entre as tabelas do usuário.
     *
     * <p>É contado, e não lido da primeira linha, porque uma tabela avulsa criada depois por
     * outro usuário apontaria para o dono errado.
     */
    static String lerDono(Connection fb) throws SQLException {
        Map<String, Integer> votos = new LinkedHashMap<String, Integer>();
        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT RDB$OWNER_NAME FROM RDB$RELATIONS "
                + "WHERE RDB$SYSTEM_FLAG = 0 AND RDB$VIEW_BLR IS NULL");
            while (rs.next()) {
                String nome = rs.getString(1);
                if (nome == null) continue;
                nome = nome.trim();
                if (nome.isEmpty()) continue;
                Integer n = votos.get(nome);
                votos.put(nome, Integer.valueOf(n == null ? 1 : n.intValue() + 1));
            }
        } finally {
            fecharQuieto(rs); fecharQuieto(st);
        }
        String melhor = null;
        int maior = 0;
        for (Map.Entry<String, Integer> e : votos.entrySet()) {
            if (e.getValue().intValue() > maior) { maior = e.getValue().intValue(); melhor = e.getKey(); }
        }
        return melhor;
    }

    /**
     * Cadastra (ou troca a senha de) um usuário no {@code security2.fdb} do worker.
     *
     * <p>O {@code -add} falha quando o usuário já existe, e aí o {@code -modify} resolve. Os
     * dois rodam por {@code ProcessBuilder}, sem shell — nome com {@code $} passa inteiro.
     */
    private static boolean cadastrar(File gsec, MigracaoConfig config, File engine, String usuario) {
        File seguranca = new File(engine, "security2.fdb");
        String alvo = config.getFbHost() + "/" + config.getFbPorta() + ":"
                    + seguranca.getAbsolutePath();
        if (rodar(gsec, alvo, "-add", usuario)) return true;
        return rodar(gsec, alvo, "-modify", usuario);
    }

    private static boolean rodar(File gsec, String alvo, String acao, String usuario) {
        try {
            ProcessBuilder pb = new ProcessBuilder(gsec.getAbsolutePath(),
                "-user", "SYSDBA", "-password", "masterkey",
                "-database", alvo, acao, usuario, "-pw", SENHA);
            pb.redirectErrorStream(true);
            Process p = pb.start();
            StringBuilder saida = new StringBuilder();
            BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream()));
            try {
                String linha;
                while ((linha = r.readLine()) != null) saida.append(linha).append(' ');
            } finally {
                r.close();
            }
            if (!p.waitFor(TIMEOUT_GSEC_S, TimeUnit.SECONDS)) { p.destroyForcibly(); return false; }
            if (p.exitValue() != 0) {
                LOG.fine("[Firebird] gsec " + acao + " " + usuario + ": " + saida.toString().trim());
                return false;
            }
            return true;
        } catch (Exception e) {
            LOG.fine("[Firebird] gsec " + acao + " falhou: " + e.getMessage());
            return false;
        }
    }

    /**
     * A pasta da instalação Firebird que está atendendo.
     *
     * <p>Normalmente é a que o {@link GerenciadorFirebird} subiu. Quando o servidor já estava
     * no ar antes do worker (o manager não inicia nada nesse caso), sobra procurar na
     * {@code FIREBIRD/} a única subpasta que tem {@code security2.fdb} e {@code gsec} —
     * o ODS 11 que traz este cadeado só abre no 2.5.
     */
    private static File pastaDoServidorNoAr(MigracaoConfig config) {
        FirebirdInstalacao ativa = GerenciadorFirebird.getInstalacaoAtiva();
        if (ativa != null && ativa.getRaizDir() != null) return ativa.getRaizDir();

        File pastaFb = GerenciadorFirebird.resolverPasta(config);
        if (pastaFb == null) return null;
        if (new File(pastaFb, "security2.fdb").isFile()) return pastaFb;
        File[] subs = pastaFb.listFiles();
        if (subs == null) return null;
        for (File sub : subs) {
            if (sub.isDirectory() && new File(sub, "security2.fdb").isFile()
                    && executavel(sub, "gsec") != null) {
                return sub;
            }
        }
        return null;
    }

    /** O executável dentro de {@code bin/}, com ou sem {@code .exe}. */
    private static File executavel(File engine, String nome) {
        File bin = new File(engine, "bin");
        File win = new File(bin, nome + ".exe");
        if (win.isFile()) return win;
        File nix = new File(bin, nome);
        return nix.isFile() ? nix : null;
    }

    /** Relança o erro do SYSDBA explicando por onde a saída foi tentada e onde parou. */
    private static SQLException naoDeu(SQLException original, String motivo) {
        SQLException e = new SQLException(
            "O banco tem um ROLE chamado SYSDBA, que bloqueia o login SYSDBA. Tentei entrar"
            + " como o dono do banco e não deu: " + motivo + ".", original.getSQLState());
        e.initCause(original);
        return e;
    }

    private static void fechar(Connection c) {
        if (c != null) { try { c.close(); } catch (SQLException e) { /* fim */ } }
    }

    private static void fecharQuieto(AutoCloseable c) {
        if (c != null) { try { c.close(); } catch (Exception e) { /* fim */ } }
    }
}

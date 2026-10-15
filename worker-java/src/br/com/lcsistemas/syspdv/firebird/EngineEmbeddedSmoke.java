package br.com.lcsistemas.syspdv.firebird;

import br.com.lcsistemas.syspdv.config.MigracaoConfig;
import br.com.lcsistemas.syspdv.gfil.GfilConexao;

import java.io.File;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;

/**
 * Smoke da escolha de engine embedded por ODS.
 *
 * <p>Uso: {@code java -cp "bin;lib/*" br.com.lcsistemas.syspdv.firebird.EngineEmbeddedSmoke [arquivo.fdb]}
 *
 * <p>Sem argumento roda só as verificações do <i>bundle</i> (arquitetura das DLLs e layout das
 * pastas) — é a barreira que impede voltar a empacotar um Firebird de 32 bits, que carrega mas
 * falha na JVM x64 com o críptico "%1 não é um aplicativo Win32 válido".
 * Com um {@code .fdb} real, valida também a leitura do ODS e a conexão embedded de verdade.
 */
public class EngineEmbeddedSmoke {

    private static int falhas = 0;

    public static void main(String[] args) throws Exception {
        File fbDir = new File("FIREBIRD");
        if (!fbDir.isDirectory()) {
            System.out.println("Rode a partir da pasta worker-java (FIREBIRD/ não encontrada).");
            System.exit(1);
        }

        System.out.println("=== bundle FIREBIRD/ ===");
        File[] engines = fbDir.listFiles(File::isDirectory);
        check(engines != null && engines.length > 0, "pastas de engine encontradas");
        for (File e : engines != null ? engines : new File[0]) {
            // O Firebird 1.5 so' existe em 32 bits — aquela linha terminou antes do x64 virar
            // padrao. Ele entrou no bundle para abrir ODS 10 (TOTAL CONTROL) pelo SERVIDOR,
            // que e' processo separado e conversa por TCP com o driver Java puro: a
            // arquitetura da JVM nao entra na conta. So' o acesso EMBEDDED carregaria a DLL
            // dentro da JVM, e para ODS 10 esse caminho nao existe em 64 bits.
            if (e.getName().contains("Firebird-1.5")) {
                System.out.println("  --   " + e.getName()
                    + " — 32 bits de proposito: serve o servidor, nao o embedded.");
                continue;
            }
            File nativo = EngineEmbedded.dirNativo(e);
            try {
                EngineEmbedded.validarArquitetura(nativo);
                check(true, e.getName() + " — arquitetura compatível com a JVM (" + nativo.getName() + ")");
            } catch (IllegalStateException ex) {
                check(false, e.getName() + " — " + ex.getMessage());
            }
        }

        if (args.length == 0) {
            fim();
            return;
        }

        File fdb = new File(args[0]);
        check(fdb.isFile(), "arquivo de teste existe: " + fdb);
        if (!fdb.isFile()) { fim(); return; }

        System.out.println("=== ODS de " + fdb.getName() + " ===");
        int major = EngineEmbedded.lerOdsMajor(fdb);
        int minor = EngineEmbedded.lerOdsMinorViaGstat(new File(fbDir, "Firebird-5.0.4.manual"), fdb);
        System.out.println("  ODS lido: " + major + "." + (minor < 0 ? "?" : minor));
        check(major > 0, "major lido do header");
        check(minor >= 0, "minor lido via gstat");

        File escolhida = EngineEmbedded.escolherPasta(fbDir, fdb, m -> System.out.println("  " + m));
        String esperado = (major == 13 && minor >= 1) ? "Firebird-5.0.4.manual"
                        : (major == 13)               ? "Firebird-4.0.6.manual"
                        : (major == 12)               ? "Firebird-3.0.14.manual"
                                                      : "Firebird-2.5.9.manual";
        check(escolhida.getName().equals(esperado), "engine escolhido = " + esperado);

        System.out.println("=== conexão embedded real ===");
        MigracaoConfig cfg = new MigracaoConfig();
        cfg.setPastaFirebird(fbDir.getAbsolutePath());
        cfg.setFbArquivo(fdb.getAbsolutePath());
        try (Connection c = new GfilConexao().conectarEmbedded(cfg, m -> System.out.println("  " + m));
             Statement st = c.createStatement();
             ResultSet r = st.executeQuery(
                 "SELECT MON$OWNER, MON$ODS_MAJOR, MON$ODS_MINOR FROM MON$DATABASE")) {
            check(r.next(), "MON$DATABASE respondeu");
            System.out.println("  owner=" + r.getString(1).trim()
                + " ods=" + r.getInt(2) + "." + r.getInt(3));
            check(r.getInt(2) == major, "ODS major do engine bate com o header");
            if (minor >= 0) check(r.getInt(3) == minor, "ODS minor do engine bate com o gstat");
        }
        fim();
    }

    private static void check(boolean ok, String msg) {
        System.out.println((ok ? "  ok   " : "  FALHA ") + msg);
        if (!ok) falhas++;
    }

    private static void fim() {
        System.out.println(falhas == 0 ? "\nSMOKE OK\n" : "\nSMOKE FALHOU: " + falhas + " problema(s).\n");
        System.exit(falhas == 0 ? 0 : 1);
    }
}

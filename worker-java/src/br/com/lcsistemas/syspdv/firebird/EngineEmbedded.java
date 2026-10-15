package br.com.lcsistemas.syspdv.firebird;

import java.io.File;
import java.io.InputStream;
import java.io.RandomAccessFile;
import java.nio.charset.Charset;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Escolhe qual engine <b>embedded</b> do Firebird (pasta dentro de {@code FIREBIRD/}) abre um
 * arquivo {@code .fdb}, com base no ODS (On-Disk Structure) do próprio arquivo.
 *
 * <p><b>Por que decidir ANTES de conectar:</b> o Jaybird carrega o {@code fbclient.dll} via JNA,
 * que faz cache por <i>nome</i> de biblioteca. Depois que um {@code fbclient} é carregado no
 * processo, apontar {@code jna.library.path} para outra pasta não troca a DLL — ou seja, não
 * existe "tentar e repetir com outra versão". A escolha precisa estar certa na primeira vez.
 *
 * <p><b>Como o ODS é lido:</b> o <i>major</i> vem direto do header do arquivo (bytes 18-19,
 * little-endian, com o flag {@code 0x8000} do Firebird). O <i>minor</i> — que separa
 * ODS 13.0 (Firebird 4) de ODS 13.1 (Firebird 5) — não fica em posição estável no header,
 * então é lido chamando o {@code gstat -h} do engine mais novo disponível.
 */
public final class EngineEmbedded {

    /** Pastas conhecidas em {@code FIREBIRD/}, da mais nova para a mais antiga. */
    private static final String FB50 = "Firebird-5.0.4.manual";
    private static final String FB40 = "Firebird-4.0.6.manual";
    private static final String FB30 = "Firebird-3.0.14.manual";
    private static final String FB25 = "Firebird-2.5.9.manual";
    /**
     * Firebird 1.5 — o unico que abre ODS 10.
     *
     * <p>O 2.5 recusa ODS abaixo de 11, e NAO com erro de ODS: devolve "is not a valid
     * database" (ISC 335544323), que nao casa com o detector por mensagem. Por isso o
     * TOTAL CONTROL nunca migrou — o worker nem sabia dizer o que estava errado.
     */
    private static final String FB15 = "Firebird-1.5.manual";

    private static final Pattern ODS_GSTAT = Pattern.compile("ODS version\\s+(\\d+)\\.(\\d+)");

    private EngineEmbedded() {}

    /**
     * Escolhe a pasta do engine compatível com o ODS do arquivo.
     *
     * @param pastaFirebird pasta {@code FIREBIRD/} do worker
     * @param fdb           arquivo de banco a ser aberto
     * @param log           callback de log (recebe as decisões tomadas)
     * @return pasta do engine escolhido (garantidamente existente)
     */
    public static File escolherPasta(File pastaFirebird, File fdb, Consumer<String> log) {
        int major = lerOdsMajor(fdb);
        int minor = (major == 13) ? lerOdsMinorViaGstat(new File(pastaFirebird, FB50), fdb) : -1;

        String alvo;
        if (major >= 13)     alvo = (minor >= 1) ? FB50 : FB40;   // 13.0 = FB4 | 13.1 = FB5
        else if (major == 12) alvo = FB30;
        // ODS 11.x e' Firebird 2.0/2.1/2.5 — todos abrem no 2.5.
        else if (major == 11) alvo = FB25;
        // ODS 10 e' Firebird 1.x/InterBase 6, e so' o 1.5 abre (TOTAL CONTROL / CONTROL PDV).
        // O 1.5 so' existe em 32 bits, entao por aqui — acesso EMBEDDED, que carrega a DLL
        // dentro da JVM — ele vai falhar na validacao de arquitetura, com a mensagem certa.
        // O caminho que funciona para ODS 10 e' o SERVIDOR (ver GerenciadorFirebird), onde o
        // fbserver.exe roda em processo proprio e o Jaybird conversa por TCP.
        else if (major == 10) alvo = FB15;
        else                  alvo = FB40;                        // header ilegível: mantém o padrão

        String ods = (major < 0) ? "?" : (major + "." + (minor < 0 ? "x" : minor));
        File pasta = new File(pastaFirebird, alvo);
        if (!pasta.isDirectory()) {
            File fallback = primeiraExistente(pastaFirebird, FB50, FB40, FB30, FB25, FB15);
            if (fallback == null) {
                throw new IllegalStateException("Nenhum engine Firebird encontrado em " + pastaFirebird);
            }
            log.accept("[Firebird] ODS " + ods + " pediria " + alvo + ", que não existe — usando "
                + fallback.getName() + ".");
            return fallback;
        }
        log.accept("[Firebird] ODS " + ods + " do arquivo → engine embedded " + alvo + ".");
        return pasta;
    }

    /**
     * Diretório que contém a biblioteca nativa dentro da pasta do engine: raiz no Firebird 3+,
     * {@code bin/} no Firebird 2.5.
     */
    public static File dirNativo(File pastaEngine) {
        File bin = new File(pastaEngine, "bin");
        if (new File(pastaEngine, "fbclient.dll").isFile() || new File(pastaEngine, "libfbclient.so").isFile()) {
            return pastaEngine;
        }
        if (new File(bin, "fbclient.dll").isFile() || new File(bin, "fbembed.dll").isFile()) {
            return bin;
        }
        return pastaEngine;
    }

    /**
     * Falha cedo — e com mensagem clara — quando a DLL nativa não tem a mesma arquitetura da JVM.
     * Sem isso, o erro que chega é o críptico {@code %1 não é um aplicativo Win32 válido}.
     */
    public static void validarArquitetura(File dirNativo) {
        File dll = new File(dirNativo, "fbclient.dll");
        if (!dll.isFile()) return;                       // Linux/.so: nada a validar aqui
        int machine = maquinaPe(dll);
        if (machine <= 0) return;                        // não deu para ler: não bloqueia
        boolean jvm64 = System.getProperty("os.arch", "").contains("64");
        boolean dll64 = (machine == 0x8664 || machine == 0xAA64);
        if (jvm64 != dll64) {
            throw new IllegalStateException("Arquitetura incompatível: a JVM é "
                + (jvm64 ? "64" : "32") + " bits e " + dll + " é " + (dll64 ? "64" : "32")
                + " bits. Substitua a pasta do Firebird por uma build "
                + (jvm64 ? "x64" : "x86") + ".");
        }
    }

    // ── Leitura do ODS ────────────────────────────────────────────────────────

    /** ODS major do header do .fdb (bytes 18-19 LE, sem o flag 0x8000). -1 se ilegível. */
    static int lerOdsMajor(File fdb) {
        try (RandomAccessFile raf = new RandomAccessFile(fdb, "r")) {
            byte[] b = new byte[20];
            raf.readFully(b);
            int bruto = (b[18] & 0xFF) | ((b[19] & 0xFF) << 8);
            int major = bruto & 0x7FFF;                  // 0x8000 = ODS_FIREBIRD_FLAG
            return (major >= 8 && major <= 40) ? major : -1;
        } catch (Exception e) {
            return -1;
        }
    }

    /** ODS minor via {@code gstat -h} do engine informado. -1 quando indisponível. */
    static int lerOdsMinorViaGstat(File pastaEngine, File fdb) {
        File gstat = new File(pastaEngine, "gstat.exe");
        if (!gstat.isFile()) gstat = new File(pastaEngine, "gstat");
        if (!gstat.isFile()) return -1;
        try {
            Process p = new ProcessBuilder(gstat.getAbsolutePath(), "-h", fdb.getAbsolutePath())
                .redirectErrorStream(true).start();
            p.getOutputStream().close();
            String saida = lerTudo(p.getInputStream());
            if (!p.waitFor(30, TimeUnit.SECONDS)) { p.destroyForcibly(); return -1; }
            Matcher m = ODS_GSTAT.matcher(saida);
            return m.find() ? Integer.parseInt(m.group(2)) : -1;
        } catch (Exception e) {
            return -1;
        }
    }

    // ── Utilitários ───────────────────────────────────────────────────────────

    private static File primeiraExistente(File base, String... nomes) {
        for (String n : nomes) {
            File f = new File(base, n);
            if (f.isDirectory()) return f;
        }
        return null;
    }

    /** Campo {@code Machine} do cabeçalho PE (0x8664 = x64, 0x14c = x86). -1 se ilegível. */
    private static int maquinaPe(File dll) {
        try (RandomAccessFile raf = new RandomAccessFile(dll, "r")) {
            byte[] mz = new byte[0x40];
            raf.readFully(mz);
            if (mz[0] != 'M' || mz[1] != 'Z') return -1;
            int off = (mz[0x3C] & 0xFF) | ((mz[0x3D] & 0xFF) << 8)
                    | ((mz[0x3E] & 0xFF) << 16) | ((mz[0x3F] & 0xFF) << 24);
            raf.seek(off);
            byte[] pe = new byte[6];
            raf.readFully(pe);
            if (pe[0] != 'P' || pe[1] != 'E') return -1;
            return (pe[4] & 0xFF) | ((pe[5] & 0xFF) << 8);
        } catch (Exception e) {
            return -1;
        }
    }

    private static String lerTudo(InputStream in) throws Exception {
        StringBuilder sb = new StringBuilder();
        byte[] buf = new byte[4096];
        int n;
        while ((n = in.read(buf)) > 0) sb.append(new String(buf, 0, n, Charset.defaultCharset()));
        return sb.toString();
    }
}

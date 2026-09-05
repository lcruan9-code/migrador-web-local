package br.com.lcsistemas.syspdv.util;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Descompacta uploads em .zip ou .rar antes do fluxo normal do worker.
 *
 * Motivo: o .FDB cru de alguns clientes passa de 2 GB (chega a ser enviado em
 * 48 partes). Compactado, cai para uma fração disso — então aceitamos o
 * arquivo compactado e extraímos aqui, devolvendo o maior arquivo de origem
 * de banco encontrado dentro dele.
 *
 * ZIP é tratado com java.util.zip (nativo, sem dependência nova). RAR não tem
 * biblioteca Java pura confiável para RAR5 (formato proprietário) — usamos o
 * UnRAR/WinRAR ou 7-Zip já instalados na máquina via ProcessBuilder.
 */
public final class Descompactador {

    private static final long LOG_A_CADA_BYTES = 200L * 1024 * 1024; // ~200 MB
    private static final int BUFFER_BYTES = 64 * 1024; // 64 KB
    private static final long TIMEOUT_MINUTOS = 60; // arquivos grandes, timeout generoso

    /**
     * Todo formato de origem que o worker sabe abrir — a lista única usada pelos
     * dois caminhos de upload da migração. Espelha os grupos do catálogo do portal
     * (firebird, postgres, sqlserver, mysql, access, dbf, excel); sistema novo com
     * extensão nova entra aqui, não em cada handler.
     *
     * O unificador não usa esta lista: lá só entra dump MySQL.
     */
    public static final List<String> EXTENSOES_ORIGEM = java.util.Collections.unmodifiableList(
        java.util.Arrays.asList(
            ".fdb", ".fbk", ".gbk", ".gdb",              // Firebird (.gdb = base antiga)
            ".bak", ".mdf",                              // SQL Server
            ".backup", ".dump", ".sql",                  // Postgres / MySQL
            ".mdb", ".accdb",                            // Access
            ".dbf",                                      // dBase
            ".xlsx", ".xls", ".csv"));                   // planilha

    private Descompactador() {
    }

    /** true se o nome termina em .zip ou .rar (case-insensitive). */
    public static boolean ehCompactado(String nomeArquivo) {
        if (nomeArquivo == null) return false;
        String lower = nomeArquivo.toLowerCase();
        return lower.endsWith(".zip") || lower.endsWith(".rar");
    }

    /**
     * Extrai o arquivo compactado em destino/ e devolve o Path do maior arquivo
     * extraído cuja extensão esteja em extensoesAceitas (ex.: ".fdb", ".fbk", ".gbk").
     * Lança IllegalStateException com mensagem clara se não achar nenhum.
     */
    public static Path extrair(Path compactado, Path destino, List<String> extensoesAceitas, Consumer<String> log)
            throws Exception {

        Files.createDirectories(destino);

        String nomeLower = compactado.getFileName().toString().toLowerCase();
        if (nomeLower.endsWith(".zip")) {
            extrairZip(compactado, destino, log);
        } else if (nomeLower.endsWith(".rar")) {
            extrairRar(compactado, destino, log);
        } else {
            throw new IllegalStateException("Arquivo não é .zip nem .rar: " + compactado.getFileName());
        }

        Path maior = encontrarMaiorArquivo(destino, extensoesAceitas);
        if (maior == null) {
            throw new IllegalStateException(
                "O arquivo compactado " + compactado.getFileName()
                + " não contém nenhum arquivo com as extensões esperadas ("
                + String.join(", ", extensoesAceitas) + "). Verifique o conteúdo do "
                + (nomeLower.endsWith(".zip") ? ".zip" : ".rar") + " enviado.");
        }
        return maior;
    }

    // =========================================================================
    //  ZIP — java.util.zip, sem dependência externa
    // =========================================================================

    private static void extrairZip(Path zipPath, Path destino, Consumer<String> log) throws IOException {
        Path destinoNormalizado = destino.normalize();
        long totalExtraido = 0;
        long proximoLog = LOG_A_CADA_BYTES;

        try (ZipInputStream zis = new ZipInputStream(Files.newInputStream(zipPath))) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                if (entry.isDirectory()) {
                    zis.closeEntry();
                    continue;
                }

                // Guarda de path traversal: o destino final TEM que ficar dentro de
                // destino/. Uma entrada "../../windows/system32/x" nao pode escapar.
                Path alvo = destino.resolve(entry.getName()).normalize();
                if (!alvo.startsWith(destinoNormalizado)) {
                    log.accept("[Descompactador] Entrada descartada (path traversal): " + entry.getName());
                    zis.closeEntry();
                    continue;
                }

                Files.createDirectories(alvo.getParent());
                byte[] buffer = new byte[BUFFER_BYTES];
                try (OutputStream out = Files.newOutputStream(alvo)) {
                    int lidos;
                    while ((lidos = zis.read(buffer)) > 0) {
                        out.write(buffer, 0, lidos);
                        totalExtraido += lidos;
                        if (totalExtraido >= proximoLog) {
                            log.accept("[Descompactador] Extraído " + (totalExtraido / 1_048_576) + " MB...");
                            proximoLog += LOG_A_CADA_BYTES;
                        }
                    }
                }
                zis.closeEntry();
            }
        }
        log.accept("[Descompactador] ZIP extraído — total " + (totalExtraido / 1_048_576) + " MB.");
    }

    // =========================================================================
    //  RAR — via UnRAR/WinRAR/7-Zip instalado na maquina (ProcessBuilder)
    // =========================================================================

    private static void extrairRar(Path rarPath, Path destino, Consumer<String> log) throws Exception {
        String[] ferramenta = resolverFerramentaRar();
        if (ferramenta == null) {
            throw new IllegalStateException(
                "Este servidor não tem como abrir arquivos .rar (nenhum WinRAR/UnRAR ou "
                + "7-Zip instalado). Por favor, reenvie o arquivo compactado como .zip — "
                + "qualquer WinRAR ou 7-Zip gera um .zip a partir do mesmo conteúdo.");
        }

        String exe = ferramenta[0];
        String tipo = ferramenta[1]; // "unrar" ou "7z"

        List<String> comando = new ArrayList<>();
        comando.add(exe);
        if ("7z".equals(tipo)) {
            comando.add("x");
            comando.add("-y");
            comando.add("-o" + destino.toAbsolutePath());
            comando.add(rarPath.toAbsolutePath().toString());
        } else {
            comando.add("x");
            comando.add("-y");
            comando.add("-o+");
            comando.add(rarPath.toAbsolutePath().toString());
            comando.add(destino.toAbsolutePath() + File.separator);
        }

        log.accept("[Descompactador] Usando: " + exe);
        ProcessBuilder pb = new ProcessBuilder(comando);
        pb.redirectErrorStream(true);
        Process proc = pb.start();

        try (InputStream in = proc.getInputStream()) {
            byte[] buffer = new byte[4096];
            StringBuilder linha = new StringBuilder();
            int lidos;
            while ((lidos = in.read(buffer)) > 0) {
                for (int i = 0; i < lidos; i++) {
                    char c = (char) buffer[i];
                    if (c == '\n') {
                        log.accept("[UnRAR] " + linha);
                        linha.setLength(0);
                    } else if (c != '\r') {
                        linha.append(c);
                    }
                }
            }
            if (linha.length() > 0) {
                log.accept("[UnRAR] " + linha);
            }
        }

        boolean terminou = proc.waitFor(TIMEOUT_MINUTOS, TimeUnit.MINUTES);
        if (!terminou) {
            proc.destroyForcibly();
            throw new IllegalStateException("Extração do .rar excedeu o tempo limite de "
                + TIMEOUT_MINUTOS + " minutos.");
        }

        int exitCode = proc.exitValue();
        if (exitCode != 0) {
            throw new IllegalStateException("Extração do .rar falhou (código " + exitCode
                + "). Verifique os logs acima ou reenvie como .zip.");
        }
        log.accept("[Descompactador] RAR extraído com sucesso.");
    }

    /** Procura, em ordem, uma ferramenta capaz de extrair .rar. Devolve {caminho, tipo} ou null. */
    private static String[] resolverFerramentaRar() {
        String[][] candidatosFixos = {
            {"C:\\Program Files\\WinRAR\\UnRAR.exe", "unrar"},
            {"C:\\Program Files\\WinRAR\\Rar.exe", "unrar"},
            {"C:\\Program Files (x86)\\WinRAR\\UnRAR.exe", "unrar"},
            {"C:\\Program Files\\7-Zip\\7z.exe", "7z"},
        };
        for (String[] candidato : candidatosFixos) {
            if (Files.exists(Paths.get(candidato[0]))) {
                return candidato;
            }
        }

        if (existeNoPath("unrar")) return new String[] {"unrar", "unrar"};
        if (existeNoPath("7z")) return new String[] {"7z", "7z"};

        return null;
    }

    private static boolean existeNoPath(String comando) {
        try {
            ProcessBuilder pb = new ProcessBuilder(comando, "-?");
            pb.redirectErrorStream(true);
            Process p = pb.start();
            // Só precisamos saber se o SO conseguiu iniciar o processo.
            p.getInputStream().readAllBytes();
            p.waitFor(5, TimeUnit.SECONDS);
            p.destroyForcibly();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    // =========================================================================
    //  Escolha do arquivo resultante
    // =========================================================================

    /** Varre destino recursivamente e devolve o MAIOR arquivo cuja extensão esteja em extensoesAceitas. */
    private static Path encontrarMaiorArquivo(Path destino, List<String> extensoesAceitas) throws IOException {
        List<String> extsLower = new ArrayList<>();
        for (String ext : extensoesAceitas) {
            extsLower.add(ext.toLowerCase());
        }

        Path[] maior = new Path[1];
        long[] maiorTamanho = {-1};

        try (var stream = Files.walk(destino)) {
            stream.filter(Files::isRegularFile).forEach(p -> {
                String nomeLower = p.getFileName().toString().toLowerCase();
                boolean aceito = false;
                for (String ext : extsLower) {
                    if (nomeLower.endsWith(ext)) {
                        aceito = true;
                        break;
                    }
                }
                if (!aceito) return;
                try {
                    long tamanho = Files.size(p);
                    if (tamanho > maiorTamanho[0]) {
                        maiorTamanho[0] = tamanho;
                        maior[0] = p;
                    }
                } catch (IOException ignored) {
                    // arquivo pode ter sido removido/inacessível durante a varredura
                }
            });
        }

        return maior[0];
    }
}

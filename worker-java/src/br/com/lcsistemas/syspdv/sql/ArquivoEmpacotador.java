package br.com.lcsistemas.syspdv.sql;

import java.io.*;
import java.nio.file.*;
import java.util.zip.*;

public class ArquivoEmpacotador {
    /** Compacta um único arquivo em .zip (nome interno = nome do arquivo). */
    public static Path zipar(Path arquivo, Path zipOut) throws IOException {
        try (ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(zipOut.toFile()))) {
            zos.putNextEntry(new ZipEntry(arquivo.getFileName().toString()));
            Files.copy(arquivo, zos);
            zos.closeEntry();
        }
        return zipOut;
    }

    /**
     * Compacta TODOS os arquivos de uma pasta em .zip, na RAIZ do zip (sem subpasta) —
     * equivale ao {@code Funcoes.compactarPastaSemSubpasta} do LC ERP 3.2.1, usado pelo
     * pacote LC WEB (vários XMLs por entidade). Subpastas são ignoradas.
     */
    public static Path ziparPasta(Path pasta, Path zipOut) throws IOException {
        try (ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(zipOut.toFile()));
             DirectoryStream<Path> itens = Files.newDirectoryStream(pasta)) {
            for (Path p : itens) {
                if (Files.isDirectory(p)) continue;
                zos.putNextEntry(new ZipEntry(p.getFileName().toString()));
                Files.copy(p, zos);
                zos.closeEntry();
            }
        }
        return zipOut;
    }

    /** Empacota .sql + .zip num .rar via Rar.exe do WinRAR. Fallback: .zip externo. */
    public static Path empacotarRar(Path sql, Path zip, Path rarOut) throws IOException, InterruptedException {
        return empacotarRar(sql, zip, rarOut, localizarRarExe());
    }

    /**
     * Overload testável: recebe o caminho do Rar.exe explicitamente. Um {@code rarExe}
     * nulo, inexistente ou não executável força o fallback .zip (nunca propaga a falha
     * de lançamento do processo).
     */
    static Path empacotarRar(Path sql, Path zip, Path rarOut, Path rarExe) throws IOException, InterruptedException {
        if (rarExe != null) {
            try {
                // rar a -ep (sem paths) <rarOut> <sql> <zip>
                Process pr = new ProcessBuilder(rarExe.toString(), "a", "-ep", "-y",
                        rarOut.toString(), sql.toString(), zip.toString())
                        .redirectErrorStream(true).start();
                pr.getOutputStream().close();
                drena(pr.getInputStream());
                int code = pr.waitFor();
                if (code == 0 && Files.exists(rarOut)) {
                    return rarOut;
                }
                // exit code != 0 ou saida ausente: cai no fallback .zip abaixo
            } catch (IOException naoLancavel) {
                // Rar.exe ausente/sem permissao de execucao: cai no fallback .zip abaixo
            }
        }
        return fallbackZip(sql, zip, rarOut);
    }

    private static Path fallbackZip(Path sql, Path zip, Path rarOut) throws IOException {
        Path zipExt = rarOut.resolveSibling(rarOut.getFileName().toString().replaceFirst("\\.rar$", ".zip"));
        try (ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(zipExt.toFile()))) {
            for (Path p : new Path[]{sql, zip}) {
                zos.putNextEntry(new ZipEntry(p.getFileName().toString()));
                Files.copy(p, zos); zos.closeEntry();
            }
        }
        return zipExt;
    }

    private static Path localizarRarExe() {
        String env = System.getenv("RAR_EXE");
        String[] cands = { env, "C:/Program Files/WinRAR/Rar.exe", "C:/Program Files (x86)/WinRAR/Rar.exe", "rar" };
        for (String c : cands) {
            if (c == null) continue;
            if (c.equals("rar") || Files.exists(Paths.get(c))) return Paths.get(c);
        }
        return null;
    }
    private static void drena(InputStream in) throws IOException {
        try (BufferedReader r = new BufferedReader(new InputStreamReader(in))) { while (r.readLine()!=null){} }
    }
}

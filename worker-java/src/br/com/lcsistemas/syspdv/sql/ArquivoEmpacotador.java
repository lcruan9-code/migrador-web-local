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

    /** Empacota .sql + .zip num .rar via Rar.exe do WinRAR. Fallback: .zip externo. */
    public static Path empacotarRar(Path sql, Path zip, Path rarOut) throws IOException, InterruptedException {
        Path rarExe = localizarRarExe();
        if (rarExe == null) {
            Path zipExt = rarOut.resolveSibling(rarOut.getFileName().toString().replaceFirst("\\.rar$", ".zip"));
            try (ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(zipExt.toFile()))) {
                for (Path p : new Path[]{sql, zip}) {
                    zos.putNextEntry(new ZipEntry(p.getFileName().toString()));
                    Files.copy(p, zos); zos.closeEntry();
                }
            }
            return zipExt; // fallback
        }
        // rar a -ep (sem paths) <rarOut> <sql> <zip>
        Process pr = new ProcessBuilder(rarExe.toString(), "a", "-ep", "-y",
                rarOut.toString(), sql.toString(), zip.toString())
                .redirectErrorStream(true).start();
        drena(pr.getInputStream());
        int code = pr.waitFor();
        if (code != 0 || !Files.exists(rarOut)) throw new IOException("Rar.exe falhou (exit " + code + ")");
        return rarOut;
    }

    private static Path localizarRarExe() {
        String env = System.getenv("RAR_EXE");
        String[] cands = { env, "C:/Program Files/WinRAR/Rar.exe", "C:/Program Files (x86)/WinRAR/Rar.exe", "rar" };
        for (String c : cands) if (c != null && (c.equals("rar") || Files.exists(Paths.get(c)))) {
            if (c.equals("rar") || Files.exists(Paths.get(c))) return Paths.get(c);
        }
        return null;
    }
    private static void drena(InputStream in) throws IOException {
        try (BufferedReader r = new BufferedReader(new InputStreamReader(in))) { while (r.readLine()!=null){} }
    }
}

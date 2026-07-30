package br.com.lcsistemas.syspdv.sql;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.Comparator;

/** ArquivoEmpacotadorSmoke: cria a.sql e b.xml, zipa b.xml, empacota, imprime OK + tamanho. */
public class ArquivoEmpacotadorSmoke {
    public static void main(String[] args) throws Exception {
        Path dir = Files.createTempDirectory("empacotador-smoke");
        try {
            Path sql = dir.resolve("a.sql");
            Path xml = dir.resolve("b.xml");
            Files.write(sql, "INSERT INTO teste VALUES (1);\n".getBytes(StandardCharsets.UTF_8));
            Files.write(xml, "<raiz><item>teste</item></raiz>".getBytes(StandardCharsets.UTF_8));

            Path zip = dir.resolve("b.zip");
            ArquivoEmpacotador.zipar(xml, zip);
            if (!Files.exists(zip)) {
                System.out.println("EMPACOTADOR FALHOU (zip nao gerado)");
                return;
            }

            Path rarAlvo = dir.resolve("pacote.rar");
            Path saida = ArquivoEmpacotador.empacotarRar(sql, zip, rarAlvo);

            if (!Files.exists(saida)) {
                System.out.println("EMPACOTADOR FALHOU (saida nao gerada)");
                return;
            }

            boolean isRar = saida.getFileName().toString().endsWith(".rar");
            if (isRar) {
                byte[] header = new byte[4];
                try (InputStreamPeek peek = new InputStreamPeek(saida)) {
                    peek.read(header);
                }
                boolean assinaturaOk = header[0] == 'R' && header[1] == 'a' && header[2] == 'r' && header[3] == '!';
                if (!assinaturaOk) {
                    System.out.println("EMPACOTADOR FALHOU (assinatura Rar! ausente)");
                    return;
                }
                System.out.println("Caminho: RAR real (Rar.exe), assinatura Rar! confirmada.");
            } else {
                System.out.println("Caminho: fallback ZIP (Rar.exe ausente).");
            }

            System.out.println("Saida: " + saida + " (" + Files.size(saida) + " bytes)");
            System.out.println("EMPACOTADOR OK");
        } finally {
            deleteRecursive(dir);
        }
    }

    /** Pequeno helper para ler os primeiros bytes de um arquivo. */
    private static final class InputStreamPeek implements AutoCloseable {
        private final java.io.InputStream in;
        InputStreamPeek(Path p) throws IOException { this.in = Files.newInputStream(p); }
        void read(byte[] buf) throws IOException { in.read(buf); }
        @Override public void close() throws IOException { in.close(); }
    }

    private static void deleteRecursive(Path dir) throws IOException {
        if (!Files.exists(dir)) return;
        try (var walk = Files.walk(dir)) {
            walk.sorted(Comparator.reverseOrder()).forEach(p -> {
                try { Files.deleteIfExists(p); } catch (IOException ignored) { }
            });
        }
    }
}

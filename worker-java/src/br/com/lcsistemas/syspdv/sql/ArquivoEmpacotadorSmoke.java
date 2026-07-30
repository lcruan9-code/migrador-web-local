package br.com.lcsistemas.syspdv.sql;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.Comparator;

/**
 * ArquivoEmpacotadorSmoke: cria a.sql e b.xml, zipa b.xml, empacota, imprime OK + tamanho.
 * Roda 2 cenarios: (1) Rar.exe real, se presente no ambiente; (2) Rar.exe forcadamente
 * ausente/invalido, via overload package-private, para exercitar o fallback .zip.
 */
public class ArquivoEmpacotadorSmoke {
    public static void main(String[] args) throws Exception {
        boolean cenario1 = rodarCenarioRealOuFallbackAutomatico();
        boolean cenario2 = rodarCenarioFallbackForcado();

        if (cenario1 && cenario2) {
            System.out.println("EMPACOTADOR OK");
        } else {
            System.out.println("EMPACOTADOR FALHOU");
        }
    }

    /** Cenario 1: usa o metodo publico, que localiza o Rar.exe real do ambiente (se houver). */
    private static boolean rodarCenarioRealOuFallbackAutomatico() throws Exception {
        Path dir = Files.createTempDirectory("empacotador-smoke-1");
        try {
            Path sql = dir.resolve("a.sql");
            Path xml = dir.resolve("b.xml");
            Files.write(sql, "INSERT INTO teste VALUES (1);\n".getBytes(StandardCharsets.UTF_8));
            Files.write(xml, "<raiz><item>teste</item></raiz>".getBytes(StandardCharsets.UTF_8));

            Path zip = dir.resolve("b.zip");
            ArquivoEmpacotador.zipar(xml, zip);
            if (!Files.exists(zip)) {
                System.out.println("Cenario 1 FALHOU (zip nao gerado)");
                return false;
            }

            Path rarAlvo = dir.resolve("pacote.rar");
            Path saida = ArquivoEmpacotador.empacotarRar(sql, zip, rarAlvo);

            if (!Files.exists(saida)) {
                System.out.println("Cenario 1 FALHOU (saida nao gerada)");
                return false;
            }

            boolean isRar = saida.getFileName().toString().endsWith(".rar");
            if (isRar) {
                if (!temAssinaturaRar(saida)) {
                    System.out.println("Cenario 1 FALHOU (assinatura Rar! ausente)");
                    return false;
                }
                System.out.println("Cenario 1: RAR real (Rar.exe), assinatura Rar! confirmada.");
            } else {
                System.out.println("Cenario 1: fallback ZIP (Rar.exe ausente no ambiente).");
            }
            System.out.println("Cenario 1 - Saida: " + saida + " (" + Files.size(saida) + " bytes)");
            return true;
        } finally {
            deleteRecursive(dir);
        }
    }

    /** Cenario 2: forca o fallback via overload package-private com Rar.exe bogus/inexistente. */
    private static boolean rodarCenarioFallbackForcado() throws Exception {
        Path dir = Files.createTempDirectory("empacotador-smoke-2");
        try {
            Path sql = dir.resolve("a.sql");
            Path xml = dir.resolve("b.xml");
            Files.write(sql, "INSERT INTO teste VALUES (2);\n".getBytes(StandardCharsets.UTF_8));
            Files.write(xml, "<raiz><item>teste2</item></raiz>".getBytes(StandardCharsets.UTF_8));

            Path zip = dir.resolve("b.zip");
            ArquivoEmpacotador.zipar(xml, zip);

            Path rarAlvo = dir.resolve("pacote.rar");
            Path rarExeBogus = dir.resolve("nao-existe").resolve("Rar-inexistente.exe");
            Path saida = ArquivoEmpacotador.empacotarRar(sql, zip, rarAlvo, rarExeBogus);

            if (!Files.exists(saida)) {
                System.out.println("Cenario 2 FALHOU (saida nao gerada)");
                return false;
            }
            if (saida.getFileName().toString().endsWith(".rar")) {
                System.out.println("Cenario 2 FALHOU (deveria ter caido no fallback .zip, mas gerou .rar)");
                return false;
            }
            if (!saida.getFileName().toString().endsWith(".zip")) {
                System.out.println("Cenario 2 FALHOU (saida nao e .zip): " + saida);
                return false;
            }
            if (temAssinaturaRar(saida)) {
                System.out.println("Cenario 2 FALHOU (saida tem assinatura Rar!, esperado zip puro)");
                return false;
            }
            if (!ehZipValido(saida)) {
                System.out.println("Cenario 2 FALHOU (saida nao e um zip valido)");
                return false;
            }
            System.out.println("Cenario 2: fallback ZIP forcado (Rar.exe bogus) confirmado.");
            System.out.println("Cenario 2 - Saida: " + saida + " (" + Files.size(saida) + " bytes)");
            return true;
        } finally {
            deleteRecursive(dir);
        }
    }

    private static boolean temAssinaturaRar(Path arquivo) throws IOException {
        byte[] header = new byte[4];
        try (InputStream in = Files.newInputStream(arquivo)) {
            int lidos = in.read(header);
            if (lidos < 4) return false;
        }
        return header[0] == 'R' && header[1] == 'a' && header[2] == 'r' && header[3] == '!';
    }

    private static boolean ehZipValido(Path arquivo) throws IOException {
        // Assinatura local file header do formato ZIP: 'P' 'K' 0x03 0x04
        byte[] header = new byte[4];
        try (InputStream in = Files.newInputStream(arquivo)) {
            int lidos = in.read(header);
            if (lidos < 4) return false;
        }
        return header[0] == 'P' && header[1] == 'K' && header[2] == 0x03 && header[3] == 0x04;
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

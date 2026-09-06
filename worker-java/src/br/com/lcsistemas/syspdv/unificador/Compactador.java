package br.com.lcsistemas.syspdv.unificador;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.function.Consumer;
import java.util.zip.Deflater;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Empacota o arquivo entregue em {@code .zip}.
 *
 * <p>Existe pelo mesmo motivo que o upload passou a aceitar compactado: o dump do
 * caso real deu 2,6 GB, e dump é texto — o backup de origem chegou aqui 16 vezes
 * menor em {@code .rar}. Baixar 2,6 GB por um túnel doméstico é o gargalo do
 * processo, não gerar o arquivo.
 *
 * <p>É {@code .zip} e não {@code .rar} porque o formato RAR é proprietário: criar
 * um exigiria o WinRAR instalado na máquina, enquanto o ZIP sai do próprio JDK e
 * abre em qualquer lugar, inclusive no Windows sem programa nenhum.
 *
 * <p>Tudo em fluxo, nunca em memória: são gigabytes.
 */
public final class Compactador {

    private static final int BUFFER_BYTES = 64 * 1024;
    private static final long LOG_A_CADA_BYTES = 500L * 1024 * 1024;

    private Compactador() {
    }

    /**
     * Escreve {@code origem} dentro de {@code destinoZip} com o nome informado.
     *
     * @param nomeDentroDoZip como o arquivo aparece ao abrir o zip
     */
    public static void zipar(File origem, String nomeDentroDoZip, File destinoZip, Consumer<String> log)
            throws Exception {
        if (origem == null || !origem.isFile()) {
            throw new IllegalArgumentException("Arquivo a compactar nao encontrado: " + origem);
        }
        long total = origem.length();
        if (log != null) {
            log.accept("[Compactador] Compactando " + (total / 1_048_576) + " MB...");
        }

        try (InputStream in = new FileInputStream(origem);
             ZipOutputStream zip = new ZipOutputStream(new FileOutputStream(destinoZip))) {

            // Compressão máxima: o tempo de CPU aqui é pago de volta com folga no
            // download, e texto SQL comprime muito bem.
            zip.setLevel(Deflater.BEST_COMPRESSION);
            zip.putNextEntry(new ZipEntry(nomeDentroDoZip));

            byte[] buf = new byte[BUFFER_BYTES];
            long lidos = 0, proximoLog = LOG_A_CADA_BYTES;
            int n;
            while ((n = in.read(buf)) != -1) {
                zip.write(buf, 0, n);
                lidos += n;
                if (log != null && lidos >= proximoLog) {
                    log.accept("[Compactador] " + (lidos / 1_048_576) + " de "
                            + (total / 1_048_576) + " MB.");
                    proximoLog += LOG_A_CADA_BYTES;
                }
            }
            zip.closeEntry();
        }

        if (!destinoZip.isFile() || destinoZip.length() == 0) {
            throw new IllegalStateException("O arquivo compactado ficou vazio: " + destinoZip);
        }
        if (log != null) {
            long mbZip = destinoZip.length() / 1_048_576;
            long mbSql = total / 1_048_576;
            String reducao = (mbZip > 0) ? (mbSql / Math.max(1, mbZip)) + "x menor" : "";
            log.accept("[Compactador] Pronto: " + mbZip + " MB (" + reducao + ").");
        }
    }

    /** Escreve um {@link OutputStream} qualquer — usado quando o destino não é arquivo. */
    public static void copiar(InputStream in, OutputStream out) throws Exception {
        byte[] buf = new byte[BUFFER_BYTES];
        int n;
        while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
    }
}

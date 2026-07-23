package br.com.lcsistemas.syspdv.mssql;

import java.io.File;
import java.io.RandomAccessFile;

/**
 * Detecção leve do formato do arquivo de origem SQL Server.
 *
 * <p>Diferente do Postgres (onde a versão exata define a imagem), aqui usamos
 * SEMPRE a imagem mais recente (SQL Server 2022), que restaura/anexa bancos de
 * 2008 → 2022 (a versão nova lê as antigas). Então este detector só precisa
 * distinguir o <b>formato</b> do arquivo:
 *
 * <ul>
 *   <li><b>BAK</b> — backup (RESTORE DATABASE … FROM DISK).</li>
 *   <li><b>MDF</b> — arquivo de dados primário (CREATE DATABASE … FOR ATTACH).</li>
 *   <li><b>LDF</b> — log de transações (acompanha o .MDF no attach).</li>
 * </ul>
 *
 * <p>A versão de origem (p/ log/compat level) é lida dentro do container via
 * {@code RESTORE HEADERONLY} (no caso .BAK) pelo {@link GerenciadorSqlServer}.
 */
public final class DetectorSqlServer {

    public enum Formato { BAK, MDF, LDF, DESCONHECIDO }

    private DetectorSqlServer() {}

    /** Detecta o formato pelo nome do arquivo (extensão) com checagem leve de assinatura. */
    public static Formato detectar(File f) {
        if (f == null) return Formato.DESCONHECIDO;
        String n = f.getName().toLowerCase();
        if (n.endsWith(".bak") || n.endsWith(".trn")) return Formato.BAK;
        if (n.endsWith(".mdf")) return Formato.MDF;
        if (n.endsWith(".ldf")) return Formato.LDF;

        // Sem extensão clara: tenta assinatura. .MDF/.LDF têm páginas de 8KB;
        // o boot tem marcadores, mas a checagem barata é a extensão acima.
        // Backups (.BAK) em Microsoft Tape Format começam com "TAPE"/"MSSQLBAK".
        try (RandomAccessFile raf = new RandomAccessFile(f, "r")) {
            byte[] head = new byte[16];
            int read = raf.read(head);
            if (read > 4) {
                String s = new String(head, 0, Math.max(0, read), java.nio.charset.StandardCharsets.ISO_8859_1);
                if (s.startsWith("TAPE") || s.contains("MSSQL")) return Formato.BAK;
            }
        } catch (Exception ignored) { /* melhor esforço */ }
        return Formato.DESCONHECIDO;
    }

    public static String rotulo(Formato fmt) {
        switch (fmt) {
            case BAK: return "backup (.BAK)";
            case MDF: return "dados (.MDF)";
            case LDF: return "log (.LDF)";
            default:  return "desconhecido";
        }
    }
}

package br.com.lcsistemas.syspdv.postgres;

import java.io.File;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Detecta a versão do servidor PostgreSQL que gerou um backup, lendo o cabeçalho
 * do arquivo — espelha o papel do {@code DetectorFirebird}/ODS para o Firebird.
 *
 * <p>Suporta:
 * <ul>
 *   <li><b>Custom format</b> (pg_dump -Fc, magic {@code PGDMP}): a versão do
 *       servidor aparece como string ASCII pura logo após o nome do banco no
 *       cabeçalho do arquivo (validado: "9.6.6").</li>
 *   <li><b>Plain SQL</b> (pg_dump -Fp): comentário {@code -- Dumped from database
 *       version X.Y} no topo.</li>
 * </ul>
 *
 * <p>A versão detectada é mapeada para a tag da imagem Docker oficial:
 * <pre>
 *   9.6.6  → postgres:9.6   (9.x usa major.minor)
 *   10.23  → postgres:10
 *   13.21  → postgres:13    (10+ usa só o major)
 *   17.2   → postgres:17
 * </pre>
 */
public final class DetectorPostgres {

    private static final Logger LOG = Logger.getLogger(DetectorPostgres.class.getName());

    /** String que é EXATAMENTE uma versão (ex: "9.6.6", "13.21"). */
    private static final Pattern VER_PURA =
        Pattern.compile("\\d{1,2}\\.\\d{1,2}(?:\\.\\d{1,3})?");

    /** Comentário de dump plain: "Dumped from database version 9.6.6". */
    private static final Pattern VER_TEXTO =
        Pattern.compile("database version[^0-9]*(\\d{1,2})\\.(\\d{1,2})(?:\\.(\\d{1,3}))?",
                        Pattern.CASE_INSENSITIVE);

    /** Fallback: qualquer "maj.min[.rev]" — cobre server_version com sufixo,
     *  ex.: "13.13 (Debian 13.13-1.pgdg120+1)". O major é validado (8..30). */
    private static final Pattern VER_FIND =
        Pattern.compile("(\\d{1,2})\\.(\\d{1,2})(?:\\.(\\d{1,3}))?");

    private static final int HEADER_BYTES = 8192;

    private DetectorPostgres() {}

    /**
     * Lê os primeiros bytes do backup e retorna a versão do servidor de origem
     * (ex: "9.6.6"), ou {@code null} se não conseguir detectar.
     */
    public static String detectarVersao(File backup) {
        if (backup == null || !backup.isFile()) return null;

        byte[] buf = new byte[HEADER_BYTES];
        int n;
        try (RandomAccessFile raf = new RandomAccessFile(backup, "r")) {
            n = raf.read(buf);
        } catch (Exception e) {
            LOG.warning("[DetectorPostgres] erro lendo backup: " + e.getMessage());
            return null;
        }
        if (n <= 5) return null;

        boolean isCustom = buf[0] == 'P' && buf[1] == 'G' && buf[2] == 'D'
                        && buf[3] == 'M' && buf[4] == 'P';

        // 1) Comentário textual (plain .sql, ou eventualmente presente no custom)
        String texto = new String(buf, 0, n, StandardCharsets.ISO_8859_1);
        Matcher mt = VER_TEXTO.matcher(texto);
        if (mt.find()) {
            String v = mt.group(1) + "." + mt.group(2)
                     + (mt.group(3) != null ? "." + mt.group(3) : "");
            LOG.info("[DetectorPostgres] versão via texto: " + v);
            return v;
        }

        // 2) Custom: primeira string ASCII pura no formato de versão após o magic
        if (isCustom) {
            String v = primeiraVersaoAscii(buf, n);
            if (v != null) {
                LOG.info("[DetectorPostgres] versão via header custom: " + v);
                return v;
            }
        }

        // 3) Fallback: primeiro "maj.min" com major plausível de PostgreSQL (8..30).
        //    Cobre server_version com sufixo, ex.: "13.13 (Debian 13.13-1.pgdg120+1)".
        Matcher mf = VER_FIND.matcher(texto);
        while (mf.find()) {
            int maj;
            try { maj = Integer.parseInt(mf.group(1)); } catch (NumberFormatException e) { continue; }
            if (maj >= 8 && maj <= 30) {
                LOG.info("[DetectorPostgres] versão via fallback: " + mf.group());
                return mf.group();
            }
        }

        LOG.warning("[DetectorPostgres] não foi possível detectar a versão do backup");
        return null;
    }

    /** Varre runs ASCII imprimíveis (após os bytes de versão do header) e
     *  retorna a primeira string que é exatamente uma versão. */
    private static String primeiraVersaoAscii(byte[] buf, int n) {
        StringBuilder cur = new StringBuilder();
        for (int i = 5; i < n; i++) {            // pula "PGDMP" + bytes binários de versão
            int b = buf[i] & 0xFF;
            if (b >= 32 && b <= 126) {
                cur.append((char) b);
            } else {
                if (cur.length() >= 3) {
                    String s = cur.toString();
                    if (VER_PURA.matcher(s).matches()) return s;
                }
                cur.setLength(0);
            }
        }
        return null;
    }

    /**
     * A tag mais antiga que a imagem oficial {@code postgres} publica.
     *
     * <p>Conferido no Docker Hub em 11/11/2026: {@code postgres:9.0} e {@code postgres:8.4}
     * <b>não existem</b> (o {@code docker manifest inspect} devolve erro), e a 9.1 é o piso.
     * Isso importa porque backup antigo existe: o R3 Software / R3 Nucleo chegou de um
     * servidor <b>8.4.22</b>. Sem o piso, o detector resolvia {@code postgres:8.4}, o
     * {@code docker run} morria no pull e a migração terminava sem nenhuma linha — com a
     * mensagem errada, falando de imagem em vez de versão.
     *
     * <p>O {@code pg_restore} de uma versão mais nova lê archive mais antigo, então subir o
     * backup de 8.4 numa 9.1 é o caminho suportado; o que não dá é o contrário.
     */
    static final String TAG_MAIS_ANTIGA = "9.1";

    /** Mapeia a versão completa para a tag da imagem Docker oficial (sem o "postgres:"). */
    public static String imagemTag(String versao) {
        if (versao == null || versao.isEmpty()) return null;
        String[] p = versao.split("\\.");
        int major, minor = 0;
        try { major = Integer.parseInt(p[0]); } catch (NumberFormatException e) { return null; }
        if (p.length >= 2) {
            try { minor = Integer.parseInt(p[1]); } catch (NumberFormatException ignored) {}
        }
        if (major < 9 || (major == 9 && minor < 1)) {
            LOG.info("[DetectorPostgres] origem " + versao + " é anterior à imagem oficial mais "
                + "antiga — restaurando na postgres:" + TAG_MAIS_ANTIGA + ".");
            return TAG_MAIS_ANTIGA;
        }
        if (major <= 9 && p.length >= 2) {
            return p[0] + "." + p[1];   // 9.6.x → "9.6"
        }
        return p[0];                     // 13.x  → "13"
    }

    /**
     * Resolve a imagem Docker final a usar.
     * Override (vindo do portal) tem prioridade; senão auto-detecta do arquivo.
     *
     * @return ex: "postgres:9.6"; ou {@code null} se não foi possível resolver.
     */
    public static String resolverImagem(File backup, String override) {
        String tag;
        if (override != null && !override.trim().isEmpty()) {
            tag = override.trim();
        } else {
            tag = imagemTag(detectarVersao(backup));
        }
        if (tag == null) return null;
        return tag.contains(":") ? tag : ("postgres:" + tag);
    }
}

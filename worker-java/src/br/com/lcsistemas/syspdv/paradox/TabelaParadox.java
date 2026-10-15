package br.com.lcsistemas.syspdv.paradox;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Um arquivo {@code .DB} do Paradox (Borland/BDE) lido direto, sem driver nem BDE instalado.
 *
 * <p>É o formato de uma família inteira de sistemas antigos de PDV — SIC, Milenium, BYTE,
 * SC Supreme, Superpharma, Tagsoft, EASY Store. A tabela é um arquivo solto numa pasta,
 * acompanhado do índice ({@code .PX}, {@code .XG0}/{@code .YG0}) e, quando tem campo memo,
 * de um {@code .MB} com o texto.
 *
 * <p><b>Texto é Windows-1252</b>, apesar do nome da ordenação gravada no cabeçalho ser
 * {@code ANSII850}. Esse nome quer dizer "conjunto ANSI, colação 850" — não CP850. Conferido
 * no byte cru da base do SIC: o "Ó" de ACESSÓRIO vem {@code 0xD3} e o "ª" de 2ª LINHA vem
 * {@code 0xAA}, que são WIN-1252 (em CP850 seriam "Ë" e "¬", sem sentido num cadastro
 * brasileiro).
 *
 * <p><b>Número vira {@code Double} e data vira {@code String} aqui dentro</b>, como no
 * {@code TabelaDbf}: o step recebe valor já tipado e nunca precisa adivinhar separador
 * decimal.
 *
 * <p>Os registros ficam em blocos de {@code maxTableSize * 1024} bytes, e <b>a leitura segue a
 * cadeia</b> de blocos a partir do {@code firstBlock}, não a ordem física do arquivo: bloco
 * fora da cadeia é espaço livre e guarda registro apagado, que voltaria como linha fantasma.
 */
public final class TabelaParadox {

    private static final Logger LOG = Logger.getLogger(TabelaParadox.class.getName());

    /** Ver o javadoc da classe: ANSII850 é conjunto ANSI, não code page 850. */
    private static final String CHARSET = "windows-1252";

    // ── Tipos de campo do Paradox ───────────────────────────────────────────
    private static final int ALPHA = 0x01, DATE = 0x02, SHORT = 0x03, LONG = 0x04;
    private static final int CURRENCY = 0x05, NUMBER = 0x06, LOGICAL = 0x09;
    private static final int MEMO = 0x0C, BLOB = 0x0D, FMTMEMO = 0x0E, OLE = 0x0F;
    private static final int GRAPHIC = 0x10, TIME = 0x14, TIMESTAMP = 0x15;
    private static final int AUTOINC = 0x16, BCD = 0x17, BYTES = 0x18;

    /** Onde começam os pares (tipo, tamanho) no cabeçalho das versões 4.0+. */
    private static final int DESCRITORES = 0x78;
    /** Os 10 últimos bytes de um campo memo são o descritor; o que vem antes é texto curto. */
    private static final int DESCRITOR_MEMO = 10;
    /** Cabeçalho de um bloco de dados: próximo, anterior e bytes usados. */
    private static final int CABECALHO_BLOCO = 6;
    /** Cabeçalho de um bloco de memo que guarda um blob sozinho (tipo 2). */
    private static final int CABECALHO_MEMO_INTEIRO = 9;
    /** Diretório de um bloco de memo com vários blobs pequenos (tipo 3). */
    private static final int DIRETORIO_MEMO = 12, ENTRADA_MEMO = 5;
    /** Intervalo de data que um PDV legado pode ter gravado: 01/01/1900 a 31/12/2199. */
    private static final long DIAS_MIN = 693596L;   // 1900-01-01
    private static final long DIAS_MAX = 803168L;   // 2199-12-31

    private TabelaParadox() {}

    /**
     * Lê a tabela inteira.
     *
     * @param arquivo o {@code .DB}; o {@code .MB} de mesmo nome é procurado ao lado
     * @return uma linha por registro, com o nome do campo como veio no cabeçalho
     */
    public static List<Map<String, Object>> ler(File arquivo) throws IOException {
        byte[] d = Files.readAllBytes(arquivo.toPath());
        if (d.length < DESCRITORES) {
            throw new IOException("arquivo pequeno demais para ser uma tabela Paradox");
        }

        int recordSize = u16(d, 0x00);
        int headerSize = u16(d, 0x02);
        int maxTableSize = d[0x05] & 0xFF;
        int numRecords = i32le(d, 0x06);
        int primeiroBloco = u16(d, 0x0E);
        int numCampos = u16(d, 0x21);

        if (recordSize <= 0 || headerSize <= 0 || numCampos <= 0 || maxTableSize <= 0) {
            throw new IOException("cabecalho Paradox invalido em " + arquivo.getName());
        }

        int[] tipos = new int[numCampos];
        int[] tamanhos = new int[numCampos];
        int soma = 0;
        for (int i = 0; i < numCampos; i++) {
            tipos[i] = d[DESCRITORES + i * 2] & 0xFF;
            tamanhos[i] = d[DESCRITORES + i * 2 + 1] & 0xFF;
            soma += tamanhos[i];
        }
        // A soma dos campos tem que dar o tamanho do registro. Se não der, os descritores
        // não estão onde se espera e seguir adiante produziria lixo em silêncio.
        if (soma != recordSize) {
            throw new IOException("os campos de " + arquivo.getName() + " somam " + soma
                    + " e o registro tem " + recordSize + ": formato nao reconhecido");
        }

        String[] nomes = nomesDosCampos(d, headerSize, numCampos);
        byte[] memo = lerMemo(arquivo);

        List<Map<String, Object>> linhas = new ArrayList<Map<String, Object>>(
                Math.max(16, Math.min(numRecords, 100000)));
        int bloco = maxTableSize * 1024;

        Set<Integer> vistos = new HashSet<Integer>();
        int nb = primeiroBloco;
        while (nb > 0 && vistos.add(Integer.valueOf(nb))) {
            int ini = headerSize + (nb - 1) * bloco;
            if (ini < 0 || ini + CABECALHO_BLOCO > d.length) break;
            int proximo = u16(d, ini);
            int usados = (short) u16(d, ini + 4);
            nb = proximo;
            if (usados < 0) continue;              // bloco vazio
            int quantos = usados / recordSize + 1;
            for (int r = 0; r < quantos; r++) {
                int p = ini + CABECALHO_BLOCO + r * recordSize;
                if (p + recordSize > d.length) break;
                linhas.add(registro(d, p, tipos, tamanhos, nomes, memo));
            }
        }

        if (linhas.size() != numRecords) {
            LOG.warning("[Paradox] " + arquivo.getName() + ": cabecalho diz " + numRecords
                      + " registro(s) e a cadeia de blocos deu " + linhas.size() + ".");
        }
        return linhas;
    }

    /** Quantos registros o cabeçalho declara — para conferir sem ler o arquivo todo. */
    public static int contar(File arquivo) throws IOException {
        byte[] cab = new byte[0x24];
        try (java.io.InputStream in = Files.newInputStream(arquivo.toPath())) {
            int lidos = 0;
            while (lidos < cab.length) {
                int n = in.read(cab, lidos, cab.length - lidos);
                if (n < 0) break;
                lidos += n;
            }
        }
        return i32le(cab, 0x06);
    }

    // ── Cabeçalho ───────────────────────────────────────────────────────────

    /**
     * Os nomes dos campos.
     *
     * <p>Ficam no fim do cabeçalho, em ASCII terminado em zero, depois dos ponteiros. O último
     * texto do cabeçalho é o nome da ordenação ({@code ANSII850}), então os nomes são as
     * {@code numCampos} cadeias logo antes dele.
     */
    private static String[] nomesDosCampos(byte[] d, int headerSize, int numCampos) {
        List<String> textos = new ArrayList<String>();
        int ini = -1;
        int limite = Math.min(headerSize, d.length);
        for (int i = DESCRITORES; i < limite; i++) {
            int c = d[i] & 0xFF;
            boolean legivel = c >= 0x20 && c <= 0x7E;
            if (legivel && ini < 0) {
                ini = i;
            } else if (!legivel && ini >= 0) {
                if (i - ini >= 2) textos.add(new String(d, ini, i - ini, java.nio.charset.StandardCharsets.US_ASCII));
                ini = -1;
            }
        }
        String[] nomes = new String[numCampos];
        int fim = textos.size() - 1;               // a última é o nome da ordenação
        for (int i = 0; i < numCampos; i++) {
            int idx = fim - numCampos + i;
            nomes[i] = (idx >= 0 && idx < textos.size()) ? textos.get(idx) : ("CAMPO" + (i + 1));
        }
        return nomes;
    }

    // ── Registro ────────────────────────────────────────────────────────────

    private static Map<String, Object> registro(byte[] d, int p, int[] tipos, int[] tamanhos,
                                                String[] nomes, byte[] memo) {
        Map<String, Object> linha = new LinkedHashMap<String, Object>();
        for (int i = 0; i < tipos.length; i++) {
            linha.put(nomes[i], valor(d, p, tipos[i], tamanhos[i], memo));
            p += tamanhos[i];
        }
        return linha;
    }

    private static Object valor(byte[] d, int p, int tipo, int tam, byte[] memo) {
        switch (tipo) {
            case ALPHA:
                return texto(d, p, tam);
            case SHORT: case LONG: case AUTOINC: {
                Long n = inteiro(d, p, tam);
                return n == null ? null : Double.valueOf(n.doubleValue());
            }
            case NUMBER: case CURRENCY:
                return real(d, p);
            case DATE: {
                Long n = inteiro(d, p, tam);
                return (n == null || n.longValue() <= 0) ? "" : data(n.longValue());
            }
            case LOGICAL: {
                int b = d[p] & 0xFF;
                return b == 0 ? null : Boolean.valueOf((b & 0x7F) != 0);
            }
            case MEMO: case FMTMEMO:
                return memoDe(d, p, tam, memo);
            case BLOB: case OLE: case GRAPHIC: case BYTES: case TIME: case TIMESTAMP: case BCD:
            default:
                return "";
        }
    }

    /** Alpha: largura fixa, completado com espaço ou zero à direita. */
    private static String texto(byte[] d, int p, int tam) {
        int fim = p + tam;
        while (fim > p && (d[fim - 1] == 0 || d[fim - 1] == ' ')) fim--;
        if (fim <= p) return "";
        try {
            return new String(d, p, fim - p, CHARSET).trim();
        } catch (java.io.UnsupportedEncodingException e) {
            return new String(d, p, fim - p).trim();
        }
    }

    /**
     * Short/Long/AutoInc: big-endian com o <b>bit de sinal invertido</b> — é assim que o
     * Paradox consegue ordenar o índice comparando os bytes crus. Campo todo zerado é nulo.
     */
    static Long inteiro(byte[] d, int p, int tam) {
        boolean zerado = true;
        long v = 0;
        for (int i = 0; i < tam; i++) {
            int b = d[p + i] & 0xFF;
            if (b != 0) zerado = false;
            v = (v << 8) | b;
        }
        if (zerado) return null;
        long topo = 1L << (tam * 8 - 1);
        return Long.valueOf(v - topo);
    }

    /**
     * Number/Currency: {@code double} big-endian pelo mesmo truque de ordenação — positivo
     * tem só o bit alto ligado a mais, negativo vem com <b>todos</b> os bits invertidos.
     */
    static Double real(byte[] d, int p) {
        boolean zerado = true;
        byte[] b = new byte[8];
        for (int i = 0; i < 8; i++) {
            b[i] = d[p + i];
            if (b[i] != 0) zerado = false;
        }
        if (zerado) return null;
        if ((b[0] & 0x80) != 0) {
            b[0] = (byte) (b[0] ^ 0x80);
        } else {
            for (int i = 0; i < 8; i++) b[i] = (byte) (~b[i] & 0xFF);
        }
        long bits = 0;
        for (int i = 0; i < 8; i++) bits = (bits << 8) | (b[i] & 0xFF);
        double v = Double.longBitsToDouble(bits);
        return (Double.isNaN(v) || Double.isInfinite(v)) ? null : Double.valueOf(v);
    }

    /**
     * Data: dias contados com 0001-01-01 valendo 1, como o "ordinal" do calendário.
     *
     * <p>Fora de um intervalo plausível devolve vazio. Um campo com lixo não estoura o
     * {@code plusDays} — ele devolve um ano como {@code -273790}, que seguiria caminho
     * adentro e só apareceria lá na frente como data impossível no cadastro do cliente.
     */
    static String data(long dias) {
        if (dias < DIAS_MIN || dias > DIAS_MAX) return "";
        try {
            return LocalDate.of(1, 1, 1).plusDays(dias - 1).toString();
        } catch (RuntimeException e) {
            return "";
        }
    }

    // ── Memo (.MB) ──────────────────────────────────────────────────────────

    private static byte[] lerMemo(File db) {
        String nome = db.getName();
        String base = nome.substring(0, nome.lastIndexOf('.'));
        for (String ext : new String[]{ ".MB", ".mb", ".Mb", ".mB" }) {
            File f = new File(db.getParentFile(), base + ext);
            if (f.isFile()) {
                try {
                    return Files.readAllBytes(f.toPath());
                } catch (IOException e) {
                    LOG.warning("[Paradox] nao consegui ler o memo " + f.getName() + ": " + e.getMessage());
                    return null;
                }
            }
        }
        return null;
    }

    /**
     * O campo memo do registro guarda um descritor de 10 bytes no fim (posição no
     * {@code .MB}, tamanho e número de modificação) e, nos bytes anteriores, o próprio texto
     * quando ele é curto o bastante para caber ali.
     */
    private static String memoDe(byte[] d, int p, int tam, byte[] mb) {
        if (tam < DESCRITOR_MEMO) return "";
        int inicioDescritor = p + tam - DESCRITOR_MEMO;
        long posicao = u32le(d, inicioDescritor);
        int comprimento = i32le(d, inicioDescritor + 4);
        if (comprimento <= 0) return "";

        int cabeNoRegistro = tam - DESCRITOR_MEMO;
        if (comprimento <= cabeNoRegistro) {
            return decodificar(d, p, comprimento);
        }
        if (mb == null) return "";

        int bloco = (int) (posicao & 0xFFFFFF00L);
        int indice = (int) (posicao & 0xFFL);
        if (bloco < 0 || bloco >= mb.length) return "";

        int tipo = mb[bloco] & 0xFF;
        int inicio;
        if (tipo == 2) {
            // O bloco (ou a sequência de blocos) é inteiro deste blob.
            inicio = bloco + CABECALHO_MEMO_INTEIRO;
        } else if (tipo == 3) {
            // Vários blobs pequenos no mesmo bloco, achados por um diretório. Só o
            // deslocamento interessa: o tamanho verdadeiro veio no descritor do registro,
            // e o do diretório é arredondado de 16 em 16 bytes.
            int e = bloco + DIRETORIO_MEMO + indice * ENTRADA_MEMO;
            if (e + ENTRADA_MEMO > mb.length) return "";
            inicio = bloco + (mb[e] & 0xFF) * 16;
        } else {
            return "";
        }
        if (inicio < 0 || inicio >= mb.length) return "";
        return decodificar(mb, inicio, Math.min(comprimento, mb.length - inicio));
    }

    private static String decodificar(byte[] b, int p, int tam) {
        if (tam <= 0) return "";
        try {
            return new String(b, p, tam, CHARSET).trim();
        } catch (java.io.UnsupportedEncodingException e) {
            return new String(b, p, tam).trim();
        }
    }

    // ── Bytes ───────────────────────────────────────────────────────────────

    private static int u16(byte[] d, int p) {
        return (d[p] & 0xFF) | ((d[p + 1] & 0xFF) << 8);
    }

    private static int i32le(byte[] d, int p) {
        return (d[p] & 0xFF) | ((d[p + 1] & 0xFF) << 8)
             | ((d[p + 2] & 0xFF) << 16) | ((d[p + 3] & 0xFF) << 24);
    }

    private static long u32le(byte[] d, int p) {
        return i32le(d, p) & 0xFFFFFFFFL;
    }
}

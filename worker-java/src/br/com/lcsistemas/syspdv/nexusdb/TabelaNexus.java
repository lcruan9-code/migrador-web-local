package br.com.lcsistemas.syspdv.nexusdb;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.time.LocalDate;
import java.util.logging.Logger;

/**
 * Leitor de uma tabela <b>NexusDB</b> ({@code .nx1}) — o banco do sistema NEX.
 *
 * <p>Não existe driver JDBC livre para NexusDB e o cliente não entrega dump: o que chega é a
 * pasta {@code Dados} com um arquivo por tabela. O formato foi medido nos arquivos do cliente
 * (out/2026) e é lido aqui direto do disco, sem servidor nenhum.
 *
 * <h3>O formato</h3>
 * <ul>
 *   <li>o arquivo começa com {@code NX!2} e traz, logo depois, o <b>dicionário de campos</b>
 *       serializado em texto claro: um {@code TnxFieldDescriptor} por campo, com nome, tipo,
 *       tamanho declarado, ordinal, <b>offset dentro do registro</b> e tamanho em bytes;</li>
 *   <li>o arquivo é dividido em <b>blocos de 4096 bytes</b>, cada um com uma assinatura:
 *       {@code NXDH} = dados, {@code NXIH} = índice, {@code NXSH} = stream,
 *       {@code NXHD}/{@code NXHM} = heap de blob. Só os NXDH interessam;</li>
 *   <li>num bloco de dados os registros ficam <b>no fim</b>: o passo entre eles (o "slot") é o
 *       tamanho do registro arredondado, e o primeiro começa em
 *       {@code 4092 - registros_por_bloco * slot}.</li>
 * </ul>
 *
 * <p><b>O slot é deduzido, não lido.</b> Ele não está escrito em lugar óbvio do header, e somar
 * os tamanhos do dicionário é frágil: um único campo que o parser não entenda desalinha o
 * registro inteiro e o resultado vira lixo convincente. Então o leitor testa os múltiplos de 32
 * e fica com o layout em que <b>todos</b> os slots do bloco têm registro plausível — ID válido e
 * algum texto legível. Nos arquivos de referência: Cliente 2.016 (2 por bloco), Produto 3.072
 * (1 por bloco), ncm 1.056 (3 por bloco).
 */
public final class TabelaNexus implements AutoCloseable {

    private static final Logger LOG = Logger.getLogger(TabelaNexus.class.getName());

    /** Tamanho do bloco. Vale para todos os arquivos do cliente; o header confirma (0x0FFC). */
    static final int BLOCO = 4096;
    /** Os últimos bytes do bloco não são usados por registro. */
    static final int RESERVA_FIM = 4;
    /** Cabeçalho do bloco de dados (assinatura, número, vizinhos). */
    static final int HEADER_BLOCO = 60;

    private static final byte[] ASSINATURA_DADOS = { 'N', 'X', 'D', 'H' };
    private static final String MARCA_CAMPO = "TnxFieldDescriptor";
    /** O dicionário fica no começo; ler tudo seria carregar o arquivo inteiro à toa. */
    private static final int BYTES_DICIONARIO = 1_200_000;
    /** Um ID acima disso não é registro: é lixo lido de uma área que não é de dados. */
    private static final int ID_MAXIMO = 10_000_000;
    /** Dia 1 do calendário do NexusDB. */
    private static final LocalDate BASE_NEXUS = LocalDate.of(1, 1, 1);
    private static final double MS_POR_DIA = 86_400_000.0;

    private final String caminho;
    private final RandomAccessFile arquivo;
    private final List<Campo> campos;
    private final List<Integer> blocosDeDados;
    private final int slot, porBloco, inicio;

    /** Um campo do dicionário. */
    public static final class Campo {
        public final String nome, tipo;
        public final int offset, bytes;
        Campo(String nome, String tipo, int offset, int bytes) {
            this.nome = nome; this.tipo = tipo; this.offset = offset; this.bytes = bytes;
        }
        @Override public String toString() { return nome + " " + tipo + "@" + offset + "+" + bytes; }
    }

    private TabelaNexus(String caminho, RandomAccessFile arquivo, List<Campo> campos,
                        List<Integer> blocos, int[] geometria) {
        this.caminho = caminho; this.arquivo = arquivo; this.campos = campos;
        this.blocosDeDados = blocos;
        this.slot = geometria[0]; this.porBloco = geometria[1]; this.inicio = geometria[2];
    }

    /** Abre a tabela e descobre o layout; devolve null quando o arquivo não é uma tabela NexusDB. */
    public static TabelaNexus abrir(String caminho) throws IOException {
        RandomAccessFile f = new RandomAccessFile(caminho, "r");
        try {
            byte[] cabeca = new byte[4];
            f.readFully(cabeca);
            if (!(cabeca[0] == 'N' && cabeca[1] == 'X' && cabeca[2] == '!')) {
                f.close();
                LOG.warning("[TabelaNexus] " + caminho + " nao comeca com NX! — ignorado.");
                return null;
            }
            List<Campo> campos = lerDicionario(f);
            if (campos.isEmpty()) { f.close(); return null; }

            List<Integer> blocos = blocosDeDados(f);
            int[] geo = descobrirGeometria(f, blocos, campos);
            if (geo == null) {
                // Tabela sem nenhum registro reconhecivel: no banco do cliente sao as de apoio
                // que vieram vazias (CFOP, bancos, cst_csosn_ent...). A tabela existe, so' nao
                // tem o que ler — devolver null aqui faria o chamador achar que o arquivo e'
                // invalido.
                LOG.info("[TabelaNexus] " + caminho + ": sem registros (tabela vazia).");
                return new TabelaNexus(caminho, f, campos, blocos, new int[]{ 0, 0, 0 });
            }
            LOG.info("[TabelaNexus] " + caminho + ": " + campos.size() + " campo(s), "
                + blocos.size() + " bloco(s) de dados, slot=" + geo[0] + " x" + geo[1]
                + " a partir de " + geo[2]);
            return new TabelaNexus(caminho, f, campos, blocos, geo);
        } catch (IOException e) {
            f.close();
            throw e;
        }
    }

    public List<Campo> campos() { return campos; }

    public Campo campo(String nome) {
        for (Campo c : campos) if (c.nome.equalsIgnoreCase(nome)) return c;
        return null;
    }

    /** Quantos registros o arquivo pode conter no layout detectado. */
    public int capacidade() { return blocosDeDados.size() * porBloco; }

    /**
     * Lê todos os registros vivos.
     *
     * <p>Cada registro é um mapa {@code nome do campo → valor} (String, Integer, Long, Double,
     * Boolean ou {@code null}). Campos que o leitor ainda não converte (GUID, blob, data) ficam
     * de fora do mapa — o que importa para a migração está coberto.
     */
    public List<Map<String, Object>> lerTudo() throws IOException {
        List<Map<String, Object>> linhas = new ArrayList<Map<String, Object>>();
        byte[] bloco = new byte[BLOCO];
        for (Integer pg : blocosDeDados) {
            arquivo.seek((long) pg.intValue() * BLOCO);
            arquivo.readFully(bloco);
            for (int k = 0; k < porBloco; k++) {
                int p = inicio + k * slot;
                if (p + 4 > BLOCO) break;
                if (!pareceRegistro(bloco, p)) continue;
                linhas.add(registro(bloco, p));
            }
        }
        return linhas;
    }

    private Map<String, Object> registro(byte[] b, int p) {
        Map<String, Object> reg = new LinkedHashMap<String, Object>();
        for (Campo c : campos) {
            int pos = p + c.offset;
            if (pos + c.bytes > BLOCO) continue;
            Object v = valor(b, pos, c);
            if (v != null) reg.put(c.nome, v);
        }
        return reg;
    }

    // ── layout ───────────────────────────────────────────────────────────────

    private static List<Integer> blocosDeDados(RandomAccessFile f) throws IOException {
        List<Integer> out = new ArrayList<Integer>();
        long total = f.length() / BLOCO;
        byte[] marca = new byte[4];
        for (int i = 0; i < total; i++) {
            f.seek((long) i * BLOCO);
            f.readFully(marca);
            if (marca[0] == ASSINATURA_DADOS[0] && marca[1] == ASSINATURA_DADOS[1]
                && marca[2] == ASSINATURA_DADOS[2] && marca[3] == ASSINATURA_DADOS[3]) {
                out.add(Integer.valueOf(i));
            }
        }
        return out;
    }

    /** Testa os slots possíveis e devolve {slot, registros por bloco, offset do primeiro}. */
    private static int[] descobrirGeometria(RandomAccessFile f, List<Integer> blocos,
                                            List<Campo> campos) throws IOException {
        if (blocos.isEmpty()) return null;
        int amostra = Math.min(200, blocos.size());
        byte[][] paginas = new byte[amostra][BLOCO];
        for (int i = 0; i < amostra; i++) {
            f.seek((long) blocos.get(i).intValue() * BLOCO);
            f.readFully(paginas[i]);
        }

        int[] melhor = null;
        int melhorBons = 0;
        boolean melhorExato = false;
        for (int slot = 32; slot <= BLOCO - RESERVA_FIM - HEADER_BLOCO; slot += 32) {
            int n = (BLOCO - RESERVA_FIM - HEADER_BLOCO) / slot;
            if (n < 1) break;
            int inicio = BLOCO - RESERVA_FIM - n * slot;
            int bons = 0, total = 0;
            for (byte[] pagina : paginas) {
                for (int k = 0; k < n; k++) {
                    total++;
                    if (pareceRegistro(pagina, inicio + k * slot, campos)) bons++;
                }
            }
            if (bons == 0) continue;
            boolean exato = bons * 10 >= total * 9;          // nenhum slot morto no bloco
            if ((exato && !melhorExato) || (exato == melhorExato && bons > melhorBons)) {
                melhor = new int[]{ slot, n, inicio };
                melhorBons = bons;
                melhorExato = exato;
            }
        }
        return melhor;
    }

    private boolean pareceRegistro(byte[] b, int p) { return pareceRegistro(b, p, campos); }

    /**
     * Registro vivo = ID plausível e algum texto legível.
     *
     * <p>É o que separa dado de sobra: slot nunca usado, registro apagado e área de índice lida
     * por engano caem todos aqui.
     */
    private static boolean pareceRegistro(byte[] b, int p, List<Campo> campos) {
        if (p < 0 || p + 4 > b.length) return false;
        // A maioria das tabelas abre com um contador, e ele e' o filtro mais barato — mas nao
        // todas (ha' tabela que comeca por texto ou GUID). Quando o primeiro campo nao for
        // contador, quem decide e' so' o texto.
        if (temContadorNoInicio(campos)) {
            int id = lerInt(b, p);
            if (id <= 0 || id > ID_MAXIMO) return false;
        }
        int olhados = 0;
        for (Campo c : campos) {
            if (!ehTexto(c.tipo) || c.bytes < 12 || c.offset > 2500) continue;
            if (p + c.offset + c.bytes > b.length) continue;
            String s = "nxtWideString".equals(c.tipo)
                ? wide(b, p + c.offset, c.bytes) : curto(b, p + c.offset, c.bytes);
            if (legivel(s)) return true;
            if (++olhados >= 6) break;
        }
        return false;
    }

    private static boolean temContadorNoInicio(List<Campo> campos) {
        for (Campo c : campos) {
            if (c.offset != 0) continue;
            return "nxtAutoInc".equals(c.tipo) || "nxtWord32".equals(c.tipo)
                || "nxtInt32".equals(c.tipo);
        }
        return false;
    }

    static boolean legivel(String s) {
        if (s == null || s.length() < 2) return false;
        int bons = 0;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c < 128 && (Character.isLetterOrDigit(c) || " .,-/()&%+'".indexOf(c) >= 0)) bons++;
        }
        return bons * 100 >= s.length() * 85;
    }

    // ── dicionário ───────────────────────────────────────────────────────────

    /**
     * Lê os descritores de campo do header.
     *
     * <p>O stream é serializado no estilo Delphi: {@code 0x06 <tam> <texto>} para string curta,
     * {@code 0x02 <b>} / {@code 0x03 <w>} / {@code 0x04 <dw>} para inteiros. Depois do nome e do
     * tipo vem a sequência de números em que interessam o 6º (offset) e o 7º (tamanho em bytes).
     */
    static List<Campo> lerDicionario(RandomAccessFile f) throws IOException {
        int tamanho = (int) Math.min(BYTES_DICIONARIO, f.length());
        byte[] d = new byte[tamanho];
        f.seek(0);
        f.readFully(d);

        List<Campo> out = new ArrayList<Campo>();
        byte[] marca = MARCA_CAMPO.getBytes(Charset.forName("ISO-8859-1"));
        int pos = 0;
        while (true) {
            int j = indiceDe(d, marca, pos);
            if (j < 0) break;
            int p = j + marca.length;
            String nome = strCurta(d, p);
            if (nome == null) { pos = p; continue; }
            p += 2 + nome.length();
            if (p < d.length && (d[p] & 0xFF) == 0x12) p += 5;
            String tipo = strCurta(d, p);
            if (tipo == null) { pos = p; continue; }
            p += 2 + tipo.length();

            int[] nums = new int[10];
            int q = 0, achados = 0;
            while (q < 48 && p + q + 4 < d.length && achados < nums.length) {
                int t = d[p + q] & 0xFF;
                if (t == 0x02) { nums[achados++] = d[p + q + 1] & 0xFF; q += 2; }
                else if (t == 0x03) { nums[achados++] = (d[p + q + 1] & 0xFF) | ((d[p + q + 2] & 0xFF) << 8); q += 3; }
                else if (t == 0x04) { nums[achados++] = lerInt(d, p + q + 1); q += 5; }
                else q++;
            }
            if (achados >= 7) out.add(new Campo(nome, tipo, nums[5], nums[6]));
            pos = p;
        }
        return out;
    }

    /** {@code 0x06 <tam> <bytes>} — a string curta do stream. */
    private static String strCurta(byte[] d, int p) {
        if (p + 1 >= d.length || (d[p] & 0xFF) != 0x06) return null;
        int len = d[p + 1] & 0xFF;
        if (p + 2 + len > d.length) return null;
        return new String(d, p + 2, len, Charset.forName("ISO-8859-1"));
    }

    private static int indiceDe(byte[] onde, byte[] oque, int de) {
        outer:
        for (int i = Math.max(0, de); i <= onde.length - oque.length; i++) {
            for (int k = 0; k < oque.length; k++) if (onde[i + k] != oque[k]) continue outer;
            return i;
        }
        return -1;
    }

    // ── valores ──────────────────────────────────────────────────────────────

    private static boolean ehTexto(String tipo) {
        return "nxtWideString".equals(tipo) || "nxtNullString".equals(tipo)
            || "nxtShortString".equals(tipo) || "nxtWideShortString".equals(tipo);
    }

    static Object valor(byte[] b, int p, Campo c) {
        String t = c.tipo;
        if ("nxtWideString".equals(t)) return wide(b, p, c.bytes);
        if (ehTexto(t)) return curto(b, p, c.bytes);
        if ("nxtAutoInc".equals(t) || "nxtWord32".equals(t) || "nxtInt32".equals(t))
            return Integer.valueOf(lerInt(b, p));
        if ("nxtWord16".equals(t) || "nxtInt16".equals(t))
            return Integer.valueOf((b[p] & 0xFF) | ((b[p + 1] & 0xFF) << 8));
        if ("nxtByte".equals(t) || "nxtInt8".equals(t) || "nxtWord8".equals(t))
            return Integer.valueOf(b[p] & 0xFF);
        if ("nxtBoolean".equals(t)) return Boolean.valueOf(b[p] != 0);
        if ("nxtCurrency".equals(t)) return Double.valueOf(lerLong(b, p) / 10000.0);
        if ("nxtDouble".equals(t))
            return Double.valueOf(ByteBuffer.wrap(b, p, 8).order(ByteOrder.LITTLE_ENDIAN).getDouble());
        if ("nxtSingle".equals(t))
            return Double.valueOf(ByteBuffer.wrap(b, p, 4).order(ByteOrder.LITTLE_ENDIAN).getFloat());
        if ("nxtInt64".equals(t) || "nxtWord64".equals(t)) return Long.valueOf(lerLong(b, p));
        if ("nxtDate".equals(t)) return data(lerInt(b, p));
        if ("nxtDateTime".equals(t) || "nxtTimeStamp".equals(t)) {
            double ms = ByteBuffer.wrap(b, p, 8).order(ByteOrder.LITTLE_ENDIAN).getDouble();
            return data((int) Math.floor(ms / MS_POR_DIA));
        }
        if ("nxtGuid".equals(t)) return guid(b, p);
        return null;
    }

    /**
     * Data do NexusDB &rarr; {@code yyyy-MM-dd}.
     *
     * <p><b>Não é o TDateTime do Delphi</b> (dias desde 30/12/1899), que seria o palpite óbvio
     * num banco feito em Delphi: {@code nxtDate} conta os dias desde <b>01/01/0001</b> e
     * {@code nxtDateTime} guarda <b>milissegundos</b> da mesma origem, em ponto flutuante. Foi
     * medido no contas a pagar do cliente: o vencimento 738.626 é 16/04/2023 — pela conta do
     * Delphi daria o ano 3921.
     *
     * <p>Fora de 1900-2100 vira null: campo zerado e lixo de bloco caem aí.
     */
    static String data(int dias) {
        if (dias <= 0) return null;
        LocalDate d = BASE_NEXUS.plusDays(dias - 1L);
        if (d.getYear() < 1900 || d.getYear() > 2100) return null;
        return d.toString();
    }

    /** GUID do NexusDB no formato canônico — é a chave que liga produto a categoria/marca. */
    static String guid(byte[] b, int p) {
        long d1 = lerInt(b, p) & 0xFFFFFFFFL;
        int d2 = (b[p + 4] & 0xFF) | ((b[p + 5] & 0xFF) << 8);
        int d3 = (b[p + 6] & 0xFF) | ((b[p + 7] & 0xFF) << 8);
        StringBuilder sb = new StringBuilder(36);
        sb.append(String.format("%08x-%04x-%04x-", Long.valueOf(d1), Integer.valueOf(d2),
                                Integer.valueOf(d3)));
        for (int i = 8; i < 16; i++) {
            sb.append(String.format("%02x", Integer.valueOf(b[p + i] & 0xFF)));
            if (i == 9) sb.append('-');
        }
        String g = sb.toString();
        return "00000000-0000-0000-0000-000000000000".equals(g) ? null : g;
    }

    /** UTF-16LE terminado em zero. */
    static String wide(byte[] b, int p, int nbytes) {
        int fim = p;
        int limite = Math.min(b.length - 1, p + nbytes - 1);
        while (fim < limite && !(b[fim] == 0 && b[fim + 1] == 0)) fim += 2;
        return new String(b, p, fim - p, Charset.forName("UTF-16LE")).trim();
    }

    /** Texto de 1 byte terminado em zero. */
    static String curto(byte[] b, int p, int nbytes) {
        int fim = p;
        int limite = Math.min(b.length, p + nbytes);
        while (fim < limite && b[fim] != 0) fim++;
        return new String(b, p, fim - p, Charset.forName("ISO-8859-1")).trim();
    }

    static int lerInt(byte[] b, int p) {
        return (b[p] & 0xFF) | ((b[p + 1] & 0xFF) << 8) | ((b[p + 2] & 0xFF) << 16)
             | ((b[p + 3] & 0xFF) << 24);
    }

    static long lerLong(byte[] b, int p) {
        return (lerInt(b, p) & 0xFFFFFFFFL) | ((long) lerInt(b, p + 4) << 32);
    }

    @Override public void close() throws IOException { arquivo.close(); }

    @Override public String toString() { return "TabelaNexus(" + caminho + ")"; }
}

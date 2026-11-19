package br.com.lcsistemas.syspdv.mdf2000;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Lê um arquivo {@code .MDF} de <b>SQL Server 2000</b> direto do disco, sem anexar o banco.
 *
 * <p><b>Por que isto existe.</b> Em 19/11/2026 chegou a base de um cliente com
 * {@code dbi_version = 539} — SQL Server 2000. O piso de <i>attach</i> do SQL Server 2017+
 * (as únicas imagens que a Microsoft publica para Linux) é <b>655</b>, que é o 2008; o último
 * motor capaz de abrir um 539 é o SQL Server 2008 R2, que não existe em container. O
 * {@code DetectorMdf.antigoDemais(539)} recusava o arquivo na porta de entrada e a migração
 * morria antes de começar. A alternativa seria instalar um SQL Server 2008 na máquina de quem
 * publica — invasivo, e inútil no servidor.
 *
 * <p>A saída é a mesma que o projeto já usa para Paradox, NexusDB e DBF: ler o arquivo. O
 * formato de página do SQL Server 2000 é o de hoje — página de 8 KB, cabeçalho de 96 bytes,
 * array de slots no fim lido de trás para frente — e o catálogo mora em tabelas comuns:
 * {@code sysobjects} é o objeto 1 e {@code syscolumns} é o 3.
 *
 * <p><b>O layout do {@code syscolumns} foi MEDIDO</b>, não deduzido de documentação: a parte
 * fixa tem 42 bytes e os campos que interessam estão em
 * {@code [0:4] id · [6] type · [8:10] length · [10] prec · [11] escala · [12:14] colid ·
 * [14:16] xoffset}. A prova de que está certo é o {@code xoffset} crescer exatamente pela soma
 * dos {@code length} (46+9=55, 55+9=64, 64+5=69, ...) nas 113 colunas da tabela de produto da
 * base real.
 *
 * <p>A API é de propósito igual à do {@code BancoDbf}, para os steps não precisarem saber de
 * que arquivo vieram os dados.
 */
public class BancoMdf {

    private static final Logger LOG = Logger.getLogger(BancoMdf.class.getName());

    static final int TAM_PAGINA = 8192;
    static final int CABECALHO = 96;

    /** Objeto 1 do catálogo: o {@code sysobjects}. */
    private static final int OBJ_SYSOBJECTS = 1;
    /** Objeto 3 do catálogo: o {@code syscolumns}. */
    private static final int OBJ_SYSCOLUMNS = 3;
    /** No SQL Server 2000 o id de objeto de usuário fica acima de 100. */
    private static final int PRIMEIRO_ID_DE_USUARIO = 100;

    /** Uma coluna, como o {@code syscolumns} a descreve. */
    public static final class Coluna {
        public final String nome;
        public final int tipo;
        public final int tamanho;
        public final int escala;
        public final int colid;
        /** Posição no REGISTRO (conta os 4 bytes de cabeçalho). <= 0 significa tamanho variável. */
        public final int offset;

        Coluna(String nome, int tipo, int tamanho, int escala, int colid, int offset) {
            this.nome = nome; this.tipo = tipo; this.tamanho = tamanho;
            this.escala = escala; this.colid = colid; this.offset = offset;
        }
        public boolean ehVariavel() { return offset <= 0; }
    }

    private final File arquivo;
    private final Map<String, Integer> idPorTabela = new LinkedHashMap<String, Integer>();
    private final Map<Integer, List<Coluna>> colunasPorId = new HashMap<Integer, List<Coluna>>();
    private final Map<String, List<Map<String, Object>>> cache =
        new HashMap<String, List<Map<String, Object>>>();

    private BancoMdf(File arquivo) { this.arquivo = arquivo; }

    /** Abre o .MDF e lê o catálogo. O arquivo fica fechado entre as leituras. */
    public static BancoMdf abrir(String caminho) {
        File f = new File(caminho);
        if (!f.isFile()) throw new IllegalArgumentException("MDF não encontrado: " + caminho);
        BancoMdf b = new BancoMdf(f);
        b.lerCatalogo();
        return b;
    }

    public List<String> tabelas() {
        List<String> nomes = new ArrayList<String>(idPorTabela.keySet());
        Collections.sort(nomes);
        return nomes;
    }

    public boolean tem(String tabela) { return idPorTabela.containsKey(chave(tabela)); }

    /** Colunas da tabela, na ordem do {@code colid}. Vazio se a tabela não existir. */
    public List<Coluna> colunas(String tabela) {
        Integer id = idPorTabela.get(chave(tabela));
        if (id == null) return Collections.emptyList();
        List<Coluna> c = colunasPorId.get(id);
        return c == null ? Collections.<Coluna>emptyList() : c;
    }

    /** Lê a tabela inteira. O resultado fica em cache até {@link #esquecer(String)}. */
    public List<Map<String, Object>> ler(String tabela) {
        String k = chave(tabela);
        List<Map<String, Object>> pronto = cache.get(k);
        if (pronto != null) return pronto;

        Integer id = idPorTabela.get(k);
        if (id == null) {
            LOG.warning("[BancoMdf] tabela não existe no MDF: " + tabela);
            return Collections.emptyList();
        }
        List<Coluna> cols = colunasPorId.get(id);
        if (cols == null || cols.isEmpty()) return Collections.emptyList();

        List<Map<String, Object>> linhas = new ArrayList<Map<String, Object>>();
        RandomAccessFile raf = null;
        try {
            raf = new RandomAccessFile(arquivo, "r");
            byte[] pg = new byte[TAM_PAGINA];
            long total = raf.length() / TAM_PAGINA;
            for (long p = 0; p < total; p++) {
                raf.seek(p * TAM_PAGINA);
                raf.readFully(pg);
                if ((pg[1] & 0xFF) != 1) continue;              // só página de dados
                if (u32(pg, 0x18) != id) continue;
                int slots = u16(pg, 0x16);
                if (slots <= 0 || slots > 1000) continue;
                for (byte[] reg : registros(pg, slots)) {
                    Map<String, Object> linha = decodificar(reg, cols);
                    if (linha != null) linhas.add(linha);
                }
            }
        } catch (IOException e) {
            LOG.warning("[BancoMdf] erro lendo " + tabela + ": " + e.getMessage());
        } finally {
            fechar(raf);
        }
        cache.put(k, linhas);
        return linhas;
    }

    /** Devolve a memória de uma tabela já lida. */
    public void esquecer(String tabela) { cache.remove(chave(tabela)); }

    /* ─── catálogo ─────────────────────────────────────────────────────────── */

    private void lerCatalogo() {
        Map<Integer, String> nomePorId = new HashMap<Integer, String>();
        Map<Integer, Map<Integer, Coluna>> porId = new HashMap<Integer, Map<Integer, Coluna>>();

        RandomAccessFile raf = null;
        try {
            raf = new RandomAccessFile(arquivo, "r");
            byte[] pg = new byte[TAM_PAGINA];
            long total = raf.length() / TAM_PAGINA;
            for (long p = 0; p < total; p++) {
                raf.seek(p * TAM_PAGINA);
                raf.readFully(pg);
                if ((pg[1] & 0xFF) != 1) continue;
                int obj = u32(pg, 0x18);
                if (obj != OBJ_SYSOBJECTS && obj != OBJ_SYSCOLUMNS) continue;
                int slots = u16(pg, 0x16);
                if (slots <= 0 || slots > 1000) continue;

                for (byte[] reg : registros(pg, slots)) {
                    Partes pr = partir(reg);
                    if (pr == null || pr.fixos.length < 4 || pr.variaveis.isEmpty()) continue;
                    int dono = u32(pr.fixos, 0);
                    String nome = identificador(pr.variaveis.get(0));
                    if (nome.isEmpty()) continue;

                    if (obj == OBJ_SYSOBJECTS) {
                        if (dono != 0) nomePorId.put(dono, nome);
                    } else if (pr.fixos.length >= 16 && dono > PRIMEIRO_ID_DE_USUARIO) {
                        Coluna c = new Coluna(nome, pr.fixos[6] & 0xFF, s16(pr.fixos, 8),
                                              pr.fixos[11] & 0xFF, s16(pr.fixos, 12),
                                              s16(pr.fixos, 14));
                        Map<Integer, Coluna> m = porId.get(dono);
                        if (m == null) { m = new HashMap<Integer, Coluna>(); porId.put(dono, m); }
                        // a mesma coluna aparece em mais de uma página do catálogo
                        if (!m.containsKey(c.colid)) m.put(c.colid, c);
                    }
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException("Erro lendo o catálogo do MDF: " + e.getMessage(), e);
        } finally {
            fechar(raf);
        }

        for (Map.Entry<Integer, Map<Integer, Coluna>> e : porId.entrySet()) {
            String nome = nomePorId.get(e.getKey());
            if (nome == null) continue;
            List<Coluna> cols = new ArrayList<Coluna>(e.getValue().values());
            Collections.sort(cols, new java.util.Comparator<Coluna>() {
                @Override public int compare(Coluna a, Coluna b) { return a.colid - b.colid; }
            });
            idPorTabela.put(chave(nome), e.getKey());
            colunasPorId.put(e.getKey(), cols);
        }
        LOG.info("[BancoMdf] catálogo lido: " + idPorTabela.size() + " tabela(s) com coluna.");
    }

    /* ─── página e registro ────────────────────────────────────────────────── */

    private static List<byte[]> registros(byte[] pg, int slots) {
        List<byte[]> saida = new ArrayList<byte[]>(slots);
        int fimDados = TAM_PAGINA - 2 * slots;
        for (int s = 0; s < slots; s++) {
            int pos = TAM_PAGINA - 2 * (s + 1);
            if (pos < CABECALHO) break;
            int off = u16(pg, pos);
            if (off < CABECALHO || off >= fimDados) continue;
            byte[] reg = new byte[fimDados - off];
            System.arraycopy(pg, off, reg, 0, reg.length);
            saida.add(reg);
        }
        return saida;
    }

    private static final class Partes {
        byte[] fixos;
        byte[] bitmapNulo;
        int totalColunas;
        List<byte[]> variaveis = new ArrayList<byte[]>();
    }

    /**
     * Separa o registro em parte fixa, bitmap de nulos e colunas variáveis.
     *
     * <p>Layout: {@code [0] status A · [1] status B · [2:4] fim da parte fixa · dados fixos ·
     * [2] número de colunas · bitmap de nulos · [2] número de variáveis · offsets · dados}.
     * O bit 0x10 do status A diz que há bitmap de nulos e o 0x20 que há colunas variáveis.
     */
    private static Partes partir(byte[] reg) {
        if (reg.length < 4) return null;
        int statusA = reg[0] & 0xFF;
        int fimFixo = u16(reg, 2);
        if (fimFixo < 4 || fimFixo > reg.length) return null;

        Partes p = new Partes();
        p.fixos = new byte[fimFixo - 4];
        System.arraycopy(reg, 4, p.fixos, 0, p.fixos.length);

        int i = fimFixo;
        if ((statusA & 0x10) != 0) {
            if (i + 2 > reg.length) return p;
            p.totalColunas = u16(reg, i); i += 2;
            int bytesBitmap = (p.totalColunas + 7) / 8;
            if (i + bytesBitmap > reg.length) return p;
            p.bitmapNulo = new byte[bytesBitmap];
            System.arraycopy(reg, i, p.bitmapNulo, 0, bytesBitmap);
            i += bytesBitmap;
        }
        if ((statusA & 0x20) != 0) {
            if (i + 2 > reg.length) return p;
            int nvar = u16(reg, i); i += 2;
            if (nvar <= 0 || nvar > 1024 || i + 2 * nvar > reg.length) return p;
            int[] fins = new int[nvar];
            for (int k = 0; k < nvar; k++) fins[k] = u16(reg, i + 2 * k) & 0x7FFF;
            int ini = i + 2 * nvar;
            for (int k = 0; k < nvar; k++) {
                int fim = fins[k];
                if (fim < ini || fim > reg.length) { ini = Math.max(ini, Math.min(fim, reg.length)); continue; }
                byte[] b = new byte[fim - ini];
                System.arraycopy(reg, ini, b, 0, b.length);
                p.variaveis.add(b);
                ini = fim;
            }
        }
        return p;
    }

    private static boolean nulo(Partes p, int colid) {
        if (p.bitmapNulo == null) return false;
        int bit = colid - 1;                       // o bitmap é por ordinal da coluna
        int by = bit / 8;
        if (by < 0 || by >= p.bitmapNulo.length) return false;
        return ((p.bitmapNulo[by] >> (bit % 8)) & 1) != 0;
    }

    private static Map<String, Object> decodificar(byte[] reg, List<Coluna> cols) {
        Partes p = partir(reg);
        if (p == null) return null;
        Map<String, Object> linha = new LinkedHashMap<String, Object>();
        int iVar = 0;
        for (Coluna c : cols) {
            Object v = null;
            if (c.ehVariavel()) {
                if (iVar < p.variaveis.size()) v = ValorMdf.ler(c, p.variaveis.get(iVar));
                iVar++;
            } else {
                int i = c.offset - 4;             // xoffset conta o cabeçalho do registro
                if (i >= 0 && c.tamanho > 0 && i + c.tamanho <= p.fixos.length) {
                    byte[] b = new byte[c.tamanho];
                    System.arraycopy(p.fixos, i, b, 0, c.tamanho);
                    v = ValorMdf.ler(c, b);
                }
            }
            if (nulo(p, c.colid)) v = null;
            linha.put(c.nome, v);
        }
        return linha;
    }

    /* ─── utilidades ───────────────────────────────────────────────────────── */

    /** Só aceita identificador de verdade: evita confundir lixo binário com nome de coluna. */
    private static String identificador(byte[] utf16) {
        if (utf16 == null || utf16.length < 2 || utf16.length % 2 != 0) return "";
        StringBuilder sb = new StringBuilder(utf16.length / 2);
        for (int i = 0; i < utf16.length; i += 2) {
            if (utf16[i + 1] != 0) return "";
            char ch = (char) (utf16[i] & 0xFF);
            if (!Character.isLetterOrDigit(ch) && ch != '_' && ch != '$' && ch != '#') return "";
            sb.append(ch);
        }
        return sb.toString();
    }

    private static String chave(String t) { return t == null ? "" : t.trim().toUpperCase(); }
    static int u16(byte[] b, int i) { return (b[i] & 0xFF) | ((b[i + 1] & 0xFF) << 8); }
    static int s16(byte[] b, int i) { return (short) u16(b, i); }
    static int u32(byte[] b, int i) {
        return (b[i] & 0xFF) | ((b[i + 1] & 0xFF) << 8) | ((b[i + 2] & 0xFF) << 16)
             | ((b[i + 3] & 0xFF) << 24);
    }
    private static void fechar(RandomAccessFile r) {
        if (r != null) try { r.close(); } catch (IOException ignored) { /* fim */ }
    }
}

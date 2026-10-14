package br.com.lcsistemas.syspdv.dbf;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Um arquivo {@code .DBF} lido direto, sem driver.
 *
 * <p>Cobre o que os sistemas em FoxPro/dBase entregam na prática: dBase III ({@code 0x03}),
 * dBase III com memo ({@code 0x83}), FoxPro 2 ({@code 0xF5}) e Visual FoxPro
 * ({@code 0x30}/{@code 0x31}/{@code 0x32}). O memo, quando existe, está no {@code .FPT} de
 * mesmo nome.
 *
 * <p><b>Texto é Windows-1252.</b> Não é o CP850 que se espera de arquivo DOS: no banco do SIAC
 * o "Ç" de CALÇA vem como {@code 0xC7}, que é WIN-1252 (em CP850 o 0xC7 seria um caractere de
 * moldura). O byte de <i>language driver</i> do cabeçalho não ajuda — vem 0x00 na maioria das
 * tabelas. Como o destino do migrador também é latin1, ler assim é o caminho mais curto e o
 * único que preserva o acento.
 *
 * <p><b>Número vira {@code Double} aqui dentro</b>, e não no step. O DBF guarda número como
 * texto ASCII com ponto decimal sempre ({@code "   60.0000"}), então quem ler isso com um
 * conversor de pt-BR entende o ponto como separador de milhar e transforma 60 em 600000. A
 * conversão fica num lugar só, aqui.
 *
 * <p>Registro marcado como apagado ({@code *} no primeiro byte) não é devolvido — é assim que
 * o FoxPro apaga, e no SACMERC do SIAC são 22 dos 1.554.
 */
public final class TabelaDbf {

    private static final Logger LOG = Logger.getLogger(TabelaDbf.class.getName());

    /** Ver o javadoc da classe: o texto do DBF é WIN-1252, não CP850. */
    private static final String CHARSET = "windows-1252";
    private static final int CABECALHO_FIXO = 32;
    private static final int DESCRITOR = 32;
    private static final byte FIM_DESCRITORES = 0x0D;
    private static final byte APAGADO = '*';
    /** Tamanho do campo memo no DBF: 10 no FoxPro 2, 4 no Visual FoxPro. */
    private static final int MEMO_TEXTO = 10;
    private static final int MEMO_BINARIO = 4;

    private TabelaDbf() { }

    /** Um campo do cabeçalho. */
    private static final class Campo {
        final String nome; final char tipo; final int tamanho; final int decimais;
        Campo(String nome, char tipo, int tamanho, int decimais) {
            this.nome = nome; this.tipo = tipo; this.tamanho = tamanho; this.decimais = decimais;
        }
    }

    /**
     * Lê a tabela inteira.
     *
     * @return uma linha por registro vivo, com o nome do campo em MAIÚSCULAS como chave
     */
    public static List<Map<String, Object>> ler(File arquivo) throws IOException {
        List<Map<String, Object>> linhas = new ArrayList<Map<String, Object>>();
        RandomAccessFile f = new RandomAccessFile(arquivo, "r");
        Memo memo = Memo.abrir(arquivo);
        try {
            byte[] h = new byte[CABECALHO_FIXO];
            f.readFully(h);
            int totalRegistros = lerInt32(h, 4);
            int inicioDados = lerInt16(h, 8);
            int tamanhoRegistro = lerInt16(h, 10);
            if (tamanhoRegistro <= 0 || inicioDados <= 0) {
                throw new IOException("cabecalho invalido em " + arquivo.getName());
            }

            List<Campo> campos = lerCampos(f);
            f.seek(inicioDados);
            byte[] reg = new byte[tamanhoRegistro];
            for (int i = 0; i < totalRegistros; i++) {
                int lidos = f.read(reg);
                if (lidos < tamanhoRegistro) break;
                if (reg[0] == APAGADO) continue;
                linhas.add(montarLinha(reg, campos, memo));
            }
        } finally {
            try { f.close(); } catch (IOException ignored) { }
            if (memo != null) memo.fechar();
        }
        return linhas;
    }

    /** Quantos registros vivos a tabela tem, sem montar as linhas. */
    public static int contar(File arquivo) throws IOException {
        return ler(arquivo).size();
    }

    private static List<Campo> lerCampos(RandomAccessFile f) throws IOException {
        List<Campo> campos = new ArrayList<Campo>();
        byte[] d = new byte[DESCRITOR];
        while (true) {
            int lidos = f.read(d);
            if (lidos < DESCRITOR || d[0] == FIM_DESCRITORES || d[0] == 0) break;
            int fim = 0;
            while (fim < 11 && d[fim] != 0) fim++;
            String nome = new String(d, 0, fim, CHARSET).trim().toUpperCase();
            campos.add(new Campo(nome, (char) (d[11] & 0xFF), d[16] & 0xFF, d[17] & 0xFF));
        }
        return campos;
    }

    private static Map<String, Object> montarLinha(byte[] reg, List<Campo> campos, Memo memo) {
        Map<String, Object> linha = new LinkedHashMap<String, Object>();
        int pos = 1;
        for (Campo c : campos) {
            if (pos + c.tamanho > reg.length) break;
            linha.put(c.nome, valor(reg, pos, c, memo));
            pos += c.tamanho;
        }
        return linha;
    }

    private static Object valor(byte[] reg, int pos, Campo c, Memo memo) {
        switch (c.tipo) {
            case 'N': case 'F': case 'B': case 'Y':
                return numero(texto(reg, pos, c.tamanho));
            case 'I':
                return Double.valueOf(lerInt32(reg, pos));
            case 'L': {
                char v = (char) (reg[pos] & 0xFF);
                return Boolean.valueOf(v == 'T' || v == 't' || v == 'Y' || v == 'y');
            }
            case 'D':
                return data(texto(reg, pos, c.tamanho));
            case 'M':
                return memoDe(reg, pos, c, memo);
            default:
                return texto(reg, pos, c.tamanho);
        }
    }

    private static String memoDe(byte[] reg, int pos, Campo c, Memo memo) {
        if (memo == null) return "";
        long bloco;
        if (c.tamanho == MEMO_BINARIO) {
            bloco = lerInt32(reg, pos);
        } else if (c.tamanho == MEMO_TEXTO) {
            String t = texto(reg, pos, MEMO_TEXTO);
            if (t.isEmpty()) return "";
            try { bloco = Long.parseLong(t); } catch (NumberFormatException e) { return ""; }
        } else {
            return "";
        }
        return bloco <= 0 ? "" : memo.ler(bloco);
    }

    private static String texto(byte[] reg, int pos, int tam) {
        try {
            return new String(reg, pos, tam, CHARSET).trim();
        } catch (java.io.UnsupportedEncodingException e) {
            return new String(reg, pos, tam).trim();
        }
    }

    /** Número do DBF: texto ASCII com ponto decimal. Vazio e lixo viram 0. */
    static Double numero(String bruto) {
        String s = bruto == null ? "" : bruto.trim();
        if (s.isEmpty() || ".".equals(s) || "-".equals(s)) return Double.valueOf(0);
        try {
            return Double.valueOf(s);
        } catch (NumberFormatException e) {
            String limpo = s.replaceAll("[^0-9.+-]", "");
            try { return Double.valueOf(limpo); } catch (NumberFormatException e2) {
                return Double.valueOf(0);
            }
        }
    }

    /** Data do DBF: {@code YYYYMMDD}. Devolve {@code yyyy-MM-dd}, ou "" quando vazia/zerada. */
    static String data(String bruto) {
        String s = bruto == null ? "" : bruto.trim();
        if (s.length() != 8 || !s.matches("[0-9]{8}")) return "";
        if ("00000000".equals(s)) return "";
        String ano = s.substring(0, 4);
        String mes = s.substring(4, 6);
        String dia = s.substring(6, 8);
        if ("0000".equals(ano) || "00".equals(mes) || "00".equals(dia)) return "";
        return ano + "-" + mes + "-" + dia;
    }

    private static int lerInt16(byte[] b, int off) {
        return (b[off] & 0xFF) | ((b[off + 1] & 0xFF) << 8);
    }

    private static int lerInt32(byte[] b, int off) {
        return (b[off] & 0xFF) | ((b[off + 1] & 0xFF) << 8)
             | ((b[off + 2] & 0xFF) << 16) | ((b[off + 3] & 0xFF) << 24);
    }

    /**
     * O {@code .FPT} ao lado do {@code .DBF}.
     *
     * <p>Cabeçalho: bloco livre e tamanho de bloco vêm em <b>big endian</b> — ao contrário de
     * tudo no DBF, que é little endian. Cada bloco começa com tipo e tamanho, também big
     * endian; tipo 1 é texto.
     */
    private static final class Memo {
        private final RandomAccessFile f;
        private final int tamanhoBloco;

        private Memo(RandomAccessFile f, int tamanhoBloco) {
            this.f = f; this.tamanhoBloco = tamanhoBloco;
        }

        static Memo abrir(File dbf) {
            File fpt = companheiro(dbf, ".fpt");
            if (fpt == null) fpt = companheiro(dbf, ".dbt");
            if (fpt == null) return null;
            try {
                RandomAccessFile f = new RandomAccessFile(fpt, "r");
                byte[] h = new byte[8];
                f.readFully(h);
                int tam = ((h[6] & 0xFF) << 8) | (h[7] & 0xFF);
                if (tam <= 0) tam = 512;                       // .DBT antigo
                return new Memo(f, tam);
            } catch (IOException e) {
                LOG.warning("[TabelaDbf] memo de " + dbf.getName() + " ilegivel: " + e.getMessage());
                return null;
            }
        }

        /** Acha o arquivo irmão sem depender de maiúscula/minúscula no nome. */
        private static File companheiro(File dbf, String extensao) {
            String base = dbf.getName();
            int ponto = base.lastIndexOf('.');
            if (ponto > 0) base = base.substring(0, ponto);
            File dir = dbf.getParentFile();
            if (dir == null) return null;
            File[] irmaos = dir.listFiles();
            if (irmaos == null) return null;
            for (File irmao : irmaos) {
                String n = irmao.getName();
                if (n.equalsIgnoreCase(base + extensao)) return irmao;
            }
            return null;
        }

        String ler(long bloco) {
            try {
                f.seek(bloco * tamanhoBloco);
                byte[] cab = new byte[8];
                if (f.read(cab) < 8) return "";
                int tipo = ((cab[0] & 0xFF) << 24) | ((cab[1] & 0xFF) << 16)
                         | ((cab[2] & 0xFF) << 8) | (cab[3] & 0xFF);
                int tamanho = ((cab[4] & 0xFF) << 24) | ((cab[5] & 0xFF) << 16)
                            | ((cab[6] & 0xFF) << 8) | (cab[7] & 0xFF);
                if (tipo != 1 || tamanho <= 0 || tamanho > 1 << 20) return "";
                byte[] dados = new byte[tamanho];
                if (f.read(dados) < tamanho) return "";
                return new String(dados, CHARSET).trim();
            } catch (IOException e) {
                return "";
            }
        }

        void fechar() {
            try { f.close(); } catch (IOException ignored) { }
        }
    }
}

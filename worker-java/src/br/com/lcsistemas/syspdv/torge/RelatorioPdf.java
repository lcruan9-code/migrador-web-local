package br.com.lcsistemas.syspdv.torge;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.Inflater;

/**
 * O relatório de fornecedores do TORGE, que só sai em PDF.
 *
 * <p>O cadastro de fornecedor não existe no SQLite do PDV — nem como tabela vazia — e o sistema
 * online exporta essa listagem só em PDF. Em vez de deixar o cliente sem fornecedor nenhum, o
 * worker lê o PDF.
 *
 * <p>A leitura é a mínima que resolve: descomprime os {@code stream} com Flate (que é o que o
 * gerador do TORGE usa) e junta os literais de texto entre parênteses, que é onde os
 * operadores {@code Tj}/{@code TJ} põem o que vai na página. Não é um leitor de PDF de
 * verdade — não resolve fonte, posição nem coluna — e não precisa ser: o que interessa é a
 * sequência de palavras, e cada fornecedor termina num {@code Sim}/{@code Não} que serve de
 * marco.
 *
 * <p><b>Quando o parse não reconhece nada, o resultado é lista vazia e um aviso no log</b> —
 * nunca uma lista de lixo. Fornecedor com nome errado é pior que fornecedor ausente.
 *
 * <p>Se um dia o TORGE passar a exportar os fornecedores em CSV, esse caminho é melhor que
 * este: basta cair no {@link RelatorioCsv}.
 */
public final class RelatorioPdf {

    private static final Logger LOG = Logger.getLogger(RelatorioPdf.class.getName());

    /** Os literais de texto do content stream — o que está entre parênteses. */
    private static final Pattern LITERAL = Pattern.compile("\\((?:\\\\.|[^()\\\\])*\\)", Pattern.DOTALL);

    /**
     * Um fornecedor: nome, CNPJ/CPF, inscrição, data de cadastro, telefones e o ativo.
     *
     * <p>O nome é tudo que vem antes do documento; o {@code Sim}/{@code Não} do final fecha o
     * registro e marca onde o próximo começa.
     */
    private static final Pattern REGISTRO = Pattern.compile(
        "(.*?)\\s+(\\d{11,14})\\s+(\\S+)\\s+(\\d{2}/\\d{2}/\\d{4})\\s*(.*?)\\s*(Sim|N[aã]o)(?=\\s|$)");

    /** Pedaços do cabeçalho que se repetem a cada página e grudam no nome do primeiro. */
    private static final String[] RUIDO = {
        "Ativo:", "ATÉ:", "PERÍODO:", "CADASTRO", "CNPJ/CPF", "Listagem de Fornecedores"
    };

    private RelatorioPdf() { }

    /** Um fornecedor lido do PDF. */
    public static final class Fornecedor {
        public final String nome;
        public final String documento;
        public final String inscricao;
        public final String cadastro;
        public final String telefone;
        public final String celular;
        public final boolean ativo;

        Fornecedor(String nome, String documento, String inscricao, String cadastro,
                   String telefone, String celular, boolean ativo) {
            this.nome = nome; this.documento = documento; this.inscricao = inscricao;
            this.cadastro = cadastro; this.telefone = telefone; this.celular = celular;
            this.ativo = ativo;
        }
    }

    /** Os fornecedores do relatório; lista vazia quando não dá para reconhecer nada. */
    public static List<Fornecedor> fornecedores(File pdf) {
        List<Fornecedor> saida = new ArrayList<Fornecedor>();
        if (pdf == null || !pdf.isFile()) return saida;

        String todo = texto(pdf);
        if (todo.isEmpty()) {
            LOG.warning("[RelatorioPdf] nenhum texto legivel em " + pdf.getName()
                + " — o fornecedor fica de fora.");
            return saida;
        }
        int inicio = todo.indexOf("Ativo:");
        String corpo = inicio >= 0 ? todo.substring(inicio + "Ativo:".length()) : todo;

        Matcher m = REGISTRO.matcher(corpo);
        while (m.find()) {
            String nome = limparNome(m.group(1));
            if (nome.isEmpty()) continue;
            String[] fones = fones(m.group(5));
            saida.add(new Fornecedor(nome, somenteDigitos(m.group(2)), m.group(3).trim(),
                                     RelatorioCsv.data(m.group(4)), fones[0], fones[1],
                                     !m.group(6).toLowerCase().startsWith("n")));
        }
        if (saida.isEmpty()) {
            LOG.warning("[RelatorioPdf] " + pdf.getName() + " nao tem nenhum registro no formato "
                + "esperado (nome, CNPJ, inscricao, data, Sim/Nao) — o fornecedor fica de fora.");
        }
        return saida;
    }

    /** O texto do PDF, na ordem em que o gerador escreveu. */
    static String texto(File pdf) {
        byte[] dados;
        try {
            dados = lerTudo(pdf);
        } catch (IOException e) {
            LOG.warning("[RelatorioPdf] erro lendo " + pdf.getName() + ": " + e.getMessage());
            return "";
        }
        StringBuilder sb = new StringBuilder();
        String bruto = new String(dados, java.nio.charset.StandardCharsets.ISO_8859_1);
        int pos = 0;
        while (true) {
            int ini = bruto.indexOf("stream", pos);
            if (ini < 0) break;
            int fim = bruto.indexOf("endstream", ini);
            if (fim < 0) break;
            int dadosIni = ini + "stream".length();
            while (dadosIni < bruto.length()
                   && (bruto.charAt(dadosIni) == '\r' || bruto.charAt(dadosIni) == '\n')) {
                dadosIni++;
            }
            byte[] comprimido = new byte[fim - dadosIni];
            for (int i = 0; i < comprimido.length; i++) {
                comprimido[i] = (byte) bruto.charAt(dadosIni + i);
            }
            String conteudo = inflar(comprimido);
            if (conteudo != null) juntarLiterais(conteudo, sb);
            pos = fim + "endstream".length();
        }
        return sb.toString();
    }

    private static void juntarLiterais(String conteudo, StringBuilder sb) {
        Matcher m = LITERAL.matcher(conteudo);
        while (m.find()) {
            String g = m.group();
            String v = g.substring(1, g.length() - 1)
                        .replace("\\(", "(").replace("\\)", ")").replace("\\\\", "\\");
            if (sb.length() > 0) sb.append(' ');
            sb.append(v);
        }
    }

    /** Descomprime um stream Flate; {@code null} quando não é Flate (imagem, fonte). */
    private static String inflar(byte[] comprimido) {
        Inflater inf = new Inflater();
        try {
            inf.setInput(comprimido);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            while (!inf.finished()) {
                int n;
                try {
                    n = inf.inflate(buf);
                } catch (java.util.zip.DataFormatException e) {
                    return null;
                }
                if (n == 0) break;
                out.write(buf, 0, n);
            }
            return new String(out.toByteArray(), java.nio.charset.StandardCharsets.ISO_8859_1);
        } finally {
            inf.end();
        }
    }

    /** Tira o cabeçalho que gruda no nome do primeiro de cada página e as entidades HTML. */
    static String limparNome(String bruto) {
        String n = bruto == null ? "" : bruto.trim();
        for (String marca : RUIDO) {
            int i = n.lastIndexOf(marca);
            if (i >= 0) n = n.substring(i + marca.length()).trim();
        }
        // O exportador escapa o "&" como entidade HTML: "SAMPAIO &AMP; MORAES".
        n = n.replace("&AMP;", "&").replace("&amp;", "&");
        return n.trim();
    }

    /** O relatório traz telefone e celular; um deles, os dois, ou nenhum. */
    static String[] fones(String bruto) {
        String s = bruto == null ? "" : bruto.trim();
        if (s.isEmpty()) return new String[]{ "", "" };
        String[] partes = s.split("\\s+");
        String tel = partes.length > 0 ? somenteDigitos(partes[0]) : "";
        String cel = partes.length > 1 ? somenteDigitos(partes[1]) : "";
        // Quando vêm iguais, é o mesmo número repetido nas duas colunas do relatório.
        if (tel.equals(cel)) cel = "";
        return new String[]{ tel, cel };
    }

    private static String somenteDigitos(String v) {
        return v == null ? "" : v.replaceAll("[^0-9]", "");
    }

    private static byte[] lerTudo(File f) throws IOException {
        InputStream in = new FileInputStream(f);
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            return out.toByteArray();
        } finally {
            try { in.close(); } catch (IOException ignored) { }
        }
    }
}

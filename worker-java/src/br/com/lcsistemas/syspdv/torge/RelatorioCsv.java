package br.com.lcsistemas.syspdv.torge;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

/**
 * Os relatórios {@code .csv} que o TORGE online exporta.
 *
 * <p>Não são dumps: são relatórios de tela salvos em CSV, com cabeçalho de empresa, CNPJ, IE e
 * período nas primeiras linhas, separador {@code ;} e colunas que <b>não casam</b> com a linha
 * de título — no relatório de produtos o cabeçalho diz {@code CÓDIGO} na coluna 1 e o dado
 * está na 2. Por isso a leitura aqui é por <b>posição conferida no arquivo</b>, não pelo nome
 * da coluna.
 *
 * <p>O arquivo vem em UTF-8 <b>com BOM</b>, e os valores vêm entre três aspas
 * ({@code """128"""}) — herança do exportador. Dinheiro vem como {@code R$3,25}.
 */
public final class RelatorioCsv {

    private static final Logger LOG = Logger.getLogger(RelatorioCsv.class.getName());

    /** Quantas linhas do começo bastam para reconhecer de que relatório se trata. */
    private static final int LINHAS_DO_CABECALHO = 6;

    private RelatorioCsv() { }

    /**
     * As primeiras linhas do arquivo, em maiúsculas — serve para reconhecer o relatório.
     *
     * <p>É o que distingue o de contas a receber do de produtos sem depender do nome do
     * arquivo, que muda conforme quem salvou.
     */
    static String cabecalho(File arquivo) {
        StringBuilder sb = new StringBuilder();
        BufferedReader r = null;
        try {
            r = abrir(arquivo);
            for (int i = 0; i < LINHAS_DO_CABECALHO; i++) {
                String l = r.readLine();
                if (l == null) break;
                sb.append(l).append('\n');
            }
        } catch (IOException e) {
            LOG.warning("[RelatorioCsv] nao consegui ler " + arquivo.getName() + ": " + e.getMessage());
        } finally {
            fecha(r);
        }
        return sb.toString().toUpperCase();
    }

    /** Todas as linhas já quebradas por {@code ;} e com as aspas tiradas. */
    public static List<String[]> linhas(File arquivo) {
        List<String[]> saida = new ArrayList<String[]>();
        if (arquivo == null) return saida;
        BufferedReader r = null;
        try {
            r = abrir(arquivo);
            String l;
            while ((l = r.readLine()) != null) {
                String[] partes = l.split(";", -1);
                for (int i = 0; i < partes.length; i++) partes[i] = limpar(partes[i]);
                saida.add(partes);
            }
        } catch (IOException e) {
            LOG.warning("[RelatorioCsv] erro lendo " + arquivo.getName() + ": " + e.getMessage());
        } finally {
            fecha(r);
        }
        return saida;
    }

    /** Tira espaço e as aspas que o exportador do TORGE põe em volta do valor. */
    static String limpar(String v) {
        String s = v == null ? "" : v.trim();
        while (s.length() >= 2 && s.charAt(0) == '"' && s.charAt(s.length() - 1) == '"') {
            s = s.substring(1, s.length() - 1).trim();
        }
        return s;
    }

    /**
     * Dinheiro do relatório: {@code R$3,25} e {@code R$1.234,56}.
     *
     * <p>Ponto é separador de milhar e vírgula é o decimal — o contrário do que
     * {@code Double.parseDouble} espera.
     */
    public static double dinheiro(String v) {
        String s = limpar(v).replace("R$", "").replace(" ", "").trim();
        if (s.isEmpty()) return 0;
        s = s.replace(".", "").replace(",", ".");
        try {
            return Double.parseDouble(s);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** Número simples do relatório, que vem com ponto decimal ({@code -68.5}). */
    public static double numero(String v) {
        String s = limpar(v);
        if (s.isEmpty()) return 0;
        try {
            return Double.parseDouble(s);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** Data {@code dd/MM/yyyy} do relatório como {@code yyyy-MM-dd}; "" quando não for data. */
    public static String data(String v) {
        String s = limpar(v);
        if (s.length() != 10 || s.charAt(2) != '/' || s.charAt(5) != '/') return "";
        String d = s.substring(0, 2), m = s.substring(3, 5), a = s.substring(6);
        if (!d.matches("[0-9]{2}") || !m.matches("[0-9]{2}") || !a.matches("[0-9]{4}")) return "";
        return a + "-" + m + "-" + d;
    }

    /** true quando o texto é uma data {@code dd/MM/yyyy} — é assim que se acha a linha de dado. */
    public static boolean ehData(String v) {
        return !data(v).isEmpty();
    }

    private static BufferedReader abrir(File arquivo) throws IOException {
        // UTF-8 com BOM: o primeiro caractere vira ﻿ e estraga a primeira coluna.
        BufferedReader r = new BufferedReader(
            new InputStreamReader(new FileInputStream(arquivo), "UTF-8"));
        r.mark(1);
        int primeiro = r.read();
        if (primeiro != 0xFEFF) r.reset();
        return r;
    }

    private static void fecha(BufferedReader r) {
        if (r != null) try { r.close(); } catch (IOException ignored) { }
    }
}

package br.com.lcsistemas.syspdv.relatorio;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Uma migração, do jeito que os relatórios precisam dela.
 *
 * <p><b>De onde vem:</b> dos próprios arquivos de {@code logs-migracoes/}, que já são a fonte de
 * verdade do histórico. Não existe um índice paralelo de propósito — índice paralelo dessincroniza
 * do log e aí o relatório mente. O nome do arquivo dá o início
 * ({@code aaaaMMdd_HHmmss_sistema_id8_STATUS.log}) e o conteúdo dá o resto.
 *
 * <p><b>O que "duração" significa aqui:</b> o worker grava o nome do arquivo com
 * {@code job.enfileiradoEm} e a linha {@code Quando:} com {@code job.finalizadoEm} (ver
 * {@code AppWorker.salvarLogMigracao}). Então a duração é <b>da entrada na fila até a conclusão</b>
 * — inclui a espera por vaga e exclui o upload, que acontece antes do job existir. É exatamente o
 * tempo que o cliente esperou depois de mandar migrar, e é o número certo para estimativa.
 *
 * <p>O que é extraído: sistema, status, arquivo de origem, início/fim/duração, UF/cidade/regime,
 * tabelas pedidas, tamanho do upload, registros inseridos/ignorados/com erro por step e a
 * mensagem de falha quando houve. Campo que o log não tiver fica nulo/zero — relatório com lacuna
 * declarada é melhor que relatório com número inventado. Origem que não passa por chunks (planilha
 * do Excel, por exemplo) não tem linha de upload e fica com tamanho 0.
 */
public final class RegistroMigracao {

    private static final Pattern P_NOME = Pattern.compile(
        "^(\\d{8})_(\\d{6})_([^_]+)_([0-9a-f]{8})_([A-Z]+)\\.log$");
    private static final Pattern P_CONFIG = Pattern.compile(
        "\\[Config\\]\\s*UF=([^|]*)\\|\\s*Cidade=([^|]*)\\|\\s*Regime=([^|]*)\\|");
    private static final Pattern P_TABELAS = Pattern.compile(
        "\\[Config\\]\\s*Tabelas selecionadas=(.+)");
    private static final Pattern P_STEP = Pattern.compile(
        "^\\[([A-Za-z0-9_]+)\\][^\\n]*?ins=(\\d+)\\s+ign=(\\d+)\\s+err=(\\d+)");
    private static final Pattern P_MB = Pattern.compile("(\\d+)\\s*MB");
    private static final Pattern P_JOB = Pattern.compile("^Job:\\s*(\\S+)");
    private static final Pattern P_QUANDO = Pattern.compile("^Quando:\\s*(.+)$");
    private static final Pattern P_ERRO = Pattern.compile(
        "^(?:ERRO NA MIGRAÇÃO|\\[Worker\\] Migração falhou|\\[Worker\\] Erro inesperado)[:\\s]+(.+)");

    /** "EEE MMM dd HH:mm:ss zzz yyyy" — o toString() de Date, que é sempre em inglês. */
    private static final String FMT_QUANDO = "EEE MMM dd HH:mm:ss zzz yyyy";

    private final String arquivoLog;
    private final String jobId;
    private final String sistema;
    private final String status;
    private final String arquivoOrigem;
    private final long inicioMs;
    private final long fimMs;
    private final String uf;
    private final String cidade;
    private final String regime;
    private final List<String> tabelas;
    private final int tamanhoMB;
    private final Map<String, int[]> porStep;   // step → {ins, ign, err}
    private final boolean lcWeb;
    private final String erro;

    private RegistroMigracao(Construtor c) {
        this.arquivoLog = c.arquivoLog;
        this.jobId = c.jobId;
        this.sistema = c.sistema;
        this.status = c.status;
        this.arquivoOrigem = c.arquivoOrigem;
        this.inicioMs = c.inicioMs;
        this.fimMs = c.fimMs;
        this.uf = c.uf;
        this.cidade = c.cidade;
        this.regime = c.regime;
        this.tabelas = java.util.Collections.unmodifiableList(new ArrayList<String>(c.tabelas));
        this.tamanhoMB = c.tamanhoMB;
        this.porStep = java.util.Collections.unmodifiableMap(new LinkedHashMap<String, int[]>(c.porStep));
        this.lcWeb = c.lcWeb;
        this.erro = c.erro;
    }

    // ── leitura ──────────────────────────────────────────────────────────────

    /** Lê um log de migração. Devolve null se o nome não for de um log de job. */
    public static RegistroMigracao deLog(File log) {
        Matcher mn = P_NOME.matcher(log.getName());
        if (!mn.matches()) return null;

        Construtor c = new Construtor();
        c.arquivoLog = log.getName();
        c.sistema = mn.group(3);
        c.jobId = mn.group(4);
        c.status = mn.group(5);
        c.inicioMs = paraMs(mn.group(1) + mn.group(2));

        String texto;
        try {
            texto = new String(Files.readAllBytes(log.toPath()), StandardCharsets.UTF_8);
        } catch (IOException e) {
            c.fimMs = log.lastModified();
            return new RegistroMigracao(c);
        }

        for (String linha : texto.split("\r?\n")) {
            lerLinha(c, linha);
        }
        // O log é regravado ao terminar, então a data do arquivo é o fim confiável;
        // "Quando:" entra só como reforço quando der para interpretar.
        if (c.fimMs <= 0) c.fimMs = log.lastModified();
        return new RegistroMigracao(c);
    }

    private static void lerLinha(Construtor c, String linha) {
        if (linha.startsWith("Arquivo: ")) {
            c.arquivoOrigem = linha.substring(9).trim();
            return;
        }
        Matcher m = P_JOB.matcher(linha);
        if (m.find()) { c.jobId = m.group(1).trim(); return; }

        m = P_QUANDO.matcher(linha);
        if (m.find()) {
            long t = paraMsQuando(m.group(1).trim());
            if (t > 0) c.fimMs = t;
            return;
        }
        m = P_CONFIG.matcher(linha);
        if (m.find()) {
            c.uf = m.group(1).trim();
            c.cidade = m.group(2).trim();
            c.regime = m.group(3).trim();
            return;
        }
        m = P_TABELAS.matcher(linha);
        if (m.find()) {
            for (String t : m.group(1).split(",")) {
                String v = t.trim();
                if (!v.isEmpty()) c.tabelas.add(v);
            }
            return;
        }
        if (linha.startsWith("[Upload]")) {
            // pega o maior "N MB" da linha de conclusão (o total, não o da parte)
            if (linha.contains("concluído") || linha.contains("concluido") || linha.contains("recebido")) {
                Matcher mb = P_MB.matcher(linha);
                while (mb.find()) {
                    int v = Integer.parseInt(mb.group(1));
                    if (v > c.tamanhoMB) c.tamanhoMB = v;
                }
            }
            return;
        }
        if (linha.startsWith("[LC WEB]")) { c.lcWeb = true; return; }

        m = P_STEP.matcher(linha);
        if (m.find()) {
            String step = m.group(1);
            // ignora as linhas de infraestrutura que casam o padrão sem ser step
            if (step.equals("Worker") || step.equals("Config") || step.equals("Upload")) return;
            c.porStep.put(step, new int[]{
                Integer.parseInt(m.group(2)), Integer.parseInt(m.group(3)), Integer.parseInt(m.group(4))
            });
            return;
        }
        m = P_ERRO.matcher(linha);
        if (m.find() && c.erro == null) c.erro = m.group(1).trim();
    }

    private static long paraMs(String aaaaMMddHHmmss) {
        try {
            return new SimpleDateFormat("yyyyMMddHHmmss").parse(aaaaMMddHHmmss).getTime();
        } catch (Exception e) {
            return 0L;
        }
    }

    private static long paraMsQuando(String valor) {
        try {
            return new SimpleDateFormat(FMT_QUANDO, java.util.Locale.US).parse(valor).getTime();
        } catch (Exception e) {
            return 0L;   // fuso escrito por extenso que o Java não conhece: cai no lastModified
        }
    }

    // ── derivados ────────────────────────────────────────────────────────────

    /**
     * Duração em segundos, da entrada na fila até a conclusão (ver a nota da classe).
     * 0 quando o log não permite calcular.
     */
    public long duracaoSeg() {
        if (inicioMs <= 0 || fimMs <= inicioMs) return 0L;
        return (fimMs - inicioMs) / 1000L;
    }

    public int totalInseridos() { return soma(0); }
    public int totalIgnorados() { return soma(1); }
    public int totalErros()     { return soma(2); }

    private int soma(int idx) {
        int t = 0;
        for (int[] v : porStep.values()) t += v[idx];
        return t;
    }

    public boolean concluido() { return "CONCLUIDO".equals(status); }
    public boolean falhou()    { return "ERRO".equals(status); }

    /** Registros inseridos por grupo de dados, para o relatório "o que mais migra". */
    public Map<String, Integer> porGrupo() {
        Map<String, Integer> out = new LinkedHashMap<String, Integer>();
        for (Map.Entry<String, int[]> e : porStep.entrySet()) {
            String g = grupoDoStep(e.getKey());
            Integer atual = out.get(g);
            out.put(g, (atual == null ? 0 : atual.intValue()) + e.getValue()[0]);
        }
        return out;
    }

    /** Step → grupo de dados do portal (o mesmo vocabulário que o operador escolhe na tela). */
    static String grupoDoStep(String step) {
        String s = step.toLowerCase();
        if (s.startsWith("produto") || s.startsWith("unidade") || s.startsWith("categoria")
            || s.startsWith("subcategoria") || s.startsWith("fabricante") || s.startsWith("ncm")
            || s.startsWith("cest") || s.startsWith("cstcfop") || s.startsWith("grupotributacao")) return "produto";
        if (s.startsWith("fornecedor")) return "fornecedores";
        if (s.startsWith("cliente")) return "cliente";
        if (s.startsWith("estoque") || s.startsWith("ajusteestoque") || s.startsWith("lote")) return "estoque";
        if (s.startsWith("receber")) return "receber";
        if (s.startsWith("pagar")) return "pagar";
        return "outros";
    }

    // ── acesso ───────────────────────────────────────────────────────────────

    public String arquivoLog()    { return arquivoLog; }
    public String jobId()         { return jobId; }
    public String sistema()       { return sistema; }
    public String status()        { return status; }
    public String arquivoOrigem() { return arquivoOrigem; }
    public long   inicioMs()      { return inicioMs; }
    public long   fimMs()         { return fimMs; }
    public String uf()            { return uf; }
    public String cidade()        { return cidade; }
    public String regime()        { return regime; }
    public List<String> tabelas() { return tabelas; }
    public int    tamanhoMB()     { return tamanhoMB; }
    public Map<String, int[]> porStep() { return porStep; }
    public boolean lcWeb()        { return lcWeb; }
    public String erro()          { return erro; }

    @Override public String toString() {
        return sistema + " " + status + " " + new Date(inicioMs) + " " + duracaoSeg() + "s "
             + totalInseridos() + " registros";
    }

    /** Acumulador da leitura — mantém o registro imutável depois de construído. */
    private static final class Construtor {
        String arquivoLog, jobId, sistema, status, arquivoOrigem, uf, cidade, regime, erro;
        long inicioMs, fimMs;
        int tamanhoMB;
        boolean lcWeb;
        List<String> tabelas = new ArrayList<String>();
        Map<String, int[]> porStep = new LinkedHashMap<String, int[]>();
    }

    /** Ordem de exibição dos grupos nos relatórios. */
    public static final List<String> GRUPOS =
        Arrays.asList("produto", "fornecedores", "cliente", "estoque", "receber", "pagar", "outros");
}

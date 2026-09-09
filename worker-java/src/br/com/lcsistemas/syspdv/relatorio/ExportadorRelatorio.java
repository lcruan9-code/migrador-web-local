package br.com.lcsistemas.syspdv.relatorio;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

/**
 * Exporta o relatório de migrações para Excel (.xlsx) e para CSV.
 *
 * <p><b>Duas saídas porque servem a duas pessoas:</b> o .xlsx é o que o setor abre e usa (três
 * abas, cabeçalho congelado, números como número — dá para somar e filtrar na hora); o CSV é para
 * quem vai jogar num outro sistema. O CSV sai com BOM e separador {@code ;} porque é assim que o
 * Excel em português abre sem passar pelo assistente de importação.
 */
public final class ExportadorRelatorio {

    private static final String[] COLUNAS = {
        "Início", "Fim", "Sistema", "Status", "Job", "Arquivo de origem",
        "UF", "Cidade", "Regime", "Tamanho (MB)", "Duração (s)", "Duração",
        "Registros", "Ignorados", "Com erro", "Tabelas", "LC WEB", "Erro"
    };

    private static final SimpleDateFormat DH = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss");

    static {
        // O POI loga por log4j2 e o worker loga por logback. Trazer o log4j-core só para isso
        // seria um segundo backend de log no processo; com apenas o log4j-api no classpath, ele
        // reclama em stderr a cada geração. Apontar para o SimpleLoggerContextFactory (que vem no
        // próprio api) resolve sem jar extra e sem poluir o console do worker.
        if (System.getProperty("log4j2.loggerContextFactory") == null) {
            System.setProperty("log4j2.loggerContextFactory",
                "org.apache.logging.log4j.simple.SimpleLoggerContextFactory");
        }
    }

    private ExportadorRelatorio() {}

    // ── CSV ──────────────────────────────────────────────────────────────────

    public static byte[] csv(List<RegistroMigracao> regs) {
        StringBuilder sb = new StringBuilder();
        sb.append('﻿');                       // BOM: Excel reconhece o UTF-8
        linhaCsv(sb, (Object[]) COLUNAS);
        for (RegistroMigracao r : regs) linhaCsv(sb, celulas(r));
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    private static void linhaCsv(StringBuilder sb, Object[] vals) {
        for (int i = 0; i < vals.length; i++) {
            if (i > 0) sb.append(';');
            sb.append(campoCsv(vals[i]));
        }
        sb.append("\r\n");
    }

    private static String campoCsv(Object v) {
        if (v == null) return "";
        if (v instanceof Number) {
            // vírgula decimal: é o que a planilha em português espera
            return v.toString().replace('.', ',');
        }
        if (v instanceof Boolean) return ((Boolean) v).booleanValue() ? "sim" : "não";
        String s = v.toString();
        if (s.indexOf(';') >= 0 || s.indexOf('"') >= 0 || s.indexOf('\n') >= 0 || s.indexOf('\r') >= 0) {
            return '"' + s.replace("\"", "\"\"").replace("\r", " ").replace("\n", " ") + '"';
        }
        return s;
    }

    // ── XLSX ─────────────────────────────────────────────────────────────────

    /**
     * Planilha completa: "Migrações" (uma linha por job), "Por sistema" (o ranking) e "Resumo"
     * (os indicadores do painel).
     */
    public static byte[] xlsx(List<RegistroMigracao> regs, ObjectNode resumo) throws IOException {
        Workbook wb = new XSSFWorkbook();
        try {
            CellStyle cabecalho = estiloCabecalho(wb);
            abaMigracoes(wb, cabecalho, regs);
            abaPorSistema(wb, cabecalho, resumo);
            abaResumo(wb, cabecalho, resumo, regs.size());
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            wb.write(out);
            return out.toByteArray();
        } finally {
            try { wb.close(); } catch (IOException ignore) {}
        }
    }

    private static void abaMigracoes(Workbook wb, CellStyle cabecalho, List<RegistroMigracao> regs) {
        Sheet sh = wb.createSheet("Migrações");
        Row h = sh.createRow(0);
        for (int i = 0; i < COLUNAS.length; i++) {
            Cell c = h.createCell(i);
            c.setCellValue(COLUNAS[i]);
            c.setCellStyle(cabecalho);
        }
        int linha = 1;
        for (RegistroMigracao r : regs) {
            Row row = sh.createRow(linha++);
            Object[] vals = celulas(r);
            for (int i = 0; i < vals.length; i++) preencher(row.createCell(i), vals[i]);
        }
        sh.createFreezePane(0, 1);
        if (linha > 1) sh.setAutoFilter(new org.apache.poi.ss.util.CellRangeAddress(0, linha - 1, 0, COLUNAS.length - 1));
        for (int i = 0; i < COLUNAS.length; i++) sh.setColumnWidth(i, larguraColuna(i));
    }

    private static void abaPorSistema(Workbook wb, CellStyle cabecalho, ObjectNode resumo) {
        Sheet sh = wb.createSheet("Por sistema");
        String[] cols = { "Sistema", "Migrações", "Concluídas", "Com erro", "Registros", "Tempo médio (s)" };
        Row h = sh.createRow(0);
        for (int i = 0; i < cols.length; i++) {
            Cell c = h.createCell(i);
            c.setCellValue(cols[i]);
            c.setCellStyle(cabecalho);
        }
        JsonNode arr = resumo == null ? null : resumo.get("porSistema");
        int linha = 1;
        if (arr != null) {
            for (JsonNode n : arr) {
                Row row = sh.createRow(linha++);
                preencher(row.createCell(0), n.path("sistema").asText(""));
                preencher(row.createCell(1), Long.valueOf(n.path("total").asLong()));
                preencher(row.createCell(2), Long.valueOf(n.path("concluidas").asLong()));
                preencher(row.createCell(3), Long.valueOf(n.path("comErro").asLong()));
                preencher(row.createCell(4), Long.valueOf(n.path("registros").asLong()));
                preencher(row.createCell(5), Long.valueOf(n.path("mediaSeg").asLong()));
            }
        }
        sh.createFreezePane(0, 1);
        for (int i = 0; i < cols.length; i++) sh.setColumnWidth(i, i == 0 ? 6000 : 3600);
    }

    private static void abaResumo(Workbook wb, CellStyle cabecalho, ObjectNode resumo, int qtd) {
        Sheet sh = wb.createSheet("Resumo");
        Row h = sh.createRow(0);
        Cell c0 = h.createCell(0); c0.setCellValue("Indicador"); c0.setCellStyle(cabecalho);
        Cell c1 = h.createCell(1); c1.setCellValue("Valor");     c1.setCellStyle(cabecalho);

        JsonNode t = resumo == null ? null : resumo.get("totais");
        JsonNode tp = resumo == null ? null : resumo.get("tempos");
        int l = 1;
        l = par(sh, l, "Período", resumo == null ? "" : resumo.path("periodo").asText(""));
        l = par(sh, l, "Gerado em", DH.format(new Date()));
        l = par(sh, l, "Duração medida", "da entrada na fila até a conclusão (não inclui o upload)");
        l = par(sh, l, "Migrações no relatório", Long.valueOf(qtd));
        if (t != null) {
            l = par(sh, l, "Concluídas", Long.valueOf(t.path("concluidas").asLong()));
            l = par(sh, l, "Com erro", Long.valueOf(t.path("comErro").asLong()));
            l = par(sh, l, "Taxa de sucesso (%)", Double.valueOf(t.path("taxaSucessoPct").asDouble()));
            l = par(sh, l, "Registros migrados", Long.valueOf(t.path("registros").asLong()));
            l = par(sh, l, "Registros ignorados", Long.valueOf(t.path("registrosIgnorados").asLong()));
            l = par(sh, l, "Registros com erro", Long.valueOf(t.path("registrosComErro").asLong()));
            l = par(sh, l, "Volume recebido (MB)", Long.valueOf(t.path("volumeMB").asLong()));
            l = par(sh, l, "Horas processando", Double.valueOf(t.path("horasProcessando").asDouble()));
        }
        if (tp != null) {
            l = par(sh, l, "Tempo médio (s)", Long.valueOf(tp.path("mediaSeg").asLong()));
            l = par(sh, l, "Tempo mediano (s)", Long.valueOf(tp.path("medianaSeg").asLong()));
            l = par(sh, l, "Tempo p90 (s)", Long.valueOf(tp.path("p90Seg").asLong()));
            l = par(sh, l, "Tempo mínimo (s)", Long.valueOf(tp.path("minSeg").asLong()));
            l = par(sh, l, "Tempo máximo (s)", Long.valueOf(tp.path("maxSeg").asLong()));
            par(sh, l, "Amostras de tempo (concluídas)", Long.valueOf(tp.path("amostras").asLong()));
        }
        sh.setColumnWidth(0, 9000);
        sh.setColumnWidth(1, 5000);
    }

    private static int par(Sheet sh, int linha, String rotulo, Object valor) {
        Row r = sh.createRow(linha);
        r.createCell(0).setCellValue(rotulo);
        preencher(r.createCell(1), valor);
        return linha + 1;
    }

    private static CellStyle estiloCabecalho(Workbook wb) {
        CellStyle s = wb.createCellStyle();
        Font f = wb.createFont();
        f.setBold(true);
        f.setColor(IndexedColors.WHITE.getIndex());
        s.setFont(f);
        s.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
        s.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        s.setAlignment(HorizontalAlignment.LEFT);
        return s;
    }

    private static void preencher(Cell c, Object v) {
        if (v == null) { c.setCellValue(""); return; }
        if (v instanceof Number)  { c.setCellValue(((Number) v).doubleValue()); return; }
        if (v instanceof Boolean) { c.setCellValue(((Boolean) v).booleanValue() ? "sim" : "não"); return; }
        c.setCellValue(v.toString());
    }

    private static int larguraColuna(int i) {
        switch (i) {
            case 0: case 1: return 4800;   // datas
            case 5: return 9000;           // arquivo de origem
            case 15: return 9000;          // tabelas
            case 17: return 14000;         // erro
            default: return 3200;
        }
    }

    // ── linha comum ao CSV e ao XLSX ─────────────────────────────────────────

    private static Object[] celulas(RegistroMigracao r) {
        return new Object[] {
            r.inicioMs() > 0 ? DH.format(new Date(r.inicioMs())) : "",
            r.fimMs()    > 0 ? DH.format(new Date(r.fimMs()))    : "",
            nz(r.sistema()),
            nz(r.status()),
            nz(r.jobId()),
            nz(r.arquivoOrigem()),
            nz(r.uf()),
            nz(r.cidade()),
            nz(r.regime()),
            Integer.valueOf(r.tamanhoMB()),
            Long.valueOf(r.duracaoSeg()),
            duracaoHumana(r.duracaoSeg()),
            Integer.valueOf(r.totalInseridos()),
            Integer.valueOf(r.totalIgnorados()),
            Integer.valueOf(r.totalErros()),
            String.join(", ", r.tabelas()),
            Boolean.valueOf(r.lcWeb()),
            nz(r.erro()),
        };
    }

    static String duracaoHumana(long seg) {
        if (seg <= 0) return "";
        long h = seg / 3600, m = (seg % 3600) / 60, s = seg % 60;
        if (h > 0) return h + "h " + m + "m";
        if (m > 0) return m + "m " + s + "s";
        return s + "s";
    }

    private static String nz(String s) { return s == null ? "" : s; }
}

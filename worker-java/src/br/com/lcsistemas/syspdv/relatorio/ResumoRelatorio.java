package br.com.lcsistemas.syspdv.relatorio;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * As contas do dashboard, calculadas sobre uma lista de {@link RegistroMigracao}.
 *
 * <p>Responde às perguntas que o painel faz: quantas migrações, quanto tempo levam, quais sistemas
 * mais migram, quanto dado passou, quando o sistema é usado e onde deu erro.
 *
 * <p><b>Tempo só de quem terminou:</b> as estatísticas de duração ignoram job sem duração
 * calculável (log truncado) e usam apenas migrações concluídas — misturar o tempo de uma que
 * quebrou nos primeiros segundos derruba a média e a torna inútil para estimativa.
 */
public final class ResumoRelatorio {

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final int TOP_SISTEMAS = 12;

    private ResumoRelatorio() {}

    public static ObjectNode calcular(List<RegistroMigracao> regs, FiltroRelatorio filtro) {
        ObjectNode r = JSON.createObjectNode();
        r.put("geradoEm", System.currentTimeMillis());
        r.put("periodo", filtro == null ? "todo o histórico" : filtro.descricaoPeriodo());

        int total = regs.size(), ok = 0, erro = 0, outro = 0;
        long insTot = 0, ignTot = 0, errTot = 0, mbTot = 0, segTot = 0;
        List<Long> duracoes = new ArrayList<Long>();

        for (RegistroMigracao m : regs) {
            if (m.concluido()) ok++; else if (m.falhou()) erro++; else outro++;
            insTot += m.totalInseridos();
            ignTot += m.totalIgnorados();
            errTot += m.totalErros();
            mbTot  += m.tamanhoMB();
            long d = m.duracaoSeg();
            if (d > 0) {
                segTot += d;
                if (m.concluido()) duracoes.add(Long.valueOf(d));
            }
        }

        ObjectNode t = r.putObject("totais");
        t.put("migracoes",       total);
        t.put("concluidas",      ok);
        t.put("comErro",         erro);
        t.put("outros",          outro);
        t.put("taxaSucessoPct",  total == 0 ? 0 : arred1(ok * 100.0 / total));
        t.put("registros",       insTot);
        t.put("registrosIgnorados", ignTot);
        t.put("registrosComErro",   errTot);
        t.put("volumeMB",        mbTot);
        t.put("horasProcessando", arred1(segTot / 3600.0));

        r.set("tempos", tempos(duracoes));
        r.set("porSistema", porSistema(regs));
        r.set("porDia", porDia(regs));
        r.set("porHora", porHora(regs));
        r.set("porGrupo", porGrupo(regs));
        r.set("porUf", porChave(regs, Campo.UF));
        r.set("porRegime", porChave(regs, Campo.REGIME));
        r.set("errosFrequentes", errosFrequentes(regs));
        return r;
    }

    // ── tempos ───────────────────────────────────────────────────────────────

    private static ObjectNode tempos(List<Long> duracoes) {
        ObjectNode o = JSON.createObjectNode();
        o.put("amostras", duracoes.size());
        if (duracoes.isEmpty()) {
            o.put("mediaSeg", 0); o.put("medianaSeg", 0);
            o.put("p90Seg", 0);   o.put("minSeg", 0); o.put("maxSeg", 0);
            return o;
        }
        Collections.sort(duracoes);
        long soma = 0;
        for (Long d : duracoes) soma += d.longValue();
        o.put("mediaSeg",   soma / duracoes.size());
        o.put("medianaSeg", percentil(duracoes, 50));
        o.put("p90Seg",     percentil(duracoes, 90));
        o.put("minSeg",     duracoes.get(0).longValue());
        o.put("maxSeg",     duracoes.get(duracoes.size() - 1).longValue());
        return o;
    }

    /** Percentil pelo método do índice mais próximo — sem interpolação, que aqui não agrega nada. */
    private static long percentil(List<Long> ordenada, int p) {
        int i = (int) Math.ceil(p / 100.0 * ordenada.size()) - 1;
        if (i < 0) i = 0;
        if (i >= ordenada.size()) i = ordenada.size() - 1;
        return ordenada.get(i).longValue();
    }

    // ── quebras ──────────────────────────────────────────────────────────────

    /** Ranking dos sistemas mais migrados (o topo aparece no gráfico; o resto vai em "outros"). */
    private static ArrayNode porSistema(List<RegistroMigracao> regs) {
        Map<String, long[]> acc = new LinkedHashMap<String, long[]>();  // {total, ok, erro, registros, segSoma, segAmostras}
        for (RegistroMigracao m : regs) {
            String k = m.sistema() == null ? "?" : m.sistema();
            long[] v = acc.get(k);
            if (v == null) { v = new long[6]; acc.put(k, v); }
            v[0]++;
            if (m.concluido()) v[1]++; else if (m.falhou()) v[2]++;
            v[3] += m.totalInseridos();
            long d = m.duracaoSeg();
            if (d > 0 && m.concluido()) { v[4] += d; v[5]++; }
        }
        List<Map.Entry<String, long[]>> lista = new ArrayList<Map.Entry<String, long[]>>(acc.entrySet());
        Collections.sort(lista, new Comparator<Map.Entry<String, long[]>>() {
            @Override public int compare(Map.Entry<String, long[]> a, Map.Entry<String, long[]> b) {
                int c = Long.compare(b.getValue()[0], a.getValue()[0]);
                return c != 0 ? c : a.getKey().compareTo(b.getKey());
            }
        });
        ArrayNode arr = JSON.createArrayNode();
        int i = 0;
        for (Map.Entry<String, long[]> e : lista) {
            if (i++ >= TOP_SISTEMAS) break;
            long[] v = e.getValue();
            ObjectNode o = arr.addObject();
            o.put("sistema",    e.getKey());
            o.put("total",      v[0]);
            o.put("concluidas", v[1]);
            o.put("comErro",    v[2]);
            o.put("registros",  v[3]);
            o.put("mediaSeg",   v[5] == 0 ? 0 : v[4] / v[5]);
        }
        return arr;
    }

    /** Série diária — é o gráfico de uso ao longo do tempo. Dias sem migração ficam de fora. */
    private static ArrayNode porDia(List<RegistroMigracao> regs) {
        SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd");
        Map<String, long[]> acc = new TreeMap<String, long[]>();   // ordenado por data
        for (RegistroMigracao m : regs) {
            if (m.inicioMs() <= 0) continue;
            String dia = f.format(new Date(m.inicioMs()));
            long[] v = acc.get(dia);
            if (v == null) { v = new long[4]; acc.put(dia, v); }
            v[0]++;
            if (m.concluido()) v[1]++; else if (m.falhou()) v[2]++;
            v[3] += m.totalInseridos();
        }
        ArrayNode arr = JSON.createArrayNode();
        for (Map.Entry<String, long[]> e : acc.entrySet()) {
            ObjectNode o = arr.addObject();
            o.put("dia",        e.getKey());
            o.put("total",      e.getValue()[0]);
            o.put("concluidas", e.getValue()[1]);
            o.put("comErro",    e.getValue()[2]);
            o.put("registros",  e.getValue()[3]);
        }
        return arr;
    }

    /** Distribuição por hora do dia (0-23) — mostra o horário de pico do setor. */
    private static ArrayNode porHora(List<RegistroMigracao> regs) {
        int[] h = new int[24];
        java.util.Calendar c = java.util.Calendar.getInstance();
        for (RegistroMigracao m : regs) {
            if (m.inicioMs() <= 0) continue;
            c.setTimeInMillis(m.inicioMs());
            h[c.get(java.util.Calendar.HOUR_OF_DAY)]++;
        }
        ArrayNode arr = JSON.createArrayNode();
        for (int i = 0; i < 24; i++) {
            ObjectNode o = arr.addObject();
            o.put("hora", i);
            o.put("total", h[i]);
        }
        return arr;
    }

    /** Registros migrados por grupo de dados — o que o migrador de fato move. */
    private static ArrayNode porGrupo(List<RegistroMigracao> regs) {
        Map<String, Long> acc = new LinkedHashMap<String, Long>();
        for (String g : RegistroMigracao.GRUPOS) acc.put(g, Long.valueOf(0));
        for (RegistroMigracao m : regs) {
            for (Map.Entry<String, Integer> e : m.porGrupo().entrySet()) {
                Long atual = acc.get(e.getKey());
                acc.put(e.getKey(), Long.valueOf((atual == null ? 0 : atual.longValue()) + e.getValue().intValue()));
            }
        }
        ArrayNode arr = JSON.createArrayNode();
        for (Map.Entry<String, Long> e : acc.entrySet()) {
            if (e.getValue().longValue() == 0) continue;
            ObjectNode o = arr.addObject();
            o.put("grupo", e.getKey());
            o.put("registros", e.getValue().longValue());
        }
        return arr;
    }

    private enum Campo { UF, REGIME }

    private static ArrayNode porChave(List<RegistroMigracao> regs, Campo campo) {
        Map<String, Integer> acc = new TreeMap<String, Integer>();
        for (RegistroMigracao m : regs) {
            String k = campo == Campo.UF ? m.uf() : m.regime();
            if (k == null || k.trim().isEmpty()) continue;
            Integer atual = acc.get(k);
            acc.put(k, Integer.valueOf((atual == null ? 0 : atual.intValue()) + 1));
        }
        ArrayNode arr = JSON.createArrayNode();
        for (Map.Entry<String, Integer> e : acc.entrySet()) {
            ObjectNode o = arr.addObject();
            o.put(campo == Campo.UF ? "uf" : "regime", e.getKey());
            o.put("total", e.getValue().intValue());
        }
        return arr;
    }

    /** Mensagens de erro que mais repetem — é a fila de trabalho do mapeamento. */
    private static ArrayNode errosFrequentes(List<RegistroMigracao> regs) {
        Map<String, int[]> acc = new LinkedHashMap<String, int[]>();
        Map<String, String> exemplo = new LinkedHashMap<String, String>();
        for (RegistroMigracao m : regs) {
            if (!m.falhou() || m.erro() == null) continue;
            String chave = resumirErro(m.erro());
            int[] v = acc.get(chave);
            if (v == null) { v = new int[1]; acc.put(chave, v); exemplo.put(chave, m.sistema()); }
            v[0]++;
        }
        List<Map.Entry<String, int[]>> lista = new ArrayList<Map.Entry<String, int[]>>(acc.entrySet());
        Collections.sort(lista, new Comparator<Map.Entry<String, int[]>>() {
            @Override public int compare(Map.Entry<String, int[]> a, Map.Entry<String, int[]> b) {
                return Integer.compare(b.getValue()[0], a.getValue()[0]);
            }
        });
        ArrayNode arr = JSON.createArrayNode();
        int i = 0;
        for (Map.Entry<String, int[]> e : lista) {
            if (i++ >= 8) break;
            ObjectNode o = arr.addObject();
            o.put("erro", e.getKey());
            o.put("total", e.getValue()[0]);
            o.put("sistema", exemplo.get(e.getKey()));
        }
        return arr;
    }

    /**
     * Agrupa erros parecidos: corta no primeiro detalhe variável (número, caminho, id) para que
     * "coluna X não existe na tabela Y" e a mesma falha em outro job caiam no mesmo grupo.
     */
    static String resumirErro(String msg) {
        String s = msg.trim();
        int corte = s.indexOf(" [SQLState");
        if (corte > 0) s = s.substring(0, corte);
        s = s.replaceAll("\\b[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}\\b", "<job>");
        s = s.replaceAll("\\b\\d+\\b", "N");
        if (s.length() > 160) s = s.substring(0, 157) + "...";
        return s;
    }

    private static double arred1(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return 0;
        return Math.round(v * 10) / 10.0;
    }
}

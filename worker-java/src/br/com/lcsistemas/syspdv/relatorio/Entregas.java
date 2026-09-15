package br.com.lcsistemas.syspdv.relatorio;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Quais migrações foram <b>entregues de fato</b> ao cliente — o que separa entrega de teste.
 *
 * <p><b>Por que não vive no .log.</b> Os relatórios são derivados dos arquivos de
 * {@code logs-migracoes/}, e a limpeza automática os remove pelo prazo de retenção. Uma
 * marca gravada dentro do log sumiria junto, levando embora justamente o controle que ela
 * existe para dar. Este arquivo fica ao lado do {@code duracoes.json}, na raiz do worker,
 * onde a faxina não mexe.
 *
 * <p><b>Por que guarda uma cópia dos dados.</b> Cada registro leva sistema e data da
 * migração, não só o nome do log. Assim o relatório de entregues continua correto depois
 * que o log for apagado — senão a entrega de agosto desapareceria do painel em setembro,
 * que é o mesmo defeito de novo, só mais devagar.
 *
 * <p>Agrupamento por <b>data da migração</b> (decisão do Ruan em 15/09/2026): casa com os
 * demais relatórios, que já usam essa data. A data da marcação fica guardada também, mas
 * é informativa.
 *
 * <p>Escrita serializada no monitor da classe: são poucos registros e cliques humanos, não
 * vale complicar com lock de arquivo.
 */
public final class Entregas {

    private static final Logger LOG = Logger.getLogger(Entregas.class.getName());
    private static final ObjectMapper JSON = new ObjectMapper();

    /** Ao lado do duracoes.json — fora de logs-migracoes/, que a retenção limpa. */
    private static final File ARQ =
        new File(System.getProperty("user.dir"), "entregues.json");

    private Entregas() {}

    /** Um log marcado como entregue. */
    public static final class Entrega {
        public final String arquivo;    // nome do .log; chave do registro
        public final String sistema;
        public final long   quando;     // data da MIGRAÇÃO (epoch ms) — é por ela que o dash agrupa
        public final long   marcadoEm;  // quando alguém marcou; informativo

        Entrega(String arquivo, String sistema, long quando, long marcadoEm) {
            this.arquivo = arquivo; this.sistema = sistema;
            this.quando = quando;   this.marcadoEm = marcadoEm;
        }
    }

    /** Tudo que está marcado, na ordem em que foi gravado. */
    public static synchronized List<Entrega> listar() {
        List<Entrega> out = new ArrayList<Entrega>();
        if (!ARQ.isFile()) return out;
        try {
            JsonNode raiz = JSON.readTree(ARQ);
            Iterator<Map.Entry<String, JsonNode>> it = raiz.fields();
            while (it.hasNext()) {
                Map.Entry<String, JsonNode> e = it.next();
                JsonNode v = e.getValue();
                out.add(new Entrega(
                    e.getKey(),
                    v.path("sistema").asText(""),
                    v.path("quando").asLong(0L),
                    v.path("marcadoEm").asLong(0L)));
            }
        } catch (Exception e) {
            // Arquivo corrompido não pode derrubar o painel inteiro: devolve vazio e avisa.
            LOG.warning("[Entregas] não consegui ler " + ARQ + ": " + e.getMessage());
        }
        return out;
    }

    /** Só os nomes de arquivo marcados — o que a tela precisa para desenhar os checkboxes. */
    public static List<String> arquivosEntregues() {
        List<String> out = new ArrayList<String>();
        for (Entrega e : listar()) out.add(e.arquivo);
        return out;
    }

    /**
     * Marca ou desmarca um log.
     *
     * <p>Desmarcar remove o registro — a marca é do operador e ele pode se corrigir; guardar
     * "já foi entregue e depois não foi" não serviria a ninguém.
     *
     * @param sistema e {@code quando} só são usados ao MARCAR (viram a cópia que sobrevive
     *                ao log). Ao desmarcar são ignorados.
     */
    public static synchronized void marcar(String arquivo, boolean entregue,
                                           String sistema, long quando) throws Exception {
        if (arquivo == null || arquivo.trim().isEmpty()) {
            throw new IllegalArgumentException("Arquivo do log não informado.");
        }
        // Nome de arquivo, nunca caminho: a chave vem do navegador e não pode virar
        // travessia de diretório nem chave esquisita no JSON.
        String chave = new File(arquivo).getName();

        Map<String, ObjectNode> atual = new LinkedHashMap<String, ObjectNode>();
        if (ARQ.isFile()) {
            try {
                JsonNode raiz = JSON.readTree(ARQ);
                Iterator<Map.Entry<String, JsonNode>> it = raiz.fields();
                while (it.hasNext()) {
                    Map.Entry<String, JsonNode> e = it.next();
                    if (e.getValue().isObject()) atual.put(e.getKey(), (ObjectNode) e.getValue());
                }
            } catch (Exception e) {
                LOG.warning("[Entregas] arquivo ilegível, recomeçando: " + e.getMessage());
            }
        }

        if (entregue) {
            ObjectNode o = JSON.createObjectNode();
            o.put("sistema", sistema == null ? "" : sistema);
            o.put("quando", quando);
            o.put("marcadoEm", System.currentTimeMillis());
            atual.put(chave, o);
        } else {
            atual.remove(chave);
        }

        ObjectNode saida = JSON.createObjectNode();
        for (Map.Entry<String, ObjectNode> e : atual.entrySet()) saida.set(e.getKey(), e.getValue());
        JSON.writerWithDefaultPrettyPrinter().writeValue(ARQ, saida);
    }

    /**
     * Quantas entregas por mês (chave {@code aaaa-MM}), pela data da MIGRAÇÃO.
     *
     * <p>Ordenado do mês mais antigo para o mais novo, que é como o gráfico desenha.
     */
    public static Map<String, Integer> porMes() {
        Map<String, Integer> contagem = new LinkedHashMap<String, Integer>();
        List<Entrega> lista = listar();
        List<String> meses = new ArrayList<String>();
        Map<String, Integer> bruto = new LinkedHashMap<String, Integer>();
        java.text.SimpleDateFormat fmt = new java.text.SimpleDateFormat("yyyy-MM");
        for (Entrega e : lista) {
            if (e.quando <= 0) continue;
            String mes = fmt.format(new java.util.Date(e.quando));
            Integer n = bruto.get(mes);
            if (n == null) { meses.add(mes); n = Integer.valueOf(0); }
            bruto.put(mes, Integer.valueOf(n.intValue() + 1));
        }
        Collections.sort(meses);
        for (String m : meses) contagem.put(m, bruto.get(m));
        return contagem;
    }

    /** Quantas entregas por sistema, da maior para a menor. */
    public static Map<String, Integer> porSistema() {
        Map<String, Integer> bruto = new LinkedHashMap<String, Integer>();
        for (Entrega e : listar()) {
            String s = (e.sistema == null || e.sistema.isEmpty()) ? "?" : e.sistema;
            Integer n = bruto.get(s);
            bruto.put(s, Integer.valueOf(n == null ? 1 : n.intValue() + 1));
        }
        List<Map.Entry<String, Integer>> ord = new ArrayList<Map.Entry<String, Integer>>(bruto.entrySet());
        Collections.sort(ord, (a, b) -> b.getValue().compareTo(a.getValue()));
        Map<String, Integer> out = new LinkedHashMap<String, Integer>();
        for (Map.Entry<String, Integer> e : ord) out.put(e.getKey(), e.getValue());
        return out;
    }
}

package br.com.lcsistemas.syspdv.unificador;

import br.com.lcsistemas.syspdv.unificador.modelo.AlocacaoProposta;
import br.com.lcsistemas.syspdv.unificador.modelo.ResultadoFilial;
import br.com.lcsistemas.syspdv.unificador.modelo.ResultadoUnificacao;
import br.com.lcsistemas.syspdv.unificador.step.ContagemStep;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Contrato da etapa 2 com a tela: como o pedido é lido e como o resultado é escrito.
 *
 * Separado do transporte HTTP e do Docker de propósito — é o que dá para testar sem
 * subir container nenhum.
 */
public final class UnificadorExecucao {

    private static final ObjectMapper JSON = new ObjectMapper();

    private UnificadorExecucao() {}

    // ── Entrada ─────────────────────────────────────────────────────────────

    /** Lê a alocação confirmada pelo operador. Não decide nada: só transcreve. */
    public static List<AlocacaoProposta> lerAlocacao(JsonNode corpo) {
        List<AlocacaoProposta> lista = new ArrayList<AlocacaoProposta>();
        for (JsonNode n : corpo.path("filiais")) {
            String schema = n.path("schema").asText("");
            if (schema.isEmpty()) continue;
            JsonNode local = n.path("idLocalEstoque");
            lista.add(new AlocacaoProposta(
                    schema,
                    n.path("idEmpresa").asInt(0),
                    (local.isMissingNode() || local.isNull()) ? null : Integer.valueOf(local.asInt()),
                    n.path("criarEmpresa").asBoolean(false),
                    n.path("criarLocal").asBoolean(false),
                    "confirmado pelo operador"));
        }
        return lista;
    }

    /** Escopo escolhido. Vazio = tudo, mesmo contrato da migração normal. */
    public static Set<String> lerTabelas(JsonNode corpo) {
        Set<String> tabelas = new LinkedHashSet<String>();
        for (JsonNode n : corpo.path("tabelas")) {
            String t = n.asText("").trim().toUpperCase();
            if (!t.isEmpty()) tabelas.add(t);
        }
        return tabelas;
    }

    /**
     * O fallback de produto por nome vem LIGADO — é o padrão da spec. A tela mostra
     * antes quantos produtos casariam só por nome e permite desligar.
     */
    public static boolean lerDedupPorNome(JsonNode corpo) {
        JsonNode n = corpo.path("dedupProdutoPorNome");
        return n.isMissingNode() || n.isNull() || n.asBoolean(true);
    }

    // ── Saída ───────────────────────────────────────────────────────────────

    public static String montarJson(ResultadoUnificacao r) throws IOException {
        ObjectNode raiz = JSON.createObjectNode();
        raiz.put("jobId",   r.getJobId());
        raiz.put("status",  "CONCLUIDO");
        // O nome real do que foi gerado — hoje o .zip. Fixar ".sql" aqui fazia o
        // portal anunciar um arquivo com extensao diferente da que baixa.
        raiz.put("arquivo", new java.io.File(r.getCaminhoArquivo()).getName());
        raiz.put("tamanhoBytes", r.getTamanhoBytes());

        ArrayNode filiais = raiz.putArray("filiais");
        for (ResultadoFilial f : r.getFiliais()) {
            ObjectNode n = filiais.addObject();
            n.put("schema",         f.getSchema());
            n.put("arquivo",        f.getArquivo());
            n.put("idEmpresa",      f.getIdEmpresa());
            n.put("idLocalEstoque", f.getIdLocalEstoque());
            n.put("totalInserido",  f.totalInserido());

            ArrayNode steps = n.putArray("steps");
            for (ContagemStep c : f.getContagens()) {
                ObjectNode s = steps.addObject();
                s.put("step",      c.getNome());
                s.put("inseridos", c.getInseridos());
                s.put("ignorados", c.getIgnorados());
                s.put("erros",     c.getErros());
                s.put("detalhe",   c.getDetalhe());
            }

            ArrayNode erros = n.putArray("amostraErros");
            for (String e : f.getAmostraErros()) erros.add(e);
        }
        return JSON.writerWithDefaultPrettyPrinter().writeValueAsString(raiz);
    }
}

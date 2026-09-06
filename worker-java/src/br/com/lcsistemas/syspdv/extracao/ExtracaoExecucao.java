package br.com.lcsistemas.syspdv.extracao;

import br.com.lcsistemas.syspdv.extracao.modelo.EmpresaAlvo;
import br.com.lcsistemas.syspdv.extracao.modelo.ResultadoExtracao;
import br.com.lcsistemas.syspdv.unificador.step.ContagemStep;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Contrato da extração com a tela: como o pedido é lido e como o resultado é escrito.
 *
 * Separado do transporte HTTP e do Docker de propósito — é o que dá para testar sem
 * subir container nenhum.
 */
public final class ExtracaoExecucao {

    private static final ObjectMapper JSON = new ObjectMapper();

    private ExtracaoExecucao() {}

    // ── Entrada ─────────────────────────────────────────────────────────────

    /**
     * O nome do banco enviado. Aceita {@code arquivo} (string) e {@code arquivos}
     * (lista, primeiro item) porque a tela reaproveita o mesmo upload da unificação,
     * que sempre manda lista. É NOME, nunca caminho — quem resolve dentro da pasta do
     * job é o {@code CaminhoSeguro}.
     */
    public static String lerArquivo(JsonNode corpo) {
        String direto = corpo.path("arquivo").asText("").trim();
        if (!direto.isEmpty()) return direto;
        for (JsonNode n : corpo.path("arquivos")) {
            String nome = n.asText("").trim();
            if (!nome.isEmpty()) return nome;
        }
        return "";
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

    // ── Saída ───────────────────────────────────────────────────────────────

    public static String montarJson(ResultadoExtracao r) throws IOException {
        ObjectNode raiz = JSON.createObjectNode();
        raiz.put("jobId",  r.getJobId());
        raiz.put("status", "CONCLUIDO");
        // O nome real do que foi gerado — hoje o .zip. Fixar ".sql" aqui fazia o
        // portal anunciar um arquivo com extensao diferente da que baixa.
        raiz.put("arquivo", new java.io.File(r.getCaminhoArquivo()).getName());
        raiz.put("tamanhoBytes", r.getTamanhoBytes());

        ArrayNode empresas = raiz.putArray("empresas");
        for (EmpresaAlvo e : r.getEmpresas()) {
            ObjectNode n = empresas.addObject();
            n.put("idEmpresa",      e.getIdEmpresa());
            n.put("idLocalEstoque", e.getIdLocalEstoque());
        }

        ArrayNode steps = raiz.putArray("steps");
        for (ContagemStep c : r.getSteps()) {
            ObjectNode s = steps.addObject();
            s.put("step",      c.getNome());
            s.put("inseridos", c.getInseridos());
            s.put("ignorados", c.getIgnorados());
            s.put("erros",     c.getErros());
            s.put("detalhe",   c.getDetalhe());
        }

        ArrayNode erros = raiz.putArray("amostraErros");
        for (String e : r.getAmostraErros()) erros.add(e);

        return JSON.writerWithDefaultPrettyPrinter().writeValueAsString(raiz);
    }
}

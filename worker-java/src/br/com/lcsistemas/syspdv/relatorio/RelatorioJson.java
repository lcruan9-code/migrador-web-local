package br.com.lcsistemas.syspdv.relatorio;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.util.List;
import java.util.Map;

/**
 * Converte {@link RegistroMigracao} no JSON que o painel e a API pública devolvem.
 *
 * <p>Fica separado do registro para que a leitura do log não dependa de Jackson, e separado do
 * AppWorker para que o contrato da API viva junto do resto do relatório.
 */
public final class RelatorioJson {

    private static final ObjectMapper M = new ObjectMapper();

    private RelatorioJson() {}

    /** Uma migração. {@code comSteps} inclui a quebra por step (a tela de detalhe usa). */
    public static ObjectNode migracao(RegistroMigracao r, boolean comSteps) {
        ObjectNode o = M.createObjectNode();
        o.put("job",          r.jobId());
        o.put("sistema",      r.sistema());
        o.put("status",       r.status());
        o.put("inicio",       r.inicioMs());
        o.put("fim",          r.fimMs());
        o.put("duracaoSeg",   r.duracaoSeg());
        o.put("arquivo",      r.arquivoOrigem());
        o.put("uf",           r.uf());
        o.put("cidade",       r.cidade());
        o.put("regime",       r.regime());
        o.put("tamanhoMB",    r.tamanhoMB());
        o.put("registros",    r.totalInseridos());
        o.put("ignorados",    r.totalIgnorados());
        o.put("comErro",      r.totalErros());
        o.put("lcWeb",        r.lcWeb());
        o.put("erro",         r.erro());
        o.put("arquivoLog",   r.arquivoLog());
        ArrayNode tabs = o.putArray("tabelas");
        for (String t : r.tabelas()) tabs.add(t);
        if (comSteps) {
            ArrayNode steps = o.putArray("steps");
            for (Map.Entry<String, int[]> e : r.porStep().entrySet()) {
                ObjectNode s = steps.addObject();
                s.put("step",      e.getKey());
                s.put("grupo",     RegistroMigracao.grupoDoStep(e.getKey()));
                s.put("inseridos", e.getValue()[0]);
                s.put("ignorados", e.getValue()[1]);
                s.put("erros",     e.getValue()[2]);
            }
        }
        return o;
    }

    /**
     * Lista paginada. {@code limite <= 0} devolve tudo.
     *
     * @return objeto com {@code total} (antes do corte) e {@code itens}
     */
    public static ObjectNode lista(List<RegistroMigracao> regs, int limite, int offset) {
        ObjectNode raiz = M.createObjectNode();
        raiz.put("total", regs.size());
        int ini = Math.max(0, offset);
        int fim = limite > 0 ? Math.min(regs.size(), ini + limite) : regs.size();
        raiz.put("offset", ini);
        ArrayNode itens = raiz.putArray("itens");
        for (int i = ini; i < fim; i++) itens.add(migracao(regs.get(i), false));
        return raiz;
    }
}

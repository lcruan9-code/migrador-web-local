package br.com.lcsistemas.syspdv.extracao;

import br.com.lcsistemas.syspdv.firebird.GerenciadorFirebird.LogCallback;
import br.com.lcsistemas.syspdv.unificador.step.ContagemStep;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Estado de UMA rodada de extração.
 *
 * Diferente do {@code UnificadorContexto}, aqui existe um schema só: a extração
 * sanea um banco, não junta dois. Por isso não há matriz/filial, e também não há
 * empresa nem local fixos no contexto — quem manda nisso é o
 * {@link br.com.lcsistemas.syspdv.extracao.modelo.EmpresaAlvo} de cada volta do
 * EstoqueStep, já que todas as empresas do banco são preservadas.
 *
 * O {@link ContagemStep} é reusado do unificador de propósito: é um contador puro,
 * sem nada de unificação dentro, e duplicá-lo só criaria duas verdades sobre como um
 * step relata o que fez.
 */
public class ExtracaoContexto {

    /** Padrões do LC usados pelos steps. */
    public static final int ID_USUARIO_PADRAO       = 1;
    public static final int ID_NATOP_AJUSTE_ENTRADA = 13;  // AJUSTE POR CORRECAO DE DIVERGENCIA (ENTRADA)

    private final Connection  conn;
    private final String      schema;
    private final Set<String> tabelas;
    private final LogCallback log;

    /** Contadores por step, na ordem em que os steps rodaram. */
    private final Map<String, ContagemStep> contagens =
            new LinkedHashMap<String, ContagemStep>();

    /** Amostra de erros por linha — no máximo AMOSTRA_MAX, para não inundar o relatório. */
    public static final int AMOSTRA_MAX = 20;
    private final List<String> amostraErros = new ArrayList<String>();

    public ExtracaoContexto(Connection conn, String schema, Set<String> tabelas, LogCallback log) {
        this.conn    = conn;
        this.schema  = schema;
        this.tabelas = tabelas;
        this.log     = (log != null) ? log : msg -> {};
    }

    public Connection getConn()   { return conn; }
    public String     getSchema() { return schema; }

    /**
     * Escopo escolhido pelo operador. Conjunto vazio (ou nulo) significa "tudo" —
     * mesmo contrato do unificador, inclusive os apelidos que a tela manda (o
     * catálogo de grupos usa FORNECEDORES no plural e quebra estoque em
     * ESTOQUE_SALDO/AJUSTE_ESTOQUE). Sem os apelidos um step ficaria fora do escopo
     * sem ninguém perceber, e o resultado sairia incompleto em silêncio.
     */
    public boolean quer(String tabela) {
        if (tabelas == null || tabelas.isEmpty()) return true;
        if (tabelas.contains(tabela)) return true;
        for (String apelido : apelidos(tabela)) {
            if (tabelas.contains(apelido)) return true;
        }
        return false;
    }

    private static String[] apelidos(String tabela) {
        if ("FORNECEDOR".equals(tabela)) return new String[]{ "FORNECEDORES" };
        if ("ESTOQUE".equals(tabela))    return new String[]{ "ESTOQUE_SALDO", "AJUSTE_ESTOQUE" };
        return new String[0];
    }

    public void log(String msg) { log.log(msg); }

    public ContagemStep contagem(String step) {
        ContagemStep c = contagens.get(step);
        if (c == null) { c = new ContagemStep(step); contagens.put(step, c); }
        return c;
    }

    public Map<String, ContagemStep> getContagens() {
        return Collections.unmodifiableMap(contagens);
    }

    /** Guarda uma amostra do erro de uma linha. Nunca deixa o erro passar em branco. */
    public void guardarAmostraErro(String step, String msg) {
        if (amostraErros.size() < AMOSTRA_MAX) {
            amostraErros.add("[" + step + "] " + msg);
        }
    }

    public List<String> getAmostraErros() {
        return Collections.unmodifiableList(amostraErros);
    }
}

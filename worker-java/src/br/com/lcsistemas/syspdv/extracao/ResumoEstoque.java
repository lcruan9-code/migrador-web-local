package br.com.lcsistemas.syspdv.extracao;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * O que o EstoqueStep gravou, por empresa — para a conferência final poder cobrar.
 *
 * A conferência do fim da rodada não consegue reler a origem: a extração reescreve
 * o {@code estoquesaldo} no lugar. Sem este retrato, o único jeito de "conferir" o
 * estoque no fim seria comparar o resultado com ele mesmo.
 */
public final class ResumoEstoque {

    private final Map<Integer, Long>       linhas  = new LinkedHashMap<Integer, Long>();
    private final Map<Integer, BigDecimal> gravado = new LinkedHashMap<Integer, BigDecimal>();
    private final Map<Integer, BigDecimal> origem  = new LinkedHashMap<Integer, BigDecimal>();

    public void registrar(int idEmpresa, long qtdLinhas,
                          BigDecimal totalGravado, BigDecimal totalOrigem) {
        Integer chave = Integer.valueOf(idEmpresa);
        linhas.put(chave, Long.valueOf(qtdLinhas));
        gravado.put(chave, totalGravado == null ? BigDecimal.ZERO : totalGravado);
        origem.put(chave,  totalOrigem  == null ? BigDecimal.ZERO : totalOrigem);
    }

    public Map<Integer, Long>       getLinhas()  { return Collections.unmodifiableMap(linhas);  }
    public Map<Integer, BigDecimal> getGravado() { return Collections.unmodifiableMap(gravado); }
    public Map<Integer, BigDecimal> getOrigem()  { return Collections.unmodifiableMap(origem);  }
}

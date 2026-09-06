package br.com.lcsistemas.syspdv.extracao;

import java.math.BigDecimal;

/**
 * O que o EstoqueStep gravou, para a conferência final poder comparar sem refazer
 * a conta.
 *
 * Guarda um total só, não um por empresa: os saldos ficam nos locais em que já
 * estavam, então não há redistribuição a acompanhar — o número que importa é o
 * mesmo antes e depois.
 */
public final class ResumoEstoque {

    private long       linhas;
    private BigDecimal total = BigDecimal.ZERO;

    public void registrar(long qtdLinhas, BigDecimal totalGravado) {
        this.linhas = qtdLinhas;
        this.total  = (totalGravado == null) ? BigDecimal.ZERO : totalGravado;
    }

    public long       getLinhas() { return linhas; }
    public BigDecimal getTotal()  { return total;  }
}

package br.com.lcsistemas.syspdv.totalcontrol.step;

/**
 * TOTAL CONTROL ({@code PRODUTOS.FABRICANTE}) &rarr; {@code lc_sistemas.fabricante}.
 *
 * <p>Também é texto dentro do produto. <b>Na base de referência o campo vem vazio nos 5.258
 * produtos</b> e este step insere zero — a loja nunca preencheu fabricante. O step existe
 * porque o campo é povoado em outras instalações do sistema.
 */
public class TcFabricanteStep extends TcCadastroStep {

    /** Fabricantes que o LC já traz na instalação. */
    private static final int FABRICANTE_FIXOS = 1;

    @Override public String getNome() { return "FabricanteStep"; }

    @Override String tabelaDestino() { return "fabricante"; }
    @Override int registrosFixos()   { return FABRICANTE_FIXOS; }
    @Override String chaveMapa()     { return TcUtil.MAPA_FABRICANTE; }
    @Override String colunas()       { return "nome, datahora_alteracao, ativo"; }
    @Override String valores()       { return "?, NOW(), 1"; }
    @Override String colunaOrigem()  { return "FABRICANTE"; }

    @Override
    String normalizar(String bruto) {
        return (bruto == null ? "" : bruto).trim().toUpperCase();
    }
}

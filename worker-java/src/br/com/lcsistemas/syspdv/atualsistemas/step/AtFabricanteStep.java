package br.com.lcsistemas.syspdv.atualsistemas.step;

/**
 * ATUAL SISTEMAS ({@code formar}) &rarr; {@code lc_sistemas.fabricante}.
 *
 * <p>A marca tem tabela própria e o produto aponta pelo {@code cadpro.marca}, então a chave do
 * mapa é esse código. São 21 na base de referência.
 */
public class AtFabricanteStep extends AtCadastroStep {

    /** Fabricantes que o LC já traz na instalação. */
    private static final int FABRICANTE_FIXOS = 1;

    @Override public String getNome() { return "FabricanteStep"; }

    @Override String tabelaDestino() { return "fabricante"; }
    @Override int registrosFixos()   { return FABRICANTE_FIXOS; }
    @Override String chaveMapa()     { return AtUtil.MAPA_FABRICANTE; }
    @Override String colunas()       { return "nome, datahora_alteracao, ativo"; }
    @Override String valores()       { return "?, NOW(), 1"; }

    @Override
    String consultaOrigem() {
        return "SELECT marca, descricao FROM " + AtUtil.SCHEMA + ".formar ORDER BY descricao";
    }

    /** {@code fabricante.nome} é varchar(150). */
    @Override
    String normalizar(String bruto) {
        String n = (bruto == null ? "" : bruto).trim().toUpperCase();
        return n.isEmpty() ? "" : fit(n, 150);
    }
}

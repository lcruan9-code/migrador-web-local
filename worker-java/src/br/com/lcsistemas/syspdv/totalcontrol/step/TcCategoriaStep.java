package br.com.lcsistemas.syspdv.totalcontrol.step;

/**
 * TOTAL CONTROL ({@code PRODUTOS.GRUPO}) &rarr; {@code lc_sistemas.categoria}.
 *
 * <p>O grupo é texto dentro do produto, não chave: a {@code GRUPOPRODUTOS} tem 2 linhas e a
 * {@code FATGRUPO} 187, mas quem manda no produto é o texto. Na base de referência são dois
 * grupos de verdade — {@code GERAL} (5.157) e {@code ACOUGUE} (94) —, e 7 produtos sem grupo.
 */
public class TcCategoriaStep extends TcCadastroStep {

    /** Categorias que o LC já traz na instalação. */
    private static final int CATEGORIA_FIXAS = 1;

    @Override public String getNome() { return "CategoriaStep"; }

    @Override String tabelaDestino() { return "categoria"; }
    @Override int registrosFixos()   { return CATEGORIA_FIXAS; }
    @Override String chaveMapa()     { return TcUtil.MAPA_CATEGORIA; }
    @Override String colunas()       { return "nome, comissao, pode_gourmet, datahora_alteracao, ativo"; }
    @Override String valores()       { return "?, 0, 'SIM', NOW(), 1"; }
    @Override String colunaOrigem()  { return "GRUPO"; }

    @Override
    String normalizar(String bruto) {
        return (bruto == null ? "" : bruto).trim().toUpperCase();
    }
}

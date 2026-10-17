package br.com.lcsistemas.syspdv.solucaomendes.step;

/**
 * SOLUÇÃO MENDES ({@code GRUPOS}) &rarr; {@code lc_sistemas.categoria}.
 *
 * <p>São 4 na base de referência, e são a classificação de farmácia: DIVERSOS (1.233
 * produtos), ÉTICO (32), GENÉRICO (1.236) e SIMILAR (1.919).
 *
 * <p><b>Não há subcategoria para migrar.</b> As tabelas {@code SUBGRUPOS}, {@code GRUPOS1},
 * {@code FAMILIA}, {@code LINHA} e {@code COLECAO} existem e estão todas vazias, e os campos
 * correspondentes do produto ({@code SGR_CODIGO}, {@code GR1_CODIGO}, {@code FAM_CODIGO})
 * estão zerados nos 4.420.
 */
public class SmCategoriaStep extends SmCadastroStep {

    /** Categorias que o LC já traz na instalação. */
    private static final int CATEGORIA_FIXAS = 1;

    @Override public String getNome() { return "CategoriaStep"; }

    @Override String tabelaDestino() { return "categoria"; }
    @Override int registrosFixos()   { return CATEGORIA_FIXAS; }
    @Override String chaveMapa()     { return SmUtil.MAPA_CATEGORIA; }
    @Override String colunas() {
        return "nome, comissao, pode_gourmet, datahora_alteracao, ativo";
    }
    @Override String valores() { return "?, 0.000, 'SIM', NOW(), 1"; }

    @Override
    String consultaOrigem() {
        return "SELECT GRU_CODIGO, GRU_DESCRICAO FROM GRUPOS ORDER BY GRU_CODIGO";
    }

    @Override
    String normalizar(String bruto) {
        String n = (bruto == null ? "" : bruto).trim().toUpperCase();
        return n.isEmpty() ? "" : fit(n, 45);
    }
}

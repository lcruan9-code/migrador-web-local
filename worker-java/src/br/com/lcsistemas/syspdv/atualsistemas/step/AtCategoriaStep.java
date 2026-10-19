package br.com.lcsistemas.syspdv.atualsistemas.step;

/**
 * ATUAL SISTEMAS ({@code estgru}) &rarr; {@code lc_sistemas.categoria}.
 *
 * <p>O produto aponta pelo {@code cadpro.grupo}, então a chave do mapa é esse código. São 7 na
 * base de referência.
 *
 * <p>A comissão à vista do grupo ({@code com_avista}) vai junto, como no script do setor, e o
 * grupo genérico ("diversos") fica de fora — o LC já tem a categoria 1 para ele.
 *
 * <p><b>Não há subcategoria</b>: o ATUAL SISTEMAS classifica o produto em um nível só.
 */
public class AtCategoriaStep extends AtCadastroStep {

    /** Categorias que o LC já traz na instalação. */
    private static final int CATEGORIA_FIXAS = 1;

    @Override public String getNome() { return "CategoriaStep"; }

    @Override String tabelaDestino() { return "categoria"; }
    @Override int registrosFixos()   { return CATEGORIA_FIXAS; }
    @Override String chaveMapa()     { return AtUtil.MAPA_CATEGORIA; }
    @Override String colunas() {
        return "nome, comissao, pode_gourmet, datahora_alteracao, ativo";
    }
    @Override String valores() { return "?, 0.000, 'SIM', NOW(), 1"; }

    @Override
    String consultaOrigem() {
        return "SELECT grupo, descricao FROM " + AtUtil.SCHEMA + ".estgru ORDER BY descricao";
    }

    @Override
    String normalizar(String bruto) {
        String n = (bruto == null ? "" : bruto).trim().toUpperCase();
        return AtUtil.generico(n) ? "" : fit(n, 45);
    }
}

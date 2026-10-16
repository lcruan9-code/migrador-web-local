package br.com.lcsistemas.syspdv.alterdata.step;

/**
 * ALTERDATA SHOP ({@code wshop.familia}) &rarr; {@code lc_sistemas.subcategoria}.
 *
 * <p><b>A família não pertence a um grupo</b> no ALTERDATA: são duas listas independentes, e
 * quem aponta para a família é o {@code detalhe} ({@code detalhe.idfamilia}), não o produto.
 * Por isso toda subcategoria entra pendurada na categoria 1 — é o mesmo que o script do setor
 * faz ({@code select 1, dsfamilia}).
 *
 * <p>Na base de referência são 2 famílias (laticínios, salgado) usadas por 68 produtos.
 */
public class AdSubcategoriaStep extends AdCadastroStep {

    /** Subcategorias que o LC já traz na instalação. */
    private static final int SUBCATEGORIA_FIXAS = 1;
    /** Categoria genérica do LC, dona das subcategorias que a origem não hierarquiza. */
    private static final int CATEGORIA_PADRAO = 1;

    @Override public String getNome() { return "SubcategoriaStep"; }

    @Override String tabelaDestino() { return "subcategoria"; }
    @Override int registrosFixos()   { return SUBCATEGORIA_FIXAS; }
    @Override String chaveMapa()     { return AdUtil.MAPA_SUBCATEGORIA; }
    @Override String colunas()       { return "id_categoria, nome, datahora_alteracao, ativo"; }
    @Override String valores()       { return CATEGORIA_PADRAO + ", ?, NOW(), 1"; }

    @Override
    String consultaOrigem() {
        return "SELECT idfamilia, dsfamilia FROM " + AdUtil.SCHEMA + ".familia ORDER BY dsfamilia";
    }

    @Override
    String normalizar(String bruto) {
        String n = (bruto == null ? "" : bruto).trim().toUpperCase();
        return AdUtil.generico(n) ? "" : fit(n, 45);
    }
}

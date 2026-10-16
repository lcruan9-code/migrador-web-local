package br.com.lcsistemas.syspdv.alterdata.step;

/**
 * ALTERDATA SHOP ({@code wshop.grupo}) &rarr; {@code lc_sistemas.categoria}.
 *
 * <p>O produto aponta para o grupo por {@code idgrupo}, então a chave do mapa é esse id. Na
 * base de referência são 8 grupos e 918 dos 933 produtos têm um.
 *
 * <p>A caixa varia na origem ({@code BEBIDAS} e {@code bebida}, {@code PADARIA} e
 * {@code pão frances}) e a categoria entra em maiúscula; nomes diferentes continuam cadastros
 * diferentes — juntar "BEBIDA" com "BEBIDAS" seria decidir pelo cliente.
 */
public class AdCategoriaStep extends AdCadastroStep {

    /** Categorias que o LC já traz na instalação. */
    private static final int CATEGORIA_FIXAS = 1;

    @Override public String getNome() { return "CategoriaStep"; }

    @Override String tabelaDestino() { return "categoria"; }
    @Override int registrosFixos()   { return CATEGORIA_FIXAS; }
    @Override String chaveMapa()     { return AdUtil.MAPA_CATEGORIA; }
    @Override String colunas() {
        return "nome, comissao, pode_gourmet, datahora_alteracao, ativo";
    }
    @Override String valores() { return "?, 0.000, 'SIM', NOW(), 1"; }

    @Override
    String consultaOrigem() {
        return "SELECT idgrupo, nmgrupo FROM " + AdUtil.SCHEMA + ".grupo ORDER BY nmgrupo";
    }

    @Override
    String normalizar(String bruto) {
        String n = (bruto == null ? "" : bruto).trim().toUpperCase();
        return AdUtil.generico(n) ? "" : fit(n, 45);
    }
}

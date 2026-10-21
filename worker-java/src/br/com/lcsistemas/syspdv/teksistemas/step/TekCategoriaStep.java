package br.com.lcsistemas.syspdv.teksistemas.step;

/**
 * TEK Sistemas ({@code CLASSE}) &rarr; {@code lc_sistemas.categoria}.
 *
 * <p>O produto aponta pelo {@code PRODUTO.FRK_CLASSE}, então a chave do mapa é esse código.
 *
 * <p><b>A farmácia não classifica nada.</b> Na base de referência a {@code CLASSE} tem uma
 * linha só — "GERAL" —, e os 13.872 produtos apontam para ela. A estrutura existe no TEK
 * (há {@code SUBCLASSE}, {@code LINHA}, {@code CLASSETERAPEUTICA}), mas está toda vazia. O
 * step migra o que há; se o cliente tiver uma base classificada de verdade, ela vem junto sem
 * mudar uma linha daqui.
 */
public class TekCategoriaStep extends TekCadastroStep {

    /** Categorias que o LC já traz na instalação. */
    private static final int CATEGORIA_FIXAS = 1;

    @Override public String getNome() { return "CategoriaStep"; }

    @Override String tabelaDestino() { return "categoria"; }
    @Override int registrosFixos()   { return CATEGORIA_FIXAS; }
    @Override String chaveMapa()     { return TekUtil.MAPA_CATEGORIA; }
    @Override String colunas() {
        return "nome, comissao, pode_gourmet, datahora_alteracao, ativo";
    }
    @Override String valores() { return "?, 0.000, 'SIM', NOW(), 1"; }

    @Override
    String consultaOrigem() {
        return "SELECT PRK, DESCRICAO FROM CLASSE ORDER BY DESCRICAO";
    }

    /** {@code categoria.nome} é varchar(45). */
    @Override
    String normalizar(String bruto) {
        String n = (bruto == null ? "" : bruto).trim().toUpperCase();
        return n.isEmpty() ? "" : fit(n, 45);
    }
}

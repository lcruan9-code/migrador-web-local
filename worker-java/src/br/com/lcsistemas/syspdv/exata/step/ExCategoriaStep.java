package br.com.lcsistemas.syspdv.exata.step;

/**
 * EXATA ({@code GRUPO}) &rarr; {@code lc_sistemas.categoria}.
 *
 * <p>O produto aponta pelo {@code PRODUTO.GRUPO}, que casa com {@code GRUPO.CODIGO} — essa é a
 * chave do mapa. São 3 na base de referência.
 *
 * <p>O script exige {@code length(descricao) > 1}: o grupo de descrição vazia ou de uma letra
 * não vira categoria, fica com a 1 que o LC já traz.
 */
public class ExCategoriaStep extends ExCadastroStep {

    /** Categorias que o LC já traz na instalação. */
    private static final int CATEGORIA_FIXAS = 1;

    @Override public String getNome() { return "CategoriaStep"; }

    @Override String tabelaDestino() { return "categoria"; }
    @Override int registrosFixos()   { return CATEGORIA_FIXAS; }
    @Override String chaveMapa()     { return ExUtil.MAPA_CATEGORIA; }
    @Override String colunas() {
        return "nome, comissao, pode_gourmet, datahora_alteracao, ativo";
    }
    @Override String valores() { return "?, 0.000, '', NOW(), 1"; }

    @Override
    String consultaOrigem() {
        return "SELECT CODIGO, DESCRICAO FROM GRUPO ORDER BY DESCRICAO";
    }

    /** {@code categoria.nome} é varchar(45); o script descarta descrição de 1 caractere. */
    @Override
    String normalizar(String bruto) {
        String n = (bruto == null ? "" : bruto).trim().toUpperCase();
        return n.length() > 1 ? fit(n, 45) : "";
    }
}

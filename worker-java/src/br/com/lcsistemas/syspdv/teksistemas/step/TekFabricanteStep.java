package br.com.lcsistemas.syspdv.teksistemas.step;

/**
 * TEK Sistemas ({@code FABRICANTE}) &rarr; {@code lc_sistemas.fabricante}.
 *
 * <p>O fabricante tem tabela própria (com CNPJ, endereço e contato, que o LC não guarda para
 * marca) e o produto aponta pelo {@code PRODUTO.FRK_FABRICANTE} — essa é a chave do mapa. São
 * 672 na base de referência, preenchidos em <b>todos</b> os 13.872 produtos. É a única
 * classificação viva do cadastro.
 *
 * <p>O nome vem do {@code NOMEFANTASIA}; quando ele falta, da {@code RAZAOSOCIAL}.
 */
public class TekFabricanteStep extends TekCadastroStep {

    /** Fabricantes que o LC já traz na instalação. */
    private static final int FABRICANTE_FIXOS = 1;

    @Override public String getNome() { return "FabricanteStep"; }

    @Override String tabelaDestino() { return "fabricante"; }
    @Override int registrosFixos()   { return FABRICANTE_FIXOS; }
    @Override String chaveMapa()     { return TekUtil.MAPA_FABRICANTE; }
    @Override String colunas()       { return "nome, datahora_alteracao, ativo"; }
    @Override String valores()       { return "?, NOW(), 1"; }

    @Override
    String consultaOrigem() {
        return "SELECT PRK, COALESCE(NULLIF(TRIM(NOMEFANTASIA), ''), RAZAOSOCIAL) "
             + "FROM FABRICANTE ORDER BY 2";
    }

    /** {@code fabricante.nome} é varchar(150). */
    @Override
    String normalizar(String bruto) {
        String n = (bruto == null ? "" : bruto).trim().toUpperCase();
        return n.isEmpty() ? "" : fit(n, 150);
    }
}

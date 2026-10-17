package br.com.lcsistemas.syspdv.solucaomendes.step;

/**
 * SOLUÇÃO MENDES ({@code PRODUTO.PRO_MARCA}) &rarr; {@code lc_sistemas.fabricante}.
 *
 * <p>A tabela {@code FABRIC} existe mas está <b>vazia</b>: o fabricante é texto livre dentro do
 * produto. São 464 distintos em 4.035 produtos, e são laboratórios — CIMED (302), GEOLAB (192),
 * TEUTO (164), UNIÃO QUÍMICA (161), EMS (108).
 *
 * <p>A chave do mapa é o próprio texto em maiúscula, que é como o produto o guarda.
 */
public class SmFabricanteStep extends SmCadastroStep {

    /** Fabricantes que o LC já traz na instalação. */
    private static final int FABRICANTE_FIXOS = 1;

    @Override public String getNome() { return "FabricanteStep"; }

    @Override String tabelaDestino() { return "fabricante"; }
    @Override int registrosFixos()   { return FABRICANTE_FIXOS; }
    @Override String chaveMapa()     { return SmUtil.MAPA_FABRICANTE; }
    @Override String colunas()       { return "nome, datahora_alteracao, ativo"; }
    @Override String valores()       { return "?, NOW(), 1"; }

    @Override
    String consultaOrigem() {
        return "SELECT PRO_MARCA, PRO_MARCA FROM PRODUTO WHERE PRO_MARCA IS NOT NULL";
    }

    /** {@code fabricante.nome} é varchar(150) — cabe o nome do laboratório inteiro. */
    @Override
    String normalizar(String bruto) {
        String n = (bruto == null ? "" : bruto).trim().toUpperCase();
        return n.isEmpty() ? "" : fit(n, 150);
    }
}

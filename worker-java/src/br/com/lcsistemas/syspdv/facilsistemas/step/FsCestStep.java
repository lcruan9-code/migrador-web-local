package br.com.lcsistemas.syspdv.facilsistemas.step;

/**
 * FACIL SISTEMAS ({@code PRODUTOS.PRODUTO_CEST}) &rarr; {@code lc_sistemas.cest}.
 *
 * <p>O CEST está no próprio produto, não é deduzido do NCM — é o
 * {@code where length(produto_cest)=7 group by produto_cest} do script. Na base de referência
 * 4.897 dos 5.973 produtos têm CEST de 7 dígitos, 1.075 estão nulos e um vale {@code '0'}.
 *
 * <p>O {@code ncm} e a {@code descricao} entram vazios, como no script: a origem não tem o
 * NCM do CEST, e inventar um casamento aqui seria pior que deixar o LC resolver.
 */
public class FsCestStep extends FsCadastroStep {

    /** CESTs que o LC já traz na instalação. */
    private static final int CEST_FIXOS = 1;

    @Override public String getNome() { return "CestStep"; }

    @Override String tabelaDestino() { return "cest"; }
    @Override int registrosFixos()   { return CEST_FIXOS; }
    @Override String chaveMapa()     { return FsUtil.MAPA_CEST; }
    @Override String colunas()       { return "cest, ncm, descricao"; }
    @Override String valores()       { return "?, '00000000', ''"; }

    @Override
    String consultaOrigem() {
        return "SELECT PRODUTO_CEST, PRODUTO_CEST FROM PRODUTOS WHERE PRODUTO_CEST IS NOT NULL";
    }

    @Override Object[] valoresDe(String valor, String extra) { return new Object[]{ valor }; }

    @Override String chaveDe(String chaveBruta, String valorNormalizado) { return valorNormalizado; }

    @Override String normalizar(String bruto) { return FsUtil.normCest(bruto); }
}

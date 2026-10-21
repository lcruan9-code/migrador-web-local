package br.com.lcsistemas.syspdv.teksistemas.step;

/**
 * TEK Sistemas ({@code PRODUTO.FRK_CEST}) &rarr; {@code lc_sistemas.cest}.
 *
 * <p>O CEST está <b>no próprio produto</b>, não é deduzido do NCM. Na base de referência 6.562
 * produtos têm CEST — mas só <b>três códigos distintos</b>: {@code 2004800} em 6.559,
 * {@code 1702600} em 2 e {@code 1708400} em 1.
 *
 * <p>Repare na contradição da origem: quase todo produto com CEST grava NCM {@code '00000000'}.
 * O LC aceita os dois campos separados, então o CEST entra mesmo sem NCM ao lado.
 */
public class TekCestStep extends TekCadastroStep {

    /** CESTs que o LC já traz na instalação. */
    private static final int CEST_FIXOS = 1;

    @Override public String getNome() { return "CestStep"; }

    @Override String tabelaDestino() { return "cest"; }
    @Override int registrosFixos()   { return CEST_FIXOS; }
    @Override String chaveMapa()     { return TekUtil.MAPA_CEST; }
    @Override String colunas()       { return "cest, ncm, descricao"; }
    @Override String valores()       { return "?, '00000000', ''"; }

    @Override
    String consultaOrigem() {
        return "SELECT FRK_CEST, FRK_CEST FROM PRODUTO WHERE FRK_CEST IS NOT NULL";
    }

    @Override Object[] valoresDe(String valor) { return new Object[]{ valor }; }

    @Override String normalizar(String bruto) { return TekUtil.normCest(bruto); }
}

package br.com.lcsistemas.syspdv.raiol.step;

/**
 * RAIOL SISTEMAS ({@code PRODUTO.CEST}) &rarr; {@code lc_sistemas.cest}.
 *
 * <p>O CEST está no próprio produto, não é deduzido do NCM. Na base de referência 206 dos
 * 1.442 produtos têm CEST de 7 dígitos, em <b>45 códigos distintos</b> — são os itens de
 * substituição tributária da fruteira (bebida, higiene).
 */
public class RsCestStep extends RsCadastroStep {

    /** CESTs que o LC já traz na instalação. */
    private static final int CEST_FIXOS = 1;

    @Override public String getNome() { return "CestStep"; }

    @Override String tabelaDestino() { return "cest"; }
    @Override int registrosFixos()   { return CEST_FIXOS; }
    @Override String chaveMapa()     { return RsUtil.MAPA_CEST; }
    @Override String colunas()       { return "cest, ncm, descricao"; }
    @Override String valores()       { return "?, '00000000', ''"; }

    @Override
    String consultaOrigem() {
        return "SELECT CEST, CEST FROM PRODUTO WHERE CEST IS NOT NULL";
    }

    @Override Object[] valoresDe(String valor) { return new Object[]{ valor }; }

    @Override String normalizar(String bruto) { return RsUtil.normCest(bruto); }
}

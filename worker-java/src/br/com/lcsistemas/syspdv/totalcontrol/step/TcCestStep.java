package br.com.lcsistemas.syspdv.totalcontrol.step;

/**
 * TOTAL CONTROL ({@code PRODUTOS.CEST}) &rarr; {@code lc_sistemas.cest}.
 *
 * <p>O sistema preenche {@code 0000000} quando o produto não tem CEST — isso não é um CEST e
 * não pode virar cadastro. Na base de referência 157 produtos têm CEST de verdade.
 */
public class TcCestStep extends TcCadastroStep {

    /** CESTs que o LC já traz na instalação. */
    private static final int CEST_FIXOS = 1;

    @Override public String getNome() { return "CestStep"; }

    @Override String tabelaDestino() { return "cest"; }
    @Override int registrosFixos()   { return CEST_FIXOS; }
    @Override String chaveMapa()     { return TcUtil.MAPA_CEST; }
    @Override String colunas()       { return "cest, ncm, descricao"; }
    @Override String valores()       { return "?, '00000000', ''"; }
    @Override String colunaOrigem()  { return "CEST"; }

    @Override Object[] valoresDe(String valor) { return new Object[]{ valor }; }

    @Override
    String normalizar(String bruto) { return TcUtil.normCest(bruto); }
}

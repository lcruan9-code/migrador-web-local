package br.com.lcsistemas.syspdv.exata.step;

/**
 * EXATA ({@code PRODUTO.CEST}) &rarr; {@code lc_sistemas.cest}.
 *
 * <p>O CEST está no próprio produto, não é deduzido do NCM. <b>Na base de referência nenhum
 * produto tem CEST</b> de 7 dígitos — o step existe porque a coluna existe e outra loja pode
 * ter preenchido.
 */
public class ExCestStep extends ExCadastroStep {

    /** CESTs que o LC já traz na instalação. */
    private static final int CEST_FIXOS = 1;

    @Override public String getNome() { return "CestStep"; }

    @Override String tabelaDestino() { return "cest"; }
    @Override int registrosFixos()   { return CEST_FIXOS; }
    @Override String chaveMapa()     { return ExUtil.MAPA_CEST; }
    @Override String colunas()       { return "cest, ncm, descricao"; }
    @Override String valores()       { return "?, '00000000', ''"; }

    @Override
    String consultaOrigem() {
        return "SELECT CEST, CEST FROM PRODUTO WHERE CEST IS NOT NULL";
    }

    @Override Object[] valoresDe(String valor) { return new Object[]{ valor }; }

    @Override String normalizar(String bruto) { return ExUtil.normCest(bruto); }
}

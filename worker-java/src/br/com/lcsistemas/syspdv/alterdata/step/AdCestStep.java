package br.com.lcsistemas.syspdv.alterdata.step;

/**
 * ALTERDATA SHOP ({@code produto.cest}) &rarr; {@code lc_sistemas.cest}.
 *
 * <p>Também mora dentro do produto. Na base de referência 830 dos 933 produtos têm CEST de
 * verdade — 97 códigos distintos —, e nenhum vem zerado.
 */
public class AdCestStep extends AdCadastroStep {

    /** CESTs que o LC já traz na instalação. */
    private static final int CEST_FIXOS = 1;

    @Override public String getNome() { return "CestStep"; }

    @Override String tabelaDestino() { return "cest"; }
    @Override int registrosFixos()   { return CEST_FIXOS; }
    @Override String chaveMapa()     { return AdUtil.MAPA_CEST; }
    @Override String colunas()       { return "cest, ncm, descricao"; }
    @Override String valores()       { return "?, '00000000', ''"; }

    @Override
    String consultaOrigem() {
        return "SELECT cest, cest FROM " + AdUtil.SCHEMA + ".produto WHERE cest IS NOT NULL";
    }

    @Override Object[] valoresDe(String valor) { return new Object[]{ valor }; }

    @Override String normalizar(String bruto) { return AdUtil.normCest(bruto); }
}

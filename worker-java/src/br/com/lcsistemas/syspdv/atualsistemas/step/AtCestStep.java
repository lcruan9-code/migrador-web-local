package br.com.lcsistemas.syspdv.atualsistemas.step;

/**
 * ATUAL SISTEMAS ({@code cadpro.codigo_cest}) &rarr; {@code lc_sistemas.cest}.
 *
 * <p>Diferente da maioria dos sistemas, aqui o CEST está <b>no próprio produto</b> — não é
 * deduzido do NCM. Na base de referência 348 dos 825 produtos têm CEST de 7 dígitos.
 */
public class AtCestStep extends AtCadastroStep {

    /** CESTs que o LC já traz na instalação. */
    private static final int CEST_FIXOS = 1;

    @Override public String getNome() { return "CestStep"; }

    @Override String tabelaDestino() { return "cest"; }
    @Override int registrosFixos()   { return CEST_FIXOS; }
    @Override String chaveMapa()     { return AtUtil.MAPA_CEST; }
    @Override String colunas()       { return "cest, ncm, descricao"; }
    @Override String valores()       { return "?, '00000000', ''"; }

    @Override
    String consultaOrigem() {
        return "SELECT codigo_cest, codigo_cest FROM " + AtUtil.SCHEMA
             + ".cadpro WHERE codigo_cest IS NOT NULL";
    }

    @Override Object[] valoresDe(String valor) { return new Object[]{ valor }; }

    @Override String normalizar(String bruto) { return AtUtil.normCest(bruto); }
}

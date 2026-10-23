package br.com.lcsistemas.syspdv.raiol.step;

/**
 * RAIOL SISTEMAS ({@code PRODUTO.NCM}) &rarr; {@code lc_sistemas.ncm}.
 *
 * <p>Entram os NCMs que os produtos usam, não a tabela oficial inteira. Na base de
 * referência 1.438 dos 1.442 produtos têm NCM de 8 dígitos, em <b>245 códigos distintos</b>.
 */
public class RsNcmStep extends RsCadastroStep {

    /** NCMs que o LC já traz na instalação. */
    private static final int NCM_FIXOS = 1;

    @Override public String getNome() { return "NcmStep"; }

    @Override String tabelaDestino() { return "ncm"; }
    @Override int registrosFixos()   { return NCM_FIXOS; }
    @Override String chaveMapa()     { return RsUtil.MAPA_NCM; }
    @Override String colunas() {
        return "codigo, ex, descricao, aliquota_nacional, aliquota_internacional, "
             + "aliquota_municipal, aliquota_estadual, vigenciainicio, vigenciafim, "
             + "chave, versao, ativo";
    }
    @Override String valores() {
        return "?, '', '', 0.000, 0.000, 0.000, 0.000, NULL, NULL, '', '', 1";
    }

    @Override
    String consultaOrigem() {
        return "SELECT NCM, NCM FROM PRODUTO WHERE NCM IS NOT NULL";
    }

    @Override Object[] valoresDe(String valor) { return new Object[]{ valor }; }

    @Override String normalizar(String bruto) { return RsUtil.normNcm(bruto); }
}

package br.com.lcsistemas.syspdv.atualsistemas.step;

/**
 * ATUAL SISTEMAS ({@code cadpro.codigo_fiscal}) &rarr; {@code lc_sistemas.ncm}.
 *
 * <p>O NCM mora dentro do produto, na coluna {@code codigo_fiscal}. Na base de referência 773
 * dos 825 produtos têm NCM de 8 dígitos.
 */
public class AtNcmStep extends AtCadastroStep {

    /** NCMs que o LC já traz na instalação. */
    private static final int NCM_FIXOS = 1;

    @Override public String getNome() { return "NcmStep"; }

    @Override String tabelaDestino() { return "ncm"; }
    @Override int registrosFixos()   { return NCM_FIXOS; }
    @Override String chaveMapa()     { return AtUtil.MAPA_NCM; }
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
        return "SELECT codigo_fiscal, codigo_fiscal FROM " + AtUtil.SCHEMA
             + ".cadpro WHERE codigo_fiscal IS NOT NULL";
    }

    @Override Object[] valoresDe(String valor) { return new Object[]{ valor }; }

    @Override String normalizar(String bruto) { return AtUtil.normNcm(bruto); }
}

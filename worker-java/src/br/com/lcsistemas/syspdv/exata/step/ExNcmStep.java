package br.com.lcsistemas.syspdv.exata.step;

/**
 * EXATA ({@code PRODUTO.NCM}) &rarr; {@code lc_sistemas.ncm}.
 *
 * <p>Entram os NCMs que os produtos usam. A origem grava com ponto e o script faz
 * {@code replace(ncm, '.', '')} antes de medir — é o que o {@link ExUtil#normNcm} faz.
 * Na base de referência os 34 produtos têm NCM, em 3 códigos distintos.
 */
public class ExNcmStep extends ExCadastroStep {

    /** NCMs que o LC já traz na instalação. */
    private static final int NCM_FIXOS = 1;

    @Override public String getNome() { return "NcmStep"; }

    @Override String tabelaDestino() { return "ncm"; }
    @Override int registrosFixos()   { return NCM_FIXOS; }
    @Override String chaveMapa()     { return ExUtil.MAPA_NCM; }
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

    @Override String normalizar(String bruto) { return ExUtil.normNcm(bruto); }
}

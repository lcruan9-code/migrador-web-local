package br.com.lcsistemas.syspdv.teksistemas.step;

/**
 * TEK Sistemas ({@code PRODUTO.FRK_NCM}) &rarr; {@code lc_sistemas.ncm}.
 *
 * <p>Entram os NCMs <b>que os produtos usam</b>, não a tabela {@code NCM} inteira (8.958
 * linhas da tabela oficial, que o LC já traz).
 *
 * <p><b>O cadastro fiscal desta farmácia é vazio:</b> na base de referência só 109 dos 13.872
 * produtos têm NCM de verdade — 6.468 gravam {@code '00000000'}, que o
 * {@link TekUtil#normNcm} descarta. Dos 70 códigos distintos, 58 nem existem na tabela
 * {@code NCM} do próprio sistema. O produto sem NCM nasce sem NCM; é o que a origem tem.
 */
public class TekNcmStep extends TekCadastroStep {

    /** NCMs que o LC já traz na instalação. */
    private static final int NCM_FIXOS = 1;

    @Override public String getNome() { return "NcmStep"; }

    @Override String tabelaDestino() { return "ncm"; }
    @Override int registrosFixos()   { return NCM_FIXOS; }
    @Override String chaveMapa()     { return TekUtil.MAPA_NCM; }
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
        return "SELECT FRK_NCM, FRK_NCM FROM PRODUTO WHERE FRK_NCM IS NOT NULL";
    }

    @Override Object[] valoresDe(String valor) { return new Object[]{ valor }; }

    @Override String normalizar(String bruto) { return TekUtil.normNcm(bruto); }
}

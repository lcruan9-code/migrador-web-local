package br.com.lcsistemas.syspdv.totalcontrol.step;

/**
 * TOTAL CONTROL ({@code PRODUTOS.NCM}) &rarr; {@code lc_sistemas.ncm}.
 *
 * <p>Na base de referência só 4 dos 5.258 produtos estão sem NCM — é o cadastro mais bem
 * preenchido deste sistema.
 */
public class TcNcmStep extends TcCadastroStep {

    /** NCMs que o LC já traz na instalação. */
    private static final int NCM_FIXOS = 1;

    @Override public String getNome() { return "NcmStep"; }

    @Override String tabelaDestino() { return "ncm"; }
    @Override int registrosFixos()   { return NCM_FIXOS; }
    @Override String chaveMapa()     { return TcUtil.MAPA_NCM; }
    @Override String colunas() {
        return "codigo, ex, descricao, aliquota_nacional, aliquota_internacional, "
             + "aliquota_municipal, aliquota_estadual, vigenciainicio, vigenciafim, "
             + "chave, versao, ativo";
    }
    @Override String valores() {
        return "?, '', '', 0.000, 0.000, 0.000, 0.000, NULL, NULL, '', '', 1";
    }
    @Override String colunaOrigem()  { return "NCM"; }

    @Override Object[] valoresDe(String valor) { return new Object[]{ valor }; }

    @Override
    String normalizar(String bruto) { return TcUtil.normNcm(bruto); }
}

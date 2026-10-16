package br.com.lcsistemas.syspdv.alterdata.step;

/**
 * ALTERDATA SHOP ({@code produto.cdipi}) &rarr; {@code lc_sistemas.ncm}.
 *
 * <p>O NCM não tem tabela: mora dentro do produto, na coluna {@code cdipi}. Na base de
 * referência os 933 produtos têm NCM de 8 dígitos e nenhum está zerado — são 130 NCMs
 * distintos.
 *
 * <p>A chave do mapa é o <b>próprio NCM</b>, porque é assim que o produto o guarda.
 */
public class AdNcmStep extends AdCadastroStep {

    /** NCMs que o LC já traz na instalação. */
    private static final int NCM_FIXOS = 1;

    @Override public String getNome() { return "NcmStep"; }

    @Override String tabelaDestino() { return "ncm"; }
    @Override int registrosFixos()   { return NCM_FIXOS; }
    @Override String chaveMapa()     { return AdUtil.MAPA_NCM; }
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
        return "SELECT cdipi, cdipi FROM " + AdUtil.SCHEMA + ".produto WHERE cdipi IS NOT NULL";
    }

    @Override Object[] valoresDe(String valor) { return new Object[]{ valor }; }

    @Override String normalizar(String bruto) { return AdUtil.normNcm(bruto); }
}

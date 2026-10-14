package br.com.lcsistemas.syspdv.torge.step;

/**
 * TORGE ({@code PRODUTO.NCM}) &rarr; {@code lc_sistemas.ncm}.
 *
 * <p>O NCM está no próprio produto e vem preenchido nos 7.604 do banco de referência — não há
 * tabela oficial na origem, então a descrição fica vazia.
 */
public class TorgeNcmStep extends TorgeLookupStep {

    /** NCM que o LC já traz na instalação. */
    private static final int NCM_FIXOS = 1;

    @Override public String getNome() { return "NcmStep"; }

    @Override String tabelaDestino() { return "ncm"; }
    @Override int registrosFixos()   { return NCM_FIXOS; }
    @Override String chaveMapa()     { return TorgeUtil.MAPA_NCM; }
    @Override String colunaOrigem()  { return "NCM"; }
    @Override String colunas() {
        return "codigo, ex, descricao, aliquota_nacional, aliquota_internacional, "
             + "aliquota_estadual, aliquota_municipal, vigenciainicio, vigenciafim, "
             + "chave, versao, ativo";
    }
    @Override String valores() {
        return "?, '', '', 0.000, 0.000, 0.000, 0.000, NULL, NULL, '', '', 1";
    }

    @Override
    String normalizar(String bruto) {
        String s = (bruto == null ? "" : bruto).replaceAll("[^0-9]", "");
        if (s.length() != 8 || "00000000".equals(s)) return "";
        return s;
    }

    @Override
    Object[] parametros(String valor) {
        return new Object[]{ fit(valor, 10) };
    }
}

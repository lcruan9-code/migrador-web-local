package br.com.lcsistemas.syspdv.torge.step;

/**
 * TORGE ({@code PRODUTO.CEST}) &rarr; {@code lc_sistemas.cest}.
 *
 * <p>Preenchido em 3.949 dos 7.604 produtos do banco de referência. Como o NCM, não há tabela
 * oficial na origem, então a descrição fica vazia; o {@code ncm} da linha fica em branco
 * porque aqui o CEST é distinto do produto, não do par CEST+NCM.
 */
public class TorgeCestStep extends TorgeLookupStep {

    /** CEST que o LC já traz na instalação. */
    private static final int CEST_FIXOS = 1;

    @Override public String getNome() { return "CestStep"; }

    @Override String tabelaDestino() { return "cest"; }
    @Override int registrosFixos()   { return CEST_FIXOS; }
    @Override String chaveMapa()     { return TorgeUtil.MAPA_CEST; }
    @Override String colunaOrigem()  { return "CEST"; }
    @Override String colunas()       { return "cest, ncm, descricao"; }
    @Override String valores()       { return "?, '', ''"; }

    @Override
    String normalizar(String bruto) {
        String s = (bruto == null ? "" : bruto).replaceAll("[^0-9]", "");
        if (s.length() != 7 || "0000000".equals(s)) return "";
        return s;
    }

    @Override
    Object[] parametros(String valor) {
        return new Object[]{ fit(valor, 9) };
    }
}

package br.com.lcsistemas.syspdv.raiol.step;

/**
 * RAIOL SISTEMAS ({@code PRODUTO.UNIDADE}) &rarr; {@code lc_sistemas.unidade}.
 *
 * <p>Não há tabela de unidade: ela é texto dentro do produto. Na base de referência são oito
 * — UN (1.090), KG (270), SAQ (55), PC (19), CX (4), DZ (2), MT (1) e POT (1). O step
 * reaproveita as que o LC já traz de fábrica em vez de duplicar, igual ao
 * {@code where unidade not in (select descricao ...)} do script.
 */
public class RsUnidadeStep extends RsCadastroStep {

    /** Unidades que o LC já traz na instalação. */
    private static final int UNIDADE_FIXAS = 36;
    private static final int DESCRICAO_MAX = 6;

    @Override public String getNome() { return "UnidadeStep"; }

    @Override String tabelaDestino() { return "unidade"; }
    @Override int registrosFixos()   { return UNIDADE_FIXAS; }
    @Override String chaveMapa()     { return RsUtil.MAPA_UNIDADE; }
    @Override String colunas()       { return "descricao, nome, fator_conversao, datahora_alteracao, ativo"; }
    @Override String valores()       { return "?, '', 1, NOW(), 1"; }
    @Override boolean reaproveitaExistentes() { return true; }
    @Override String colunaNome()    { return "descricao"; }

    @Override
    String consultaOrigem() {
        return "SELECT UNIDADE, UNIDADE FROM PRODUTO WHERE UNIDADE IS NOT NULL";
    }

    @Override Object[] valoresDe(String valor) { return new Object[]{ valor }; }

    /** Só vale o que é palavra curta: unidade de medida, não texto solto. */
    @Override
    String normalizar(String bruto) {
        String s = (bruto == null ? "" : bruto).trim().toUpperCase().replace(".", "");
        if (s.isEmpty() || s.length() > DESCRICAO_MAX) return "";
        return s.matches("[A-Z]+") ? s : "";
    }
}

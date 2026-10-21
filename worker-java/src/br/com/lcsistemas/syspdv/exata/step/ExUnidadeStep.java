package br.com.lcsistemas.syspdv.exata.step;

/**
 * EXATA ({@code PRODUTO.UNIDADE}) &rarr; {@code lc_sistemas.unidade}.
 *
 * <p>Não há tabela de unidade: ela é texto dentro do produto. Na base de referência são UN (33
 * produtos) e LT (1) — as duas o LC já traz de fábrica, então o step reaproveita em vez de
 * duplicar, igual ao {@code where unidade not in (select descricao ...)} do script.
 */
public class ExUnidadeStep extends ExCadastroStep {

    /** Unidades que o LC já traz na instalação. */
    private static final int UNIDADE_FIXAS = 36;
    private static final int DESCRICAO_MAX = 6;

    @Override public String getNome() { return "UnidadeStep"; }

    @Override String tabelaDestino() { return "unidade"; }
    @Override int registrosFixos()   { return UNIDADE_FIXAS; }
    @Override String chaveMapa()     { return ExUtil.MAPA_UNIDADE; }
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

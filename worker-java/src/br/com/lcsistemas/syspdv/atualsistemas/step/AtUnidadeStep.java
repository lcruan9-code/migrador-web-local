package br.com.lcsistemas.syspdv.atualsistemas.step;

/**
 * ATUAL SISTEMAS ({@code cadpro.unidade}) &rarr; {@code lc_sistemas.unidade}.
 *
 * <p>Não há tabela de unidade: ela é texto dentro do produto. A chave do mapa é o próprio
 * texto em maiúscula, que é como o produto a guarda.
 */
public class AtUnidadeStep extends AtCadastroStep {

    /** Unidades que o LC já traz na instalação. */
    private static final int UNIDADE_FIXAS = 36;
    private static final int DESCRICAO_MAX = 6;

    @Override public String getNome() { return "UnidadeStep"; }

    @Override String tabelaDestino() { return "unidade"; }
    @Override int registrosFixos()   { return UNIDADE_FIXAS; }
    @Override String chaveMapa()     { return AtUtil.MAPA_UNIDADE; }
    @Override String colunas()       { return "descricao, nome, fator_conversao, datahora_alteracao, ativo"; }
    @Override String valores()       { return "?, '', 1, NOW(), 1"; }
    @Override boolean reaproveitaExistentes() { return true; }
    @Override String colunaNome()    { return "descricao"; }

    @Override
    String consultaOrigem() {
        return "SELECT unidade, unidade FROM " + AtUtil.SCHEMA + ".cadpro WHERE unidade IS NOT NULL";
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

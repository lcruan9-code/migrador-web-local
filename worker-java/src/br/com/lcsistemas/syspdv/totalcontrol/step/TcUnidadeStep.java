package br.com.lcsistemas.syspdv.totalcontrol.step;

/**
 * TOTAL CONTROL ({@code PRODUTOS.UNIDADE}) &rarr; {@code lc_sistemas.unidade}.
 *
 * <p>Na base de referência só há duas: {@code UN} (5.050 produtos) e {@code KG} (208) — e as
 * duas já existem no LC de fábrica, então este step costuma inserir zero e apenas
 * <b>reaproveitar</b> os ids. Criar "UN" de novo deixaria o cliente com duas unidades iguais.
 */
public class TcUnidadeStep extends TcCadastroStep {

    /** Unidades que o LC já traz na instalação. */
    private static final int UNIDADE_FIXAS = 36;
    private static final int DESCRICAO_MAX = 6;

    @Override public String getNome() { return "UnidadeStep"; }

    @Override String tabelaDestino() { return "unidade"; }
    @Override int registrosFixos()   { return UNIDADE_FIXAS; }
    @Override String chaveMapa()     { return TcUtil.MAPA_UNIDADE; }
    @Override String colunas()       { return "descricao, nome, fator_conversao, datahora_alteracao, ativo"; }
    @Override String valores()       { return "?, '', 1, NOW(), 1"; }
    @Override String colunaOrigem()  { return "UNIDADE"; }
    @Override boolean reaproveitaExistentes() { return true; }
    @Override String colunaNome()    { return "descricao"; }

    @Override Object[] valoresDe(String valor) { return new Object[]{ valor }; }

    /** Só vale o que é palavra curta: unidade de medida, não texto solto. */
    @Override
    String normalizar(String bruto) {
        String s = (bruto == null ? "" : bruto).trim().toUpperCase().replace(".", "");
        if (s.isEmpty() || s.length() > DESCRICAO_MAX) return "";
        return s.matches("[A-Z]+") ? s : "";
    }
}

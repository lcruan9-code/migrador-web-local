package br.com.lcsistemas.syspdv.alterdata.step;

/**
 * ALTERDATA SHOP ({@code wshop.unidade}) &rarr; {@code lc_sistemas.unidade}.
 *
 * <p>Vale a sigla ({@code dssigla}), não a descrição: na base de referência são
 * {@code UN}/Unidade, {@code KG}/KG. e {@code G}/G. — a descrição vem com ponto no fim e viraria
 * uma unidade "KG." diferente da "KG" que o LC já tem.
 *
 * <p>As três já existem no LC de fábrica, então este step costuma inserir zero e apenas
 * <b>reaproveitar</b> os ids.
 */
public class AdUnidadeStep extends AdCadastroStep {

    /** Unidades que o LC já traz na instalação. */
    private static final int UNIDADE_FIXAS = 36;
    private static final int DESCRICAO_MAX = 6;

    @Override public String getNome() { return "UnidadeStep"; }

    @Override String tabelaDestino() { return "unidade"; }
    @Override int registrosFixos()   { return UNIDADE_FIXAS; }
    @Override String chaveMapa()     { return AdUtil.MAPA_UNIDADE; }
    @Override String colunas()       { return "descricao, nome, fator_conversao, datahora_alteracao, ativo"; }
    @Override String valores()       { return "?, '', 1, NOW(), 1"; }
    @Override boolean reaproveitaExistentes() { return true; }
    @Override String colunaNome()    { return "descricao"; }

    @Override
    String consultaOrigem() {
        return "SELECT idunidade, dssigla FROM " + AdUtil.SCHEMA + ".unidade";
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

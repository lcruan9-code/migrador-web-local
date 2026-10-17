package br.com.lcsistemas.syspdv.solucaomendes.step;

/**
 * SOLUÇÃO MENDES ({@code UNIDADE}) &rarr; {@code lc_sistemas.unidade}.
 *
 * <p>A chave é o {@code UNI_CODIGO} ("UN", "CX"), que é o que o produto guarda. Na base de
 * referência há 13 cadastradas e só 5 em uso: UN (2.651 produtos), CX (1.764), PCT (3), KG (1)
 * e PC (1) — todas já existem no LC de fábrica, então este step costuma inserir zero e apenas
 * <b>reaproveitar</b> os ids.
 */
public class SmUnidadeStep extends SmCadastroStep {

    /** Unidades que o LC já traz na instalação. */
    private static final int UNIDADE_FIXAS = 36;
    private static final int DESCRICAO_MAX = 6;

    @Override public String getNome() { return "UnidadeStep"; }

    @Override String tabelaDestino() { return "unidade"; }
    @Override int registrosFixos()   { return UNIDADE_FIXAS; }
    @Override String chaveMapa()     { return SmUtil.MAPA_UNIDADE; }
    @Override String colunas()       { return "descricao, nome, fator_conversao, datahora_alteracao, ativo"; }
    @Override String valores()       { return "?, '', 1, NOW(), 1"; }
    @Override boolean reaproveitaExistentes() { return true; }
    @Override String colunaNome()    { return "descricao"; }

    @Override
    String consultaOrigem() { return "SELECT UNI_CODIGO, UNI_CODIGO FROM UNIDADE"; }

    @Override Object[] valoresDe(String valor) { return new Object[]{ valor }; }

    /** Só vale o que é palavra curta: unidade de medida, não texto solto. */
    @Override
    String normalizar(String bruto) {
        String s = (bruto == null ? "" : bruto).trim().toUpperCase().replace(".", "");
        if (s.isEmpty() || s.length() > DESCRICAO_MAX) return "";
        return s.matches("[A-Z]+") ? s : "";
    }
}

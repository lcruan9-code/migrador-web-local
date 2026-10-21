package br.com.lcsistemas.syspdv.teksistemas.step;

/**
 * TEK Sistemas ({@code PRODUTO.APRESENTACAO}) &rarr; {@code lc_sistemas.unidade}.
 *
 * <p><b>A tabela {@code UNIDADEMEDIDA} existe e não serve.</b> Ela tem três linhas (Outros,
 * Caixas, Frascos), mas o {@code PRODUTO.FRK_UNIDADEMEDIDA} é <b>0 nos 13.872 produtos</b> da
 * base de referência — ninguém nunca usou. A unidade de verdade é a {@code APRESENTACAO}, um
 * varchar(3) que vale {@code UN} em 13.870 produtos e {@code UND} em 2.
 *
 * <p>A chave do mapa é o próprio texto em maiúscula, que é como o produto o guarda.
 */
public class TekUnidadeStep extends TekCadastroStep {

    /** Unidades que o LC já traz na instalação. */
    private static final int UNIDADE_FIXAS = 36;
    private static final int DESCRICAO_MAX = 6;

    @Override public String getNome() { return "UnidadeStep"; }

    @Override String tabelaDestino() { return "unidade"; }
    @Override int registrosFixos()   { return UNIDADE_FIXAS; }
    @Override String chaveMapa()     { return TekUtil.MAPA_UNIDADE; }
    @Override String colunas()       { return "descricao, nome, fator_conversao, datahora_alteracao, ativo"; }
    @Override String valores()       { return "?, '', 1, NOW(), 1"; }
    @Override boolean reaproveitaExistentes() { return true; }
    @Override String colunaNome()    { return "descricao"; }

    @Override
    String consultaOrigem() {
        return "SELECT APRESENTACAO, APRESENTACAO FROM PRODUTO WHERE APRESENTACAO IS NOT NULL";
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

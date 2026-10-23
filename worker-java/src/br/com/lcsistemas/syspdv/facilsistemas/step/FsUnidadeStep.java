package br.com.lcsistemas.syspdv.facilsistemas.step;

/**
 * FACIL SISTEMAS ({@code UNIDADES}) &rarr; {@code lc_sistemas.unidade}.
 *
 * <p>A unidade tem tabela própria: 32 linhas na base de referência, todas com
 * {@code UNIDADE_MULTIPLICADOR = 1} e nome de até dois caracteres (UN, KG, MT, LT, CX, FD...).
 *
 * <p><b>Só entra a unidade que algum produto usa</b> — é o
 * {@code inner join produtos p on p.unidades_id = u.unidades_id} do script. E o step
 * reaproveita as 36 que o LC já traz de fábrica em vez de duplicar, como o
 * {@code where unidade_nome not in (select descricao from unidade)} do script.
 */
public class FsUnidadeStep extends FsCadastroStep {

    /** Unidades que o LC já traz na instalação. */
    private static final int UNIDADE_FIXAS = 36;
    /** {@code unidade.descricao} do LC é varchar(10). */
    private static final int DESCRICAO_MAX = 10;

    @Override public String getNome() { return "UnidadeStep"; }

    @Override String tabelaDestino() { return "unidade"; }
    @Override int registrosFixos()   { return UNIDADE_FIXAS; }
    @Override String chaveMapa()     { return FsUtil.MAPA_UNIDADE; }
    @Override String colunas()       { return "descricao, nome, fator_conversao, datahora_alteracao, ativo"; }
    @Override String valores()       { return "?, '', ?, NOW(), 1"; }
    @Override boolean reaproveitaExistentes() { return true; }
    @Override String colunaNome()    { return "descricao"; }
    @Override boolean temExtra()     { return true; }

    @Override
    String consultaOrigem() {
        return "SELECT DISTINCT u.UNIDADES_ID, u.UNIDADE_NOME, u.UNIDADE_MULTIPLICADOR "
             + "FROM UNIDADES u "
             + "INNER JOIN PRODUTOS p ON p.UNIDADES_ID = u.UNIDADES_ID "
             + "WHERE u.UNIDADE_NOME IS NOT NULL";
    }

    /**
     * O multiplicador da origem vira o fator de conversão. Nesta base é 1 em todas as 32
     * linhas, mas o script manda a coluna e não uma constante — noutra loja ela varia.
     */
    @Override
    Object[] valoresDe(String valor, String extra) {
        double fator;
        try {
            fator = extra == null || extra.isEmpty() ? 1.0 : Double.parseDouble(extra.replace(",", "."));
        } catch (NumberFormatException e) {
            fator = 1.0;
        }
        if (fator <= 0) fator = 1.0;
        return new Object[]{ valor, Double.valueOf(fator) };
    }

    @Override
    String normalizar(String bruto) {
        String s = (bruto == null ? "" : bruto).trim().toUpperCase();
        return s.isEmpty() ? "" : fit(s, DESCRICAO_MAX);
    }
}

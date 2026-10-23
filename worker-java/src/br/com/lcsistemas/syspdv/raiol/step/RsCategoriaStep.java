package br.com.lcsistemas.syspdv.raiol.step;

/**
 * RAIOL SISTEMAS ({@code GRUPO}) &rarr; {@code lc_sistemas.categoria}.
 *
 * <p>O produto aponta pelo {@code PRODUTO.GRUPO}, que casa com {@code GRUPO.CODIGO} — essa é a
 * chave do mapa. São 39 grupos na base de referência, 37 depois de juntar as descrições
 * repetidas.
 *
 * <p>Os nomes genéricos ficam de fora, regra literal do script:
 * {@code descricao not in('Geral','Diversos','padrao')}. O LC já traz a categoria 1 para eles.
 */
public class RsCategoriaStep extends RsCadastroStep {

    /** Categorias que o LC já traz na instalação. */
    private static final int CATEGORIA_FIXAS = 1;

    @Override public String getNome() { return "CategoriaStep"; }

    @Override String tabelaDestino() { return "categoria"; }
    @Override int registrosFixos()   { return CATEGORIA_FIXAS; }
    @Override String chaveMapa()     { return RsUtil.MAPA_CATEGORIA; }
    @Override String colunas() {
        return "nome, comissao, pode_gourmet, datahora_alteracao, ativo";
    }
    @Override String valores() { return "?, 0.000, 'SIM', NOW(), 1"; }

    @Override
    String consultaOrigem() {
        return "SELECT CODIGO, DESCRICAO FROM GRUPO ORDER BY DESCRICAO";
    }

    @Override
    String normalizar(String bruto) {
        String n = (bruto == null ? "" : bruto).trim().toUpperCase();
        if (n.isEmpty() || RsUtil.generico(n, GENERICOS)) return "";
        return fit(n, 45);
    }

    /** Os nomes que o script do setor exclui da categoria. */
    private static final String[] GENERICOS = { "GERAL", "DIVERSOS", "PADRAO" };
}

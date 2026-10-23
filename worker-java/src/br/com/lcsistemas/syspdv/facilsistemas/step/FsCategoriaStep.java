package br.com.lcsistemas.syspdv.facilsistemas.step;

/**
 * FACIL SISTEMAS ({@code DEPARTAMENTOS}) &rarr; {@code lc_sistemas.categoria}.
 *
 * <p>O produto aponta pelo {@code PRODUTOS.DEPARTAMENTOS_ID}, que é a chave do mapa. São três
 * departamentos na base de referência: GERAL, INTERMEDIARIO e SETOR.
 *
 * <p>Os nomes genéricos ficam de fora, regra literal do script:
 * {@code departamento_nome not in('Padrao','Diversos','Geral')}. O LC já traz a categoria 1
 * para eles — e é por isso que o gabarito da migração entregue tem <b>3</b> categorias:
 * a PADRAO de fábrica mais INTERMEDIARIO e SETOR.
 */
public class FsCategoriaStep extends FsCadastroStep {

    /** Categorias que o LC já traz na instalação. */
    private static final int CATEGORIA_FIXAS = 1;

    @Override public String getNome() { return "CategoriaStep"; }

    @Override String tabelaDestino() { return "categoria"; }
    @Override int registrosFixos()   { return CATEGORIA_FIXAS; }
    @Override String chaveMapa()     { return FsUtil.MAPA_CATEGORIA; }
    @Override String colunas() {
        return "nome, comissao, pode_gourmet, datahora_alteracao, ativo";
    }
    @Override String valores() { return "?, 0.000, 'SIM', NOW(), 1"; }

    @Override
    String consultaOrigem() {
        return "SELECT DEPARTAMENTOS_ID, DEPARTAMENTO_NOME FROM DEPARTAMENTOS "
             + "ORDER BY DEPARTAMENTO_NOME";
    }

    @Override
    String normalizar(String bruto) {
        String n = (bruto == null ? "" : bruto).trim().toUpperCase();
        if (n.isEmpty() || FsUtil.generico(n, GENERICOS)) return "";
        return fit(n, 45);
    }

    /** Os nomes que o script do setor exclui da categoria. */
    private static final String[] GENERICOS = { "PADRAO", "DIVERSOS", "GERAL" };
}

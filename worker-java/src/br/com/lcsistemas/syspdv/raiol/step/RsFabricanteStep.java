package br.com.lcsistemas.syspdv.raiol.step;

/**
 * RAIOL SISTEMAS ({@code MARCA}) &rarr; {@code lc_sistemas.fabricante}.
 *
 * <p>A marca tem tabela própria e o produto aponta pelo {@code PRODUTO.FK_MARCA}, que é a
 * chave do mapa. São 77 marcas na base de referência; 71 entram, as outras são nome genérico
 * ou descrição repetida.
 *
 * <p>Fora ficam {@code 'PADRAO'}, {@code 'NAO IDENTIFICADO'}, {@code 'GERAL'} e
 * {@code 'DIVERSOS'} — a lista do script, que é maior que a da categoria.
 */
public class RsFabricanteStep extends RsCadastroStep {

    /** Fabricantes que o LC já traz na instalação. */
    private static final int FABRICANTE_FIXOS = 1;

    @Override public String getNome() { return "FabricanteStep"; }

    @Override String tabelaDestino() { return "fabricante"; }
    @Override int registrosFixos()   { return FABRICANTE_FIXOS; }
    @Override String chaveMapa()     { return RsUtil.MAPA_FABRICANTE; }
    @Override String colunas()       { return "nome, datahora_alteracao, ativo"; }
    @Override String valores()       { return "?, NOW(), 1"; }

    @Override
    String consultaOrigem() {
        return "SELECT CODIGO, DESCRICAO FROM MARCA ORDER BY DESCRICAO";
    }

    /** {@code fabricante.nome} é varchar(150). */
    @Override
    String normalizar(String bruto) {
        String n = (bruto == null ? "" : bruto).trim().toUpperCase();
        if (n.isEmpty() || RsUtil.generico(n, GENERICOS)) return "";
        return fit(n, 150);
    }

    /** Os nomes que o script do setor exclui do fabricante. */
    private static final String[] GENERICOS =
        { "PADRAO", "NAO IDENTIFICADO", "GERAL", "DIVERSOS" };
}

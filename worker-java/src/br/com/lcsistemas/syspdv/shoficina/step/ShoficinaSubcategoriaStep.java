package br.com.lcsistemas.syspdv.shoficina.step;

/**
 * SHOFICINA ({@code ITENS.SUBGRUPO}) &rarr; {@code lc_sistemas.subcategoria}.
 *
 * <p>Toda subcategoria entra sob a <b>categoria 1</b>, como no script do setor. Não é
 * descuido: na origem {@code GRUPO} e {@code SUBGRUPO} são duas colunas de texto soltas no
 * item, sem nada que diga qual subgrupo pertence a qual grupo. Amarrar os dois exigiria
 * inventar a hierarquia.
 *
 * <p>Medido: <b>nulo nos 193 itens</b> da base de referência.
 */
public class ShoficinaSubcategoriaStep extends ShoficinaLookupStep {
    static final String CHAVE_MAPA = "mapaSubcategoriaShoficina";
    /** A categoria que o LC já traz — ver o javadoc da classe. */
    private static final int CATEGORIA_RAIZ = 1;
    @Override public String getNome()      { return "SubcategoriaStep"; }
    @Override protected String tabela()    { return "subcategoria"; }
    @Override protected int    fixos()     { return 1; }
    @Override protected String coluna()    { return "subgrupo"; }
    @Override protected String chaveMapa() { return CHAVE_MAPA; }
    @Override protected int    tamanhoNome() { return 45; }
    @Override protected String insert() {
        return "INSERT INTO lc_sistemas.subcategoria(id_categoria, nome, "
             + "datahora_alteracao, ativo) VALUES (" + CATEGORIA_RAIZ + ", ?, NOW(), 1)";
    }
}

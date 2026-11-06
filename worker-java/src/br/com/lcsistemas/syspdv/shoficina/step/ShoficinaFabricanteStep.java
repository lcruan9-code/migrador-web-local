package br.com.lcsistemas.syspdv.shoficina.step;

/**
 * SHOFICINA ({@code ITENS.FABRICANTE}) &rarr; {@code lc_sistemas.fabricante}.
 *
 * <p>Medido: <b>nulo nos 193 itens</b> da base de referência.
 */
public class ShoficinaFabricanteStep extends ShoficinaLookupStep {
    static final String CHAVE_MAPA = "mapaFabricanteShoficina";
    @Override public String getNome()      { return "FabricanteStep"; }
    @Override protected String tabela()    { return "fabricante"; }
    @Override protected int    fixos()     { return 1; }
    @Override protected String coluna()    { return "fabricante"; }
    @Override protected String chaveMapa() { return CHAVE_MAPA; }
    @Override protected int    tamanhoNome() { return 150; }
    @Override protected String insert() {
        return "INSERT INTO lc_sistemas.fabricante(nome, datahora_alteracao, ativo) "
             + "VALUES (?, NOW(), 1)";
    }
}

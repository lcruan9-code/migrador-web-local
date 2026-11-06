package br.com.lcsistemas.syspdv.shoficina.step;

/**
 * SHOFICINA ({@code ITENS.GRUPO}) &rarr; {@code lc_sistemas.categoria}.
 *
 * <p>Medido: <b>nulo nos 193 itens</b> da base de referência — este step insere zero linhas
 * aqui, e isso é o certo. A coluna existe e um próximo cliente do SHOFICINA pode usá-la.
 */
public class ShoficinaCategoriaStep extends ShoficinaLookupStep {
    static final String CHAVE_MAPA = "mapaCategoriaShoficina";
    @Override public String getNome()      { return "CategoriaStep"; }
    @Override protected String tabela()    { return "categoria"; }
    @Override protected int    fixos()     { return 1; }
    @Override protected String coluna()    { return "grupo"; }
    @Override protected String chaveMapa() { return CHAVE_MAPA; }
    @Override protected int    tamanhoNome() { return 45; }
    @Override protected String insert() {
        return "INSERT INTO lc_sistemas.categoria(nome, comissao, pode_gourmet, "
             + "datahora_alteracao, ativo) VALUES (?, 0.000, 'SIM', NOW(), 1)";
    }
}

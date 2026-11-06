package br.com.lcsistemas.syspdv.shoficina.step;

/**
 * SHOFICINA ({@code ITENS.CEST}) &rarr; {@code lc_sistemas.cest}.
 *
 * <p>Medido: <b>vazio nos 193 itens</b> da base de referência — zero linhas inseridas, e é o
 * certo. Vale notar que 49 itens estão em CST 60 (ICMS retido por substituição) e seriam
 * justamente os que teriam CEST; a origem simplesmente não preencheu.
 *
 * <p>A coluna de destino é {@code cest} (não {@code cod_cest}, que não existe e já derrubou
 * a migração do PRODO), e o {@code ncm} do registro vai com o {@code '00000000'} do script.
 */
public class ShoficinaCestStep extends ShoficinaLookupStep {
    static final String CHAVE_MAPA = "mapaCestShoficina";
    @Override public String getNome()        { return "CestStep"; }
    @Override protected String tabela()      { return "cest"; }
    @Override protected int    fixos()       { return 1; }
    @Override protected String coluna()      { return "cest"; }
    @Override protected String chaveMapa()   { return CHAVE_MAPA; }
    @Override protected int    tamanhoNome() { return 9; }
    @Override protected String insert() {
        return "INSERT INTO lc_sistemas.cest(cest, ncm, descricao) VALUES (?, '00000000', '')";
    }
}

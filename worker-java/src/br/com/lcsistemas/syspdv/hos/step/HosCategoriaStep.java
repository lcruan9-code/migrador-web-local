package br.com.lcsistemas.syspdv.hos.step;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * HOS ({@code PRODUTOS.GRUPO}) &rarr; {@code lc_sistemas.categoria}.
 *
 * <p>A origem tem uma tabela {@code GRUPO} com 21 linhas, mas o produto guarda o <b>nome</b>
 * do grupo, não o id — então quem manda é o texto, como no script do setor.
 *
 * <p>Fora ficam os três marcadores de "sem grupo" da origem: {@code Geral}, {@code Diversos}
 * e {@code padrao}. O produto que cair neles aponta para a categoria 1, que o LC já traz.
 */
public class HosCategoriaStep extends HosLookupStep {

    static final String CHAVE_MAPA = "mapaCategoriaHos";

    @Override public String getNome()        { return "CategoriaStep"; }
    @Override protected String tabela()      { return "categoria"; }
    @Override protected int    fixos()       { return 1; }
    @Override protected String coluna()      { return "GRUPO"; }
    @Override protected String chaveMapa()   { return CHAVE_MAPA; }
    @Override protected int    tamanhoNome() { return 45; }

    @Override
    protected Set<String> excluidos() {
        return new HashSet<String>(Arrays.asList("GERAL", "DIVERSOS", "PADRAO"));
    }

    @Override
    protected String insert() {
        return "INSERT INTO lc_sistemas.categoria(nome, comissao, pode_gourmet, "
             + "datahora_alteracao, ativo) VALUES (?, 0.000, 'SIM', NOW(), 1)";
    }
}

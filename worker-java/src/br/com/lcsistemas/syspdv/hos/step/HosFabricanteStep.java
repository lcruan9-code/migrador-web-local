package br.com.lcsistemas.syspdv.hos.step;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * HOS ({@code PRODUTOS.FABRICANTE}) &rarr; {@code lc_sistemas.fabricante}.
 *
 * <p>A origem tem uma tabela {@code FABRICANTE} com 1.230 linhas, mas o produto guarda o
 * nome em texto. Quem manda é o texto do produto — só entra fabricante que algum produto
 * realmente usa, em vez dos 1.230 do cadastro cheio de inativo.
 *
 * <p>Fora ficam os quatro marcadores de "sem fabricante" da origem: {@code PADRAO},
 * {@code NAO IDENTIFICADO}, {@code GERAL} e {@code DIVERSOS}.
 */
public class HosFabricanteStep extends HosLookupStep {

    static final String CHAVE_MAPA = "mapaFabricanteHos";

    @Override public String getNome()        { return "FabricanteStep"; }
    @Override protected String tabela()      { return "fabricante"; }
    @Override protected int    fixos()       { return 1; }
    @Override protected String coluna()      { return "FABRICANTE"; }
    @Override protected String chaveMapa()   { return CHAVE_MAPA; }
    @Override protected int    tamanhoNome() { return 150; }

    @Override
    protected Set<String> excluidos() {
        return new HashSet<String>(Arrays.asList(
            "PADRAO", "NAO IDENTIFICADO", "GERAL", "DIVERSOS"));
    }

    @Override
    protected String insert() {
        return "INSERT INTO lc_sistemas.fabricante(nome, datahora_alteracao, ativo) "
             + "VALUES (?, NOW(), '1')";
    }
}

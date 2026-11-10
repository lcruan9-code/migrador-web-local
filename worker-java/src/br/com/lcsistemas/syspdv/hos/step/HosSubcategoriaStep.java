package br.com.lcsistemas.syspdv.hos.step;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * HOS ({@code PRODUTOS.CLASSIFICACAO}) &rarr; {@code lc_sistemas.subcategoria}.
 *
 * <p><b>Cuidado com o nome da coluna.</b> {@code CLASSIFICACAO} aqui é a classificação
 * comercial do produto — BOMBONIERE, ÁGUA E BEBIDAS, OFICINAIS. Não confundir com
 * {@code CLASSIFICACAO_NBM.CLASSIFICACAO}, que é o NCM de 8 dígitos. Casar as duas por texto
 * devolve <b>zero</b> produtos (medido em 10/11/2026); quem faz a ponte com o NCM é
 * {@code PRODUTOS.COD_NBM}, em {@link HosNcmStep}.
 *
 * <p>Fora ficam os marcadores {@code 1}, {@code 9999} e {@code 0}, que a origem usa como
 * "sem classificação".
 *
 * <p>Toda subcategoria entra sob a categoria 1 (a que o LC já traz), igual ao script do
 * setor: a origem não liga classificação a grupo.
 */
public class HosSubcategoriaStep extends HosLookupStep {

    static final String CHAVE_MAPA = "mapaSubcategoriaHos";

    @Override public String getNome()        { return "SubcategoriaStep"; }
    @Override protected String tabela()      { return "subcategoria"; }
    @Override protected int    fixos()       { return 1; }
    @Override protected String coluna()      { return "CLASSIFICACAO"; }
    @Override protected String chaveMapa()   { return CHAVE_MAPA; }
    @Override protected int    tamanhoNome() { return 45; }

    @Override
    protected Set<String> excluidos() {
        return new HashSet<String>(Arrays.asList("1", "9999", "0"));
    }

    @Override
    protected String insert() {
        return "INSERT INTO lc_sistemas.subcategoria(id_categoria, nome, "
             + "datahora_alteracao, ativo) VALUES (1, ?, NOW(), 1)";
    }
}

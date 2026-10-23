package br.com.lcsistemas.syspdv.facilsistemas.step;

/**
 * FACIL SISTEMAS ({@code SUBGRUPOS}) &rarr; {@code lc_sistemas.subcategoria}.
 *
 * <p>O produto aponta pelo {@code PRODUTOS.SUBGRUPOS_ID}, que é a chave do mapa. São seis
 * subgrupos na base de referência: SUBSTITUICAO, TRIBUTADO, REFRIGERANTES, AGUA MINERAL,
 * CERVEJA e ISOTONICOS.
 *
 * <p><b>Todas as subcategorias nascem sob a categoria 1.</b> É o {@code select 1, subgrupo_nome}
 * do script, não uma escolha deste step: a {@code SUBGRUPOS} da origem tem um grupo próprio
 * que não corresponde ao departamento do produto, e o script não o usa.
 *
 * <p>O gabarito da migração entregue não lista subcategoria porque naquela base os produtos
 * todos ficaram na subcategoria 1 de fábrica. Aqui há seis nomes de verdade, e eles entram.
 */
public class FsSubcategoriaStep extends FsCadastroStep {

    /** Subcategorias que o LC já traz na instalação. */
    private static final int SUBCATEGORIA_FIXAS = 1;
    /** A categoria sob a qual o script pendura toda subcategoria migrada. */
    private static final int ID_CATEGORIA_PADRAO = 1;

    @Override public String getNome() { return "SubcategoriaStep"; }

    @Override String tabelaDestino() { return "subcategoria"; }
    @Override int registrosFixos()   { return SUBCATEGORIA_FIXAS; }
    @Override String chaveMapa()     { return FsUtil.MAPA_SUBCATEGORIA; }
    @Override String colunas()       { return "id_categoria, nome, datahora_alteracao, ativo"; }
    @Override String valores()       { return ID_CATEGORIA_PADRAO + ", ?, NOW(), 1"; }

    @Override
    String consultaOrigem() {
        return "SELECT SUBGRUPOS_ID, SUBGRUPO_NOME FROM SUBGRUPOS "
             + "WHERE SUBGRUPO_NOME IS NOT NULL ORDER BY SUBGRUPO_NOME";
    }

    @Override
    String normalizar(String bruto) {
        String n = (bruto == null ? "" : bruto).trim().toUpperCase();
        return n.isEmpty() ? "" : fit(n, 45);
    }
}

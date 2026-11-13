package br.com.lcsistemas.syspdv.lcdashboard.step;

/**
 * LC DASHBOARD {@code subcategoria} → {@code lc_sistemas.subcategoria}.
 *
 * <p><b>A subcategoria nasce pendurada na categoria 1.</b> É o que o script do setor faz
 * ({@code select 1, nome from lc_dashboard.subcategoria}), e não é descuido: a origem tem
 * {@code subcategoria.id_categoria}, mas esse id é da categoria DA ORIGEM, e o de-para só
 * existe para as categorias que migraram. Apontar o id cru produziria FK para uma categoria
 * que não existe no LC. A categoria de verdade do produto chega pelo {@code produto}.
 *
 * <p>Na base de referência {@code db_23012} esta tabela tem uma linha, a 'PADRAO', que não
 * migra — ver {@link LdCadastroStep}.
 */
public class LdSubcategoriaStep extends LdCadastroStep {

    public static final String CHAVE_MAPA = "mapaSubcategoriaLcDash";

    @Override public String getNome()  { return "SubcategoriaStep"; }
    @Override String tabelaOrigem()    { return "subcategoria"; }
    @Override String tabelaDestino()   { return "subcategoria"; }
    @Override int    linhasDeFabrica() { return 1; }   // contrato, seção 2
    @Override String chaveMapa()       { return CHAVE_MAPA; }
    @Override int    tamanhoNome()     { return 45; }  // varchar(45) no banco_novo.sql

    @Override
    String sqlInsert() {
        return "INSERT INTO lc_sistemas.subcategoria(id_categoria, nome, "
             + "datahora_alteracao, ativo) VALUES (1, ?, CURRENT_TIMESTAMP, 1)";
    }
}

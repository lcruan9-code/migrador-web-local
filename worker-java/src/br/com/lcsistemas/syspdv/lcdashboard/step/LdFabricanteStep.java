package br.com.lcsistemas.syspdv.lcdashboard.step;

/**
 * LC DASHBOARD {@code fabricante} → {@code lc_sistemas.fabricante}.
 *
 * <p>Na base de referência {@code db_23012} esta tabela tem uma linha, a 'PADRAO', que não
 * migra — ver {@link LdCadastroStep}.
 */
public class LdFabricanteStep extends LdCadastroStep {

    public static final String CHAVE_MAPA = "mapaFabricanteLcDash";

    @Override public String getNome()  { return "FabricanteStep"; }
    @Override String tabelaOrigem()    { return "fabricante"; }
    @Override String tabelaDestino()   { return "fabricante"; }
    @Override int    linhasDeFabrica() { return 1; }    // contrato, seção 2
    @Override String chaveMapa()       { return CHAVE_MAPA; }
    @Override int    tamanhoNome()     { return 150; }  // varchar(150) no banco_novo.sql

    @Override
    String sqlInsert() {
        return "INSERT INTO lc_sistemas.fabricante(nome, datahora_alteracao, ativo) "
             + "VALUES (?, CURRENT_TIMESTAMP, '1')";
    }
}

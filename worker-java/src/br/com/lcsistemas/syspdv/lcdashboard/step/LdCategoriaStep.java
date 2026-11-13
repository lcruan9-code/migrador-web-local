package br.com.lcsistemas.syspdv.lcdashboard.step;

/**
 * LC DASHBOARD {@code categoria} → {@code lc_sistemas.categoria}.
 *
 * <p>Na base de referência {@code db_23012} esta tabela tem <b>uma linha, a 'PADRAO'</b>, que
 * não migra — ver {@link LdCadastroStep}. Step com 0 inserido aqui é o resultado certo.
 */
public class LdCategoriaStep extends LdCadastroStep {

    /** Chave do mapa id-origem → id-LC no contexto; o prefixo evita colisão entre sistemas. */
    public static final String CHAVE_MAPA = "mapaCategoriaLcDash";

    @Override public String getNome()      { return "CategoriaStep"; }
    @Override String tabelaOrigem()        { return "categoria"; }
    @Override String tabelaDestino()       { return "categoria"; }
    @Override int    linhasDeFabrica()     { return 1; }   // contrato, seção 2
    @Override String chaveMapa()           { return CHAVE_MAPA; }
    @Override int    tamanhoNome()         { return 45; }  // varchar(45) no banco_novo.sql

    @Override
    String sqlInsert() {
        return "INSERT INTO lc_sistemas.categoria(nome, comissao, pode_gourmet, "
             + "datahora_alteracao, ativo) VALUES (?, 0, 'SIM', CURRENT_TIMESTAMP, 1)";
    }
}

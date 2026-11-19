package br.com.lcsistemas.syspdv.siscomsql.step;

import br.com.lcsistemas.syspdv.siscomsql.SiscomSqlUtil;

/**
 * SISCOM SQL Server ({@code ESTO01.UNIDADE}) &rarr; {@code lc_sistemas.unidade}.
 *
 * <p>Oito unidades na base medida em 19/11/2026: UN (6.030), KIT (710), PR (578), CJ (527),
 * JG (274), CX (56), PC (17) e LT (5). As que o LC já tem de fábrica são reaproveitadas.
 */
public class SiscomSqlUnidadeStep extends SiscomSqlLookupStep {

    @Override public String getNome() { return "UnidadeStep"; }

    @Override String coluna()        { return "UNIDADE"; }
    @Override String tabelaDestino() { return "unidade"; }
    @Override int    idsFixos()      { return 36; }
    @Override String colunaChave()   { return "descricao"; }
    @Override int    largura()       { return 10; }
    @Override String chaveMapa()     { return SiscomSqlUtil.MAPA_UNIDADE; }
    @Override String sqlInsert()     { return "INSERT INTO lc_sistemas.unidade(descricao, nome, fator_conversao, "
            + "datahora_alteracao, ativo) VALUES (?,'',1.000,CURRENT_TIMESTAMP,'1')"; }
}

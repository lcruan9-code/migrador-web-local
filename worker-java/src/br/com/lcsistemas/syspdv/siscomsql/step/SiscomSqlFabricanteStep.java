package br.com.lcsistemas.syspdv.siscomsql.step;

import br.com.lcsistemas.syspdv.siscomsql.SiscomSqlUtil;

/**
 * SISCOM SQL Server ({@code ESTO01.MARCA}) &rarr; {@code lc_sistemas.fabricante}.
 *
 * <p>A MARCA está preenchida nos <b>8.211</b> produtos. O cliente pediu que ela fosse para dois
 * lugares — {@code fabricante} e {@code produto.referencia} — porque no sistema dele marca e
 * fabricante são a mesma coisa. Aqui nasce o fabricante; a referência sai no
 * {@link SiscomSqlProdutoStep}.
 */
public class SiscomSqlFabricanteStep extends SiscomSqlLookupStep {

    @Override public String getNome() { return "FabricanteStep"; }

    @Override String coluna()        { return "MARCA"; }
    @Override String tabelaDestino() { return "fabricante"; }
    @Override int    idsFixos()      { return 1; }
    @Override String colunaChave()   { return "nome"; }
    @Override int    largura()       { return 150; }
    @Override String chaveMapa()     { return SiscomSqlUtil.MAPA_FABRICANTE; }
    @Override String sqlInsert()     { return "INSERT INTO lc_sistemas.fabricante(nome, datahora_alteracao, ativo) "
            + "VALUES (?,CURRENT_TIMESTAMP,'1')"; }
}

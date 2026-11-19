package br.com.lcsistemas.syspdv.siscomsql.step;

import br.com.lcsistemas.syspdv.siscomsql.SiscomSqlUtil;

/**
 * SISCOM SQL Server ({@code ESTO01.CEST}) &rarr; {@code lc_sistemas.cest}.
 *
 * <p>O CEST vem como número na origem, então perde o zero à esquerda. Só entra o que fica com
 * 7 dígitos depois de recompor.
 */
public class SiscomSqlCestStep extends SiscomSqlLookupStep {

    @Override public String getNome() { return "CestStep"; }

    @Override String coluna()        { return "CEST"; }
    @Override String tabelaDestino() { return "cest"; }
    @Override int    idsFixos()      { return 1; }
    @Override String colunaChave()   { return "cest"; }
    @Override int    largura()       { return 9; }
    @Override String chaveMapa()     { return SiscomSqlUtil.MAPA_CEST; }
    @Override String sqlInsert()     { return "INSERT INTO lc_sistemas.cest(cest, ncm, descricao) VALUES (?,'00000000','')"; }

    /** Toda a regra (e as duas armadilhas) está em {@link SiscomSqlUtil#cestNormalizado}. */
    @Override
    String normalizar(String bruto) {
        return SiscomSqlUtil.cestNormalizado(bruto);
    }
}

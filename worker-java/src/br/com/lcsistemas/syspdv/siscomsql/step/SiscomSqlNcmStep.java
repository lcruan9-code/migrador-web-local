package br.com.lcsistemas.syspdv.siscomsql.step;

import br.com.lcsistemas.syspdv.siscomsql.SiscomSqlUtil;

/**
 * SISCOM SQL Server ({@code ESTO01.NCM}) &rarr; {@code lc_sistemas.ncm}.
 *
 * <p>Os 8.211 produtos têm NCM. Só entra o que tem 8 dígitos — NCM torto no LC quebra a
 * NFC-e no balcão, não aqui.
 */
public class SiscomSqlNcmStep extends SiscomSqlLookupStep {

    @Override public String getNome() { return "NcmStep"; }

    @Override String coluna()        { return "NCM"; }
    @Override String tabelaDestino() { return "ncm"; }
    @Override int    idsFixos()      { return 1; }
    @Override String colunaChave()   { return "codigo"; }
    @Override int    largura()       { return 10; }
    @Override String chaveMapa()     { return SiscomSqlUtil.MAPA_NCM; }
    @Override String sqlInsert()     { return "INSERT INTO lc_sistemas.ncm(codigo, ex, descricao, aliquota_nacional, "
            + "aliquota_internacional, aliquota_estadual, aliquota_municipal, vigenciainicio, "
            + "vigenciafim, chave, versao, ativo) VALUES (?,'','',0,0,0,0,NULL,NULL,'','','1')"; }

    /** NCM é de 8 dígitos; o resto é digitação errada e não vira cadastro. */
    @Override
    String normalizar(String bruto) {
        String v = SiscomSqlUtil.digitos(bruto);
        return v.length() == 8 ? v : "";
    }
}

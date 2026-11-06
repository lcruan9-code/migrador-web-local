package br.com.lcsistemas.syspdv.shoficina.step;

/**
 * SHOFICINA ({@code ITENS.NC_MERCOSUL}) &rarr; {@code lc_sistemas.ncm}.
 *
 * <p>A origem não tem tabela de NCM: o código mora no próprio item. Medido:
 * <b>193 de 193 itens com exatamente 8 caracteres</b> e <b>103 códigos distintos</b> — é a
 * única coluna fiscal que esta base tem bem preenchida.
 *
 * <p>As colunas são as do {@code .txt} do setor, conferidas no {@code banco_novo.sql}: a
 * {@code ncm} <b>não tem</b> {@code datahora_alteracao} (foi essa coluna, copiada de outro
 * sistema, que derrubou a migração do PRODO).
 */
public class ShoficinaNcmStep extends ShoficinaLookupStep {
    static final String CHAVE_MAPA = "mapaNcmShoficina";
    @Override public String getNome()        { return "NcmStep"; }
    @Override protected String tabela()      { return "ncm"; }
    @Override protected int    fixos()       { return 1; }
    @Override protected String coluna()      { return "nc_mercosul"; }
    @Override protected String chaveMapa()   { return CHAVE_MAPA; }
    @Override protected int    tamanhoNome() { return 10; }
    @Override protected String insert() {
        return "INSERT INTO lc_sistemas.ncm(codigo, ex, descricao, aliquota_nacional, "
             + "aliquota_internacional, aliquota_estadual, aliquota_municipal, "
             + "vigenciainicio, vigenciafim, chave, versao, ativo) "
             + "VALUES (?, '', '', 0, 0, 0, 0, NULL, NULL, '', '', 1)";
    }
}

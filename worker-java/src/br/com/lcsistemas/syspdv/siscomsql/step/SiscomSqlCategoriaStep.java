package br.com.lcsistemas.syspdv.siscomsql.step;

import br.com.lcsistemas.syspdv.siscomsql.SiscomSqlUtil;

/**
 * SISCOM SQL Server ({@code ESTO01.GRUPO}) &rarr; {@code lc_sistemas.categoria}.
 *
 * <p><b>A categoria não tem nome na origem.</b> Todo produto aponta um {@code GRUPO} numérico,
 * mas a tabela {@code GRUPO} do banco veio <b>vazia</b> (0 linhas, medido em 19/11/2026) — o
 * nome que o lojista via está perdido. Em vez de jogar os 8.211 produtos numa categoria só,
 * cada código vira "GRUPO &lt;n&gt;": a separação que a loja usava se mantém, e fica claro para
 * quem abrir o LC que o nome veio faltando da origem, não da migração.
 */
public class SiscomSqlCategoriaStep extends SiscomSqlLookupStep {

    @Override public String getNome() { return "CategoriaStep"; }

    @Override String coluna()        { return "GRUPO"; }
    @Override String tabelaDestino() { return "categoria"; }
    @Override int    idsFixos()      { return 1; }
    @Override String colunaChave()   { return "nome"; }
    @Override int    largura()       { return 45; }
    @Override String chaveMapa()     { return SiscomSqlUtil.MAPA_CATEGORIA; }
    @Override String sqlInsert()     { return "INSERT INTO lc_sistemas.categoria(nome, comissao, pode_gourmet, "
            + "datahora_alteracao, ativo) VALUES (?,0.000,'SIM',CURRENT_TIMESTAMP,1)"; }

    /** O código numérico vira "GRUPO 22". Ver o javadoc da classe. */
    @Override
    String normalizar(String bruto) {
        String v = bruto == null ? "" : bruto.trim();
        if (v.endsWith(".0")) v = v.substring(0, v.length() - 2);
        if (v.isEmpty() || "0".equals(v)) return "";
        return "GRUPO " + v;
    }
}

package br.com.lcsistemas.syspdv.unificador.step;

import java.sql.SQLException;
import java.sql.Statement;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Step 4 — categoria, subcategoria, fabricante, unidade, ncm e cest.
 *
 * <b>Só acrescenta.</b> Nada que já existe na matriz é alterado: o que casa pela
 * chave natural é reaproveitado, o que não casa é criado, e o de-para resultante
 * é o que o {@code ProdutoStep} usa para reapontar as FKs do produto.
 *
 * A chave é a natural de cada cadastro, não o id: os ids de {@code categoria} e
 * {@code fabricante} são sequenciais por banco e coincidem por acaso entre matriz
 * e filial — casar por id trocaria "BEBIDAS" por "LIMPEZA" em silêncio.
 */
public class CadastroAuxiliarStep extends StepUnificacaoBase {

    /** De-para dos cadastros auxiliares, uma tabela para todos eles. */
    public static final String MAP_AUX = "mig_map_aux";

    @Override public String nome() { return "CadastroAuxiliar"; }

    @Override
    public void executar(UnificadorContexto ctx) throws Exception {
        criarMapa(ctx);

        long total = 0;
        total += auxiliar(ctx, "categoria",  "UPPER(TRIM(%s.nome))",  "UPPER(TRIM(%s.nome))", null);
        total += auxiliar(ctx, "fabricante", "UPPER(TRIM(%s.nome))",  "UPPER(TRIM(%s.nome))", null);
        total += auxiliar(ctx, "unidade",    "UPPER(TRIM(%s.descricao))",
                                             "UPPER(TRIM(%s.descricao))", null);
        total += auxiliar(ctx, "ncm",  "CONCAT(UPPER(TRIM(%1$s.codigo)),'|',IFNULL(%1$s.ex,''))",
                                       "CONCAT(UPPER(TRIM(%1$s.codigo)),'|',IFNULL(%1$s.ex,''))", null);
        total += auxiliar(ctx, "cest", "UPPER(TRIM(%s.cest))", "UPPER(TRIM(%s.cest))", null);

        // Subcategoria pertence a uma categoria: a chave tem que incluir a categoria
        // JÁ traduzida, senão duas "OUTROS" de categorias diferentes viram uma só.
        Map<String, String> ovSub = new LinkedHashMap<String, String>();
        ovSub.put("id_categoria", deParaAux(ctx, "categoria", "e.id_categoria", "1"));
        total += auxiliar(ctx, "subcategoria",
                "CONCAT(" + deParaAux(ctx, "categoria", "%s.id_categoria", "1")
                          + ",'|',UPPER(TRIM(%s.nome)))",
                "CONCAT(%1$s.id_categoria,'|',UPPER(TRIM(%1$s.nome)))",
                ovSub);

        ContagemStep c = ctx.contagem(nome());
        c.inseridos(total);
        c.detalhe(total + " cadastro(s) auxiliar(es) acrescentado(s) a matriz");
        ctx.log("[CadastroAuxiliar] " + total + " registro(s) novo(s) em categoria, "
                + "subcategoria, fabricante, unidade, ncm e cest.");
    }

    // ── Motor ───────────────────────────────────────────────────────────────

    /**
     * Reaproveita o que casa, cria o que falta, e grava o de-para.
     *
     * @param chaveFilial template da chave no lado da filial ({@code %s} = apelido)
     * @param chaveMatriz template da chave no lado da matriz
     * @param overrides   expressões por coluna na cópia (ex.: FK já traduzida)
     * @return quantos registros foram criados
     */
    private long auxiliar(UnificadorContexto ctx, String tab,
                          String chaveFilial, String chaveMatriz,
                          Map<String, String> overrides) throws Exception {
        if (!temTabela(ctx, ctx.getSchemaFilial(), tab)
         || !temTabela(ctx, ctx.getSchemaMatriz(), tab)) {
            ctx.log("[CadastroAuxiliar] " + tab + " ausente em um dos dumps — pulado.");
            return 0;
        }

        String kE  = String.format(chaveFilial, "e", "e");
        String kE2 = String.format(chaveFilial, "e2", "e2");
        String kM  = String.format(chaveMatriz, "m", "m");

        Map<String, String> ov = (overrides == null)
                ? new LinkedHashMap<String, String>() : overrides;

        String naoExisteNaMatriz =
                "NOT EXISTS (SELECT 1 FROM " + tabela(ctx.getSchemaMatriz(), tab) + " m WHERE "
                + kM + " = " + kE + ")";

        // Só o menor id de cada chave repetida DENTRO da filial é criado: sem isso
        // duas linhas iguais da filial virariam dois cadastros novos na matriz.
        String primeiroDaChave =
                "e.id = (SELECT MIN(e2.id) FROM " + tabela(ctx.getSchemaFilial(), tab) + " e2 "
                + "WHERE " + kE2 + " = " + kE + ")";

        String sqlInsert = montarCopia(ctx, tab, ov, "e",
                naoExisteNaMatriz + " AND " + primeiroDaChave);
        long criados = executar(ctx, sqlInsert);

        // De-para: toda linha da filial aponta para a linha da matriz de mesma chave.
        // MIN(m.id) é o desempate quando a matriz já tinha duplicata anterior.
        String sqlMapa =
                "INSERT INTO " + tabela(ctx.getSchemaMatriz(), MAP_AUX)
              + " (schema_origem, tabela, id_origem, id_destino) "
              + "SELECT '" + ctx.getSchemaFilial() + "', '" + tab + "', e.id, "
              + "  (SELECT MIN(m.id) FROM " + tabela(ctx.getSchemaMatriz(), tab) + " m "
              + "   WHERE " + kM + " = " + kE + ") "
              + "FROM " + tabela(ctx.getSchemaFilial(), tab) + " e";
        executar(ctx, sqlMapa);

        long semDestino = umNumero(ctx,
                "SELECT COUNT(*) FROM " + tabela(ctx.getSchemaMatriz(), MAP_AUX)
              + " WHERE schema_origem = '" + ctx.getSchemaFilial() + "' AND tabela = '" + tab + "'"
              + " AND id_destino IS NULL");
        exigirIgual(0, semDestino, "de-para de " + tab + " com registro sem destino");

        return criados;
    }

    /**
     * Expressão SQL que traduz um id auxiliar da filial para o da matriz.
     * Sem tradução (id que não existe no de-para) cai no padrão — mesma regra do
     * {@code UPDATE ... SET id_x = 1 WHERE id_x IS NULL} dos scripts manuais.
     */
    static String deParaAux(UnificadorContexto ctx, String tab, String expr, String padrao) {
        return "IFNULL((SELECT a.id_destino FROM " + tabela(ctx.getSchemaMatriz(), MAP_AUX) + " a "
             + "WHERE a.schema_origem = '" + ctx.getSchemaFilial() + "' AND a.tabela = '" + tab + "' "
             + "AND a.id_origem = " + expr + "), " + padrao + ")";
    }

    /**
     * Limpa o de-para desta filial. A tabela é CRIADA em {@link Mapas#preparar},
     * fora da transação: no MySQL um {@code CREATE TABLE} faz commit implícito e
     * dentro do step arrebentaria o rollback que a conferência precisa.
     */
    static void criarMapa(UnificadorContexto ctx) throws SQLException {
        try (Statement st = ctx.getConn().createStatement()) {
            st.execute("DELETE FROM " + tabela(ctx.getSchemaMatriz(), MAP_AUX)
                    + " WHERE schema_origem = '" + ctx.getSchemaFilial() + "'");
        }
    }
}

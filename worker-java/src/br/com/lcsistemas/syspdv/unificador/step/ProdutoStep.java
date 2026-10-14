package br.com.lcsistemas.syspdv.unificador.step;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Step 6 — cria na matriz apenas os produtos líderes que não casaram com nada.
 *
 * Todas as FKs do produto são reapontadas para os ids da matriz (categoria,
 * subcategoria, fabricante, unidade, ncm, cest, fornecedor). Referência que não
 * existe na matriz cai no padrão em vez de derrubar a linha — é a mesma regra dos
 * scripts manuais ({@code UPDATE ... SET id_x = 1 WHERE id_x IS NULL}): registro
 * que não casa FK não pode sumir, senão a contagem final não bate.
 *
 * <b>{@code produto.estoque} do produto novo entra ZERADO.</b> Esse campo é a
 * visão de estoque da empresa 1 (a matriz); o saldo da filial vive em
 * {@code estoquesaldo}, na empresa e no local dela. Copiar o número da filial para
 * cá faria a matriz enxergar como seu um estoque que é de outra loja.
 *
 * <p>Zerado <b>também</b> quando as duas cargas são da mesma empresa: ali o campo precisa
 * somar, e quem soma é o {@code EstoqueStep}, de uma vez só, a partir do saldo já
 * agregado. Preencher aqui e somar lá contaria o produto novo duas vezes.
 */
public class ProdutoStep extends StepUnificacaoBase {

    @Override public String nome() { return "Produto"; }

    @Override
    public void executar(UnificadorContexto ctx) throws Exception {
        if (!ctx.quer("PRODUTO")) {
            ctx.contagem(nome()).detalhe("fora do escopo escolhido");
            return;
        }

        String mapaProduto = tabela(ctx.getSchemaMatriz(), Mapas.MAP_PRODUTO);

        String ehLider = "EXISTS (SELECT 1 FROM " + mapaProduto + " x "
                       + "WHERE x.schema_origem = '" + ctx.getSchemaFilial() + "' "
                       + "AND x.id_origem = e.id AND x.id_destino IS NULL "
                       + "AND x.id_lider = e.id)";

        Map<String, String> ov = new LinkedHashMap<String, String>();
        ov.put("id_empresa", String.valueOf(UnificadorContexto.ID_EMPRESA_MATRIZ));
        ov.put("estoque",    "0");

        ov.put("id_categoria",    CadastroAuxiliarStep.deParaAux(ctx, "categoria",    "e.id_categoria",    "1"));
        ov.put("id_subcategoria", CadastroAuxiliarStep.deParaAux(ctx, "subcategoria", "e.id_subcategoria", "1"));
        ov.put("id_fabricante",   CadastroAuxiliarStep.deParaAux(ctx, "fabricante",   "e.id_fabricante",   "1"));
        ov.put("id_ncm",          CadastroAuxiliarStep.deParaAux(ctx, "ncm",          "e.id_ncm",          "1"));
        ov.put("id_cest",         CadastroAuxiliarStep.deParaAux(ctx, "cest",         "e.id_cest",         "1"));
        for (String u : new String[]{ "id_unidade", "id_unidadeatacado2", "id_unidadeatacado3",
                                      "id_unidadeatacado4", "id_unidadeembalagem" }) {
            ov.put(u, CadastroAuxiliarStep.deParaAux(ctx, "unidade", "e." + u, "1"));
        }

        ov.put("id_fornecedor",
                "IFNULL((SELECT y.id_destino FROM " + tabela(ctx.getSchemaMatriz(), Mapas.MAP_FORNECEDOR) + " y "
              + "WHERE y.schema_origem = '" + ctx.getSchemaFilial() + "' AND y.id_origem = e.id_fornecedor), "
              + UnificadorContexto.ID_FORNECEDOR_PADRAO + ")");

        // Tabelas fora do escopo da unificação: se o id existir na matriz é mantido,
        // senão vai para o padrão. Nunca aponta para uma linha que não existe.
        // Grupo de tributação vai SEMPRE no padrão (1), como no script validado.
        // Aqui não vale o "preserva se existir": grupotributacao é numerado por
        // instalação, então o id 5 da filial existe na matriz e aponta para outro
        // grupo — o produto herdaria uma regra fiscal que não é a dele, em silêncio.
        ov.put("id_grupotributacao", "1");
        ov.put("id_cfop",            seExistir(ctx, "cfop",            "e.id_cfop",            "1"));
        ov.put("id_cst",             seExistir(ctx, "cst",             "e.id_cst",             "1"));
        ov.put("id_nutricional",     seExistir(ctx, "nutricional",     "e.id_nutricional",     "NULL"));

        ov.put(Mapas.COL_ID_ORIGEM,     "e.id");
        ov.put(Mapas.COL_SCHEMA_ORIGEM, "'" + ctx.getSchemaFilial() + "'");

        long inseridos = executar(ctx, montarCopia(ctx, "produto", ov, "e", ehLider));

        // 1) Líderes recebem o id recém-gerado.
        executar(ctx,
                "UPDATE " + mapaProduto + " x "
              + "JOIN " + tabela(ctx.getSchemaMatriz(), "produto") + " p "
              + "  ON p." + ident(Mapas.COL_SCHEMA_ORIGEM) + " = x.schema_origem "
              + " AND p." + ident(Mapas.COL_ID_ORIGEM)     + " = x.id_origem "
              + "SET x.id_destino = p.id "
              + "WHERE x.schema_origem = '" + ctx.getSchemaFilial() + "' AND x.id_destino IS NULL");

        // 2) Seguidores herdam o destino do seu líder — é o que impede o mesmo item
        //    de virar dois cadastros dentro de uma filial só.
        long seguidores = executar(ctx,
                "UPDATE " + mapaProduto + " x "
              + "JOIN " + mapaProduto + " l "
              + "  ON l.schema_origem = x.schema_origem AND l.id_origem = x.id_lider "
              + "SET x.id_destino = l.id_destino "
              + "WHERE x.schema_origem = '" + ctx.getSchemaFilial() + "' "
              + "  AND x.id_destino IS NULL AND l.id_destino IS NOT NULL");

        long semDestino = umNumero(ctx,
                "SELECT COUNT(*) FROM " + mapaProduto + " WHERE schema_origem = '"
              + ctx.getSchemaFilial() + "' AND id_destino IS NULL");

        ContagemStep c = ctx.contagem(nome());
        c.inseridos(inseridos);
        c.detalhe(inseridos + " produto(s) novo(s), " + seguidores
                + " agrupado(s) no produto de um irmao da propria filial");
        ctx.log("[Produto] " + inseridos + " produto(s) criado(s) na matriz; "
                + seguidores + " agrupado(s) sem cadastro novo.");

        exigirIgual(0, semDestino, "produto da filial sem destino apos a insercao");
    }

    /**
     * Mantém o id quando ele existe na matriz; senão devolve o padrão.
     *
     * <p>Quando a matriz é a SAÍDA de uma migração, a tabela de referência pode nem existir:
     * {@code cfop} e {@code nutricional} não vão no arquivo de entrega (elas nascem com o LC).
     * Nesse caso não há contra o que conferir, e o valor da filial passa direto — ele veio da
     * própria migração, que usa os ids fixos do LC. Consultar uma tabela ausente derrubaria o
     * step inteiro com "Table 'matriz.cfop' doesn't exist".
     */
    private static String seExistir(UnificadorContexto ctx, String tab, String expr, String padrao) {
        if (!ctx.temTabelaNaMatriz(tab)) return expr;
        return "IFNULL((SELECT r.id FROM " + tabela(ctx.getSchemaMatriz(), tab) + " r "
             + "WHERE r.id = " + expr + "), " + padrao + ")";
    }

}

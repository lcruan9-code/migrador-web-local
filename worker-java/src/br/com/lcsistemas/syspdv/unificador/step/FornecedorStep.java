package br.com.lcsistemas.syspdv.unificador.step;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Step 5 — cria na matriz apenas os fornecedores que o de-para marcou como novos.
 *
 * O cadastro é unificado: o fornecedor novo entra na empresa da matriz, não na
 * empresa de destino da filial. É o estoque e o financeiro que ficam separados
 * por empresa, não o cadastro.
 */
public class FornecedorStep extends StepUnificacaoBase {

    @Override public String nome() { return "Fornecedor"; }

    @Override
    public void executar(UnificadorContexto ctx) throws Exception {
        if (!ctx.quer("FORNECEDOR")) {
            ctx.contagem(nome()).detalhe("fora do escopo escolhido");
            return;
        }

        String mapa = tabela(ctx.getSchemaMatriz(), Mapas.MAP_FORNECEDOR);
        String novos = "EXISTS (SELECT 1 FROM " + mapa + " x WHERE x.schema_origem = '"
                     + ctx.getSchemaFilial() + "' AND x.id_origem = e.id AND x.id_destino IS NULL)";

        Map<String, String> ov = new LinkedHashMap<String, String>();
        ov.put("id_empresa",     String.valueOf(UnificadorContexto.ID_EMPRESA_MATRIZ));
        // id_planocontas aponta para uma tabela da filial que não é migrada.
        ov.put("id_planocontas", "0");
        ov.put(Mapas.COL_ID_ORIGEM,     "e.id");
        ov.put(Mapas.COL_SCHEMA_ORIGEM, "'" + ctx.getSchemaFilial() + "'");

        long inseridos = executar(ctx, montarCopia(ctx, "fornecedor", ov, "e", novos));

        // Fecha o de-para com os ids recém-gerados. A dupla (schema, id de origem)
        // é o que amarra cada linha nova à sua origem — o id sozinho é ambíguo
        // quando a rodada tem mais de uma filial.
        executar(ctx,
                "UPDATE " + tabela(ctx.getSchemaMatriz(), Mapas.MAP_FORNECEDOR) + " x "
              + "JOIN " + tabela(ctx.getSchemaMatriz(), "fornecedor") + " f "
              + "  ON f." + ident(Mapas.COL_SCHEMA_ORIGEM) + " = x.schema_origem "
              + " AND f." + ident(Mapas.COL_ID_ORIGEM)     + " = x.id_origem "
              + "SET x.id_destino = f.id "
              + "WHERE x.schema_origem = '" + ctx.getSchemaFilial() + "' AND x.id_destino IS NULL");

        // Irmaos do mesmo documento herdam o destino do lider — e' o que impede o mesmo
        // CPF/CNPJ de virar dois cadastros dentro de uma loja so'.
        long seguidores = executar(ctx,
                "UPDATE " + mapa + " x "
              + "JOIN " + mapa + " l "
              + "  ON l.schema_origem = x.schema_origem AND l.id_origem = x.id_lider "
              + "SET x.id_destino = l.id_destino "
              + "WHERE x.schema_origem = '" + ctx.getSchemaFilial() + "' "
              + "  AND x.id_destino IS NULL AND l.id_destino IS NOT NULL");
        if (seguidores > 0) {
            ctx.log("[Fornecedor]  " + seguidores + " cadastro(s) agrupado(s) no irmao de mesmo documento.");
        }

        long semDestino = umNumero(ctx,
                "SELECT COUNT(*) FROM " + mapa + " WHERE schema_origem = '"
              + ctx.getSchemaFilial() + "' AND id_destino IS NULL");

        ContagemStep c = ctx.contagem(nome());
        c.inseridos(inseridos);
        c.detalhe(inseridos + " fornecedor(es) novo(s) na matriz");
        ctx.log("[Fornecedor] " + inseridos + " fornecedor(es) criado(s) na matriz.");

        exigirIgual(0, semDestino, "fornecedor da filial sem destino apos a insercao");
    }
}

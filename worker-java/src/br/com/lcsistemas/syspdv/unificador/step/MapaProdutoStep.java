package br.com.lcsistemas.syspdv.unificador.step;

import br.com.lcsistemas.syspdv.unificador.dedup.DedupProduto;
import br.com.lcsistemas.syspdv.unificador.dedup.DestinoProduto;
import br.com.lcsistemas.syspdv.unificador.dedup.LinhaProduto;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Step 3 — de-para de produto: código de barras → nome exato → líder interno.
 *
 * A matriz é lida AGORA, já com o que as filiais anteriores criaram: é isso que faz
 * um produto presente em três lojas, e sem barras em nenhuma, entrar uma vez só.
 */
public class MapaProdutoStep extends StepUnificacaoBase {

    @Override public String nome() { return "MapaProduto"; }

    @Override
    public void executar(UnificadorContexto ctx) throws Exception {
        List<LinhaProduto> filial = ler(ctx, ctx.getSchemaFilial());
        List<LinhaProduto> matriz = ler(ctx, ctx.getSchemaMatriz());

        List<DestinoProduto> destinos =
                DedupProduto.resolver(filial, matriz, ctx.isDedupProdutoPorNome());
        Mapas.gravarProduto(ctx.getConn(), ctx.getSchemaMatriz(), ctx.getSchemaFilial(), destinos);

        long barras = 0, porNome = 0, lideres = 0, seguidores = 0;
        for (DestinoProduto d : destinos) {
            if (DestinoProduto.POR_BARRAS.equals(d.getCriterio()))       barras++;
            else if (DestinoProduto.POR_NOME.equals(d.getCriterio()))    porNome++;
            else if (DestinoProduto.LIDER.equals(d.getCriterio()))       lideres++;
            else                                                         seguidores++;
        }

        ContagemStep c = ctx.contagem(nome());
        c.inseridos(destinos.size());
        c.detalhe(barras + " por codigo de barras, " + porNome + " pelo nome, "
                + lideres + " novos, " + seguidores + " agrupados dentro da filial");
        ctx.log("[MapaProduto] " + filial.size() + " produtos da filial: " + barras
                + " casaram por barras, " + porNome + " por nome"
                + (ctx.isDedupProdutoPorNome() ? "" : " (dedup por nome DESLIGADA)")
                + ", " + lideres + " serao criados, " + seguidores
                + " seguem outro produto da propria filial.");

        exigirIgual(filial.size(),
                umNumero(ctx, "SELECT COUNT(*) FROM " + tabela(ctx.getSchemaMatriz(), Mapas.MAP_PRODUTO)
                        + " WHERE schema_origem = '" + ctx.getSchemaFilial() + "'"),
                "de-para de produto incompleto");
    }

    static List<LinhaProduto> ler(UnificadorContexto ctx, String schema) throws SQLException {
        List<LinhaProduto> linhas = new ArrayList<LinhaProduto>();
        String sql = "SELECT id, codigo_barras, nome FROM " + tabela(schema, "produto") + " ORDER BY id";
        try (Statement st = ctx.getConn().createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                linhas.add(new LinhaProduto(rs.getInt(1), rs.getString(2), rs.getString(3)));
            }
        }
        return linhas;
    }
}

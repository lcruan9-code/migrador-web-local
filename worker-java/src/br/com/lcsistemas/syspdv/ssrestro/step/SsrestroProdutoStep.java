package br.com.lcsistemas.syspdv.ssrestro.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.Map;

/**
 * SS RESTRO ({@code dbo.Produtos} ⋈ saldo do último inventário) → {@code lc_sistemas.produto}.
 *
 * <p><b>Não há código de barras nesta origem.</b> Nenhuma coluna de barra existe na
 * {@code Produtos}; a {@code Produtos_Fornecedores.CódigoDeBarras} tem 2 linhas e as duas
 * vazias. É cardápio de restaurante, vendido por nome na comanda — o produto entra só com o
 * código interno, e um produto por código (sem grade, sem variação).
 *
 * <p><b>Não há classificação fiscal nenhuma.</b> Nem NCM, nem CEST, nem CST, nem CSOSN em
 * nenhuma das 109 tabelas; o {@code Pedidos_Produtos.ICMS} é NULL nas 123.815 linhas e
 * {@code Produtos.Tributação} é {@code 'I'} nos 276 produtos. Por isso não existe NcmStep nem
 * CestStep neste pacote, e o {@code id_ncm}/{@code id_cest} fica <b>NULL</b> — não apontando
 * para a linha 1 do LC, que é placeholder (lição do BST). O código tributário sai do REGIME
 * escolhido no portal, via {@link SsrestroUtil#codigoTributario(boolean)}.
 *
 * <p><b>Estoque: o saldo do último inventário de cada produto.</b> A origem não guarda saldo na
 * {@code Produtos} ({@code Produtos.Estoque} é NULL nos 276) — guarda contagens por período na
 * {@code Produtos_Inventários}, com o período no formato {@code AAAAMM00}. Um mesmo produto
 * tem mais de uma linha no mesmo período (uma por loja/setor), então o saldo é a <b>soma</b>
 * das linhas do <b>maior período</b> daquele produto.
 *
 * <p>Na base de referência o último período é <b>2024-06</b> — dois anos antes do backup — e
 * 150 dos 181 produtos inventariados estão negativos. Estoque negativo é zerado pelo
 * {@code AjusteGeralStep}, no fim, como manda o contrato: o resultado é quase tudo zero, e
 * isso é fiel à origem, não defeito da migração.
 *
 * <p><b>Serviço no cadastro de produtos.</b> ALUGUEL DO ESPAÇO, TAXA DE ALUGUEL, TAXA DE
 * ENTREGA e LUCRO FEIJOADA estão misturados com a comida. O {@code Tipo} não separa (é 'P' em
 * 275 e 'G' em 1), e o restaurante vende mesmo esses itens — entram todos como produto, e a
 * reclassificação é do cliente no LC.
 */
public class SsrestroProdutoStep extends StepBase {

    static final String TABELA = "Produtos";
    static final String TABELA_INVENTARIO = "Produtos_Inventários";

    /** CFOP de venda tributada normal (id na tabela do LC). */
    private static final int CFOP_PADRAO = 289;
    /** CFOP de venda com substituição tributária (id na tabela do LC). */
    private static final int CFOP_ST = 355;

    /** Preço acima disso é lixo da origem, não preço. */
    private static final double PRECO_ABSURDO = 1000000.0;

    /** Fabricante padrão do LC: esta origem não tem cadastro de marca. */
    private static final int FABRICANTE_PADRAO = 1;

    /**
     * O produto nasce declarado como mercadoria.
     *
     * <p>As tabelas de movimentação de estoque ({@code ajusteestoque}, {@code estoque},
     * {@code estoquesaldo}) só recebem o que tem {@code tipo_produto = 'PRODUTO'}.
     */
    private static final String TIPO_MERCADORIA = "PRODUTO";

    static final String MARCA = "MIGRADO DO SISTEMA SS RESTRO";

    @Override public String getNome() { return "ProdutoStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my     = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = 100000", "reset AI produto");

        Map<String, Integer> mapaUnidade      = mapa(ctx, "mapaUnidadeSsrestro");
        Map<String, Integer> mapaCategoria    = mapa(ctx, "mapaCategoriaSsrestro");
        Map<String, Integer> mapaSubcategoria = mapa(ctx, "mapaSubcategoriaSsrestro");

        boolean simples = ehSimples(ctx);
        String codigoTributario = SsrestroUtil.codigoTributario(simples);
        Integer idCst;
        try {
            idCst = SsrestroUtil.cstsDoRegime(my, simples).get(codigoTributario);
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo cst: " + e.getMessage(), e);
        }
        int idCfop = SsrestroUtil.ehSubstituicao(codigoTributario) ? CFOP_ST : CFOP_PADRAO;
        LOG.info("[" + getNome() + "] regime=" + (simples ? "SIMPLES" : "NORMAL")
               + " | codigo tributario=" + codigoTributario + " id_cst=" + idCst
               + " id_cfop=" + idCfop + " (a origem nao informa situacao tributaria)");

        boolean temInventario = SsrestroUtil.temTabela(origem, TABELA_INVENTARIO);
        if (!temInventario) {
            LOG.warning("[" + getNome() + "] " + TABELA_INVENTARIO
                      + " nao existe nesta base; todo produto entra com estoque zero.");
        }

        java.util.Set<String> cols = probeColumns(origem,
            SsrestroUtil.ORIGEM + "." + SsrestroUtil.id(TABELA));

        int ins = 0, ign = 0, err = 0, inativos = 0, comEstoque = 0, negativos = 0;
        PreparedStatement pst = null;
        Statement st = null; ResultSet rs = null;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.produto(tipo_produto, observacoes, codigo, codigo_barras, "
              + "nome, descricao, referencia, pode_balanca, pode_fracionado, datahora_cadastro, "
              + "datahora_alteracao, preco_venda, preco_custo, preco_compra, preco_venda2, "
              + "estoque, estoque_minimo, estoque_max, peso_bruto, trib_icmsaliqsaida, "
              + "id_cst, id_cfop, id_unidade, id_categoria, id_subcategoria, id_fabricante, "
              + "ativo, id_empresa) "
              + "VALUES ('" + TIPO_MERCADORIA + "',?,?,'',?,?,?,?,?,NOW(),NOW(),?,?,?,?,?,?,?,?,?,"
              + "?,?,?,?,?," + FABRICANTE_PADRAO + ",?," + ID_EMPRESA + ")");

            st = origem.createStatement();
            rs = st.executeQuery(sqlProduto(cols, temInventario));

            while (rs.next()) {
                String nome = SsrestroUtil.txt(rs, "descricao").toUpperCase();
                if (!SsrestroUtil.temNome(nome)) { ign++; continue; }

                String codigo = SsrestroUtil.chave(SsrestroUtil.txt(rs, "codigo"));
                String apelido = SsrestroUtil.txt(rs, "apelido").toUpperCase();
                // Apelido so' vira referencia quando diz algo que o nome ja' nao diz.
                String referencia = apelido.equals(nome) ? "" : apelido;

                boolean fracionado = "1".equals(SsrestroUtil.txt(rs, "fracionado"))
                                  || "true".equalsIgnoreCase(SsrestroUtil.txt(rs, "fracionado"));
                boolean ativo = !"0".equals(SsrestroUtil.txt(rs, "ativo"))
                             && !"false".equalsIgnoreCase(SsrestroUtil.txt(rs, "ativo"));
                if (!ativo) inativos++;

                String unidade = SsrestroUtil.txt(rs, "una").toUpperCase();
                if (unidade.isEmpty()) unidade = SsrestroUnidadeStep.PADRAO;

                double preco   = SsrestroUtil.clamp(numBR(rs, "precovenda"));
                double estoque = temInventario ? SsrestroUtil.clamp(numBR(rs, "estoque")) : 0.0;
                if (estoque != 0.0) comEstoque++;
                if (estoque < 0.0) negativos++;

                try {
                    pst.setString(1, MARCA);
                    pst.setString(2, fit(codigo, 50));
                    pst.setString(3, fit(nome, 250));
                    pst.setString(4, fit(SsrestroUtil.txt(rs, "comentarios").toUpperCase(), 250));
                    pst.setString(5, fit(referencia, 50));
                    // Sem balanca: nao existe codigo de balanca nem peso de etiqueta nesta origem.
                    pst.setString(6, "N");
                    pst.setString(7, fracionado ? "S" : "N");
                    pst.setDouble(8,  preco > PRECO_ABSURDO ? 0.0 : preco);
                    pst.setDouble(9,  SsrestroUtil.clamp(numBR(rs, "precocompra")));
                    pst.setDouble(10, SsrestroUtil.clamp(numBR(rs, "precocompra")));
                    pst.setDouble(11, SsrestroUtil.clamp(numBR(rs, "precovenda2")));
                    pst.setDouble(12, estoque);
                    pst.setDouble(13, SsrestroUtil.clamp(numBR(rs, "estoqueminimo")));
                    pst.setDouble(14, SsrestroUtil.clamp(numBR(rs, "estoquemaximo")));
                    pst.setDouble(15, SsrestroUtil.clamp(numBR(rs, "peso")));
                    pst.setDouble(16, SsrestroUtil.clamp(numBR(rs, "aliquota")));
                    setIdOuNulo(pst, 17, idCst);
                    pst.setInt(18, idCfop);
                    setIdOuNulo(pst, 19, mapaUnidade.get(unidade));
                    setIdOuNulo(pst, 20, mapaCategoria.get(
                        SsrestroUtil.chave(SsrestroUtil.txt(rs, "categoria"))));
                    setIdOuNulo(pst, 21, mapaSubcategoria.get(
                        SsrestroUtil.chave(SsrestroUtil.txt(rs, "setor"))));
                    pst.setString(22, ativo ? "1" : "0");
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[" + getNome() + "] produto codigo=" + codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto codigo=" + codigo + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err + ign) % 500 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro gravando produto: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[" + getNome() + "] " + inativos + " produto(s) inativo(s) na origem, "
               + comEstoque + " com estoque diferente de zero (" + negativos
               + " negativo(s), que o AjusteGeralStep zera).");
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /**
     * O SELECT do produto, com o saldo do último inventário por subconsulta.
     *
     * <p>O {@code MAX(Período)} é por produto, e o saldo é a SOMA das linhas desse período —
     * um produto tem uma linha por loja/setor dentro do mesmo período.
     */
    private String sqlProduto(java.util.Set<String> cols, boolean temInventario) {
        String tabela = SsrestroUtil.ORIGEM + "." + SsrestroUtil.id(TABELA);
        String inv    = SsrestroUtil.ORIGEM + "." + SsrestroUtil.id(TABELA_INVENTARIO);
        String colProduto = SsrestroUtil.id("Produto");
        String colPeriodo = SsrestroUtil.id("Período");

        StringBuilder sb = new StringBuilder();
        sb.append("SELECT ")
          .append(SsrestroUtil.txt(cols, "p", "Código", "codigo", 20)).append(", ")
          .append(SsrestroUtil.txt(cols, "p", "Descrição", "descricao", 50)).append(", ")
          .append(SsrestroUtil.txt(cols, "p", "Comentários", "comentarios", 40)).append(", ")
          .append(SsrestroUtil.txt(cols, "p", "Apelido", "apelido", 20)).append(", ")
          .append(SsrestroUtil.txt(cols, "p", "Ativo", "ativo", 10)).append(", ")
          .append(SsrestroUtil.txt(cols, "p", "Fracionado", "fracionado", 10)).append(", ")
          .append(SsrestroUtil.txt(cols, "p", "UNA", "una", 10)).append(", ")
          .append(SsrestroUtil.txt(cols, "p", "Categoria", "categoria", 20)).append(", ")
          .append(SsrestroUtil.txt(cols, "p", "Setor", "setor", 20)).append(", ")
          .append(SsrestroUtil.txt(cols, "p", "Alíquota", "aliquota", 40)).append(", ")
          .append(SsrestroUtil.txt(cols, "p", "PreçoDeCompra", "precocompra", 40)).append(", ")
          .append(SsrestroUtil.txt(cols, "p", "PreçoDeVenda", "precovenda", 40)).append(", ")
          .append(SsrestroUtil.txt(cols, "p", "PreçoDeVenda2", "precovenda2", 40)).append(", ")
          .append(SsrestroUtil.txt(cols, "p", "EstoqueMínimo", "estoqueminimo", 40)).append(", ")
          .append(SsrestroUtil.txt(cols, "p", "EstoqueMáximo", "estoquemaximo", 40)).append(", ")
          .append(SsrestroUtil.txt(cols, "p", "Peso", "peso", 40));

        if (temInventario) {
            sb.append(", CAST(e.saldo AS VARCHAR(40)) AS estoque");
        }
        sb.append(" FROM ").append(tabela).append(" p");

        if (temInventario) {
            sb.append(" LEFT JOIN (SELECT i.").append(colProduto).append(" AS produto, ")
              .append("SUM(i.").append(SsrestroUtil.id("QDE")).append(") AS saldo")
              .append(" FROM ").append(inv).append(" i")
              .append(" INNER JOIN (SELECT ").append(colProduto).append(" AS produto, ")
              .append("MAX(").append(colPeriodo).append(") AS periodo FROM ").append(inv)
              .append(" GROUP BY ").append(colProduto).append(") u")
              .append(" ON u.produto = i.").append(colProduto)
              .append(" AND u.periodo = i.").append(colPeriodo)
              .append(" GROUP BY i.").append(colProduto).append(") e")
              .append(" ON e.produto = p.").append(SsrestroUtil.id("Código"));
        }
        sb.append(" ORDER BY p.").append(SsrestroUtil.id("Código"));
        return sb.toString();
    }

    private static void setIdOuNulo(PreparedStatement pst, int pos, Integer id) throws SQLException {
        if (id == null) pst.setNull(pos, Types.INTEGER);
        else pst.setInt(pos, id.intValue());
    }

    private static boolean ehSimples(MigracaoContext ctx) {
        String regime = ctx.getConfig().getRegimeTributario();
        return regime == null || regime.trim().isEmpty()
            || regime.trim().toUpperCase().startsWith("SIMPLES");
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Integer> mapa(MigracaoContext ctx, String chave) {
        Map<String, Integer> m = (Map<String, Integer>) ctx.get(chave);
        return m != null ? m : new java.util.HashMap<String, Integer>();
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto",
                   "rollback SsrestroProdutoStep");
    }
}

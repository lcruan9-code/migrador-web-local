package br.com.lcsistemas.syspdv.i9amazon.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * I9 ({@code cad_produto}) → {@code lc_sistemas.produto}.
 *
 * <h3>O código do LC é o {@code cod}</h3>
 *
 * <p>O script do setor leva {@code cod_referencia} para o {@code produto.codigo} — e na
 * base medida essa coluna está <b>vazia nos 15.321 produtos</b>. O código de verdade é o
 * {@code cad_produto.cod}, que é {@code NOT NULL}; a referência fica com o
 * {@code cod_referencia} quando existe, senão com o {@code cod_fabricante}.
 *
 * <h3>Balança</h3>
 *
 * <p>Produto que a origem marca com {@code adi_pode_balanca = 1} sai com
 * {@code pode_balanca} e {@code pode_fracionado} em {@code 'S'} e com o código completado
 * no modo que o operador escolheu no portal ({@link I9Util#codigoBalanca}). O resto do
 * cadastro mantém as flags da origem e o código como está.
 *
 * <p>Na base do açougue são 77 itens — ALCATRA KG, CHÃ KG, CONTRA FILÉ KG — e o {@code cod}
 * deles já vem com 4 ou 6 dígitos e o zero à esquerda no lugar.
 *
 * <h3>Um produto por código de barras</h3>
 *
 * <p>{@code cad_produto_gtin} guarda vários GTINs por produto. O primeiro vira o código de
 * barras do produto; <b>cada um dos demais vira um produto próprio</b>, como grade — é o
 * padrão da casa (VELO, NEOPDV) e a decisão do operador em 29/10/2026.
 *
 * <p>O produto extra sai com <b>estoque zero</b> e sem {@code codigo} nem
 * {@code referencia}: repetir o saldo nas linhas extras foi o que pôs 619.578 unidades
 * fantasma no LC no SYSPDV, e repetir o código criaria código duplicado.
 */
public class I9ProdutoStep extends StepBase {

    private static final int CATEGORIA_PADRAO    = 1;
    private static final int SUBCATEGORIA_PADRAO = 1;
    private static final int FABRICANTE_PADRAO   = 1;
    private static final String TIPO_MERCADORIA  = "PRODUTO";
    private static final String ORIGEM_PADRAO    = "0";

    @Override public String getNome() { return "ProdutoStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = 100000",
                   "reset AI produto");

        boolean simples = regimeSimples(ctx);
        String modoBalanca = ctx.getConfig().getCodigoBalanca();
        Map<String, Integer> csts;
        try {
            csts = I9Util.cstsDoRegime(my, simples);
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo lc_sistemas.cst: " + e.getMessage(), e);
        }

        Map<Integer, Integer> mapaCategoria    = I9SubcategoriaStep.mapaInt(ctx, I9CategoriaStep.MAPA);
        Map<Integer, Integer> mapaSubcategoria = I9SubcategoriaStep.mapaInt(ctx, I9SubcategoriaStep.MAPA);
        Map<Integer, Integer> mapaFabricante   = I9SubcategoriaStep.mapaInt(ctx, I9FabricanteStep.MAPA);
        Map<Integer, Integer> mapaFornecedor   = I9SubcategoriaStep.mapaInt(ctx, I9FornecedorStep.MAPA);
        Map<String, Integer>  mapaNcm          = mapaTexto(ctx, I9NcmStep.MAPA);
        Map<String, Integer>  mapaCest         = mapaTexto(ctx, I9CestStep.MAPA);
        Map<String, Integer>  mapaUnidade      = mapaTexto(ctx, I9UnidadeStep.MAPA);

        Map<Integer, Integer> categoriaDaSub = categoriaDaSubcategoria(origem, mapaCategoria);
        Map<Integer, List<String>> gtins;
        try {
            gtins = I9Produtos.gtinsPorProduto(origem);
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo GTIN: " + e.getMessage(), e);
        }
        Map<Integer, Integer> fornecedorDoProduto = I9Produtos.fornecedorDoProduto(origem);

        int ins = 0, ign = 0, err = 0;
        int extras = 0, balanca = 0, codigoCompletado = 0, semNome = 0, semCodigo = 0;
        int comSt = 0, semNcm = 0;

        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(I9Produtos.sqlProduto());

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.produto("
              + "tipo_produto, codigo, referencia, codigo_barras, nome, descricao, "
              + "pode_balanca, pode_fracionado, datahora_cadastro, datahora_alteracao, "
              + "preco_custo, custo_medio, preco_venda, "
              + "preco_venda2, qtd_minimapv2, desconto_max2, "
              + "preco_venda3, qtd_minimapv3, desconto_max3, preco_venda4, "
              + "estoque, estoque_minimo, estoque_max, local, trib_genero, origem_produto, "
              + "trib_pissaida, trib_pisaliqsaida, trib_cofinssaida, trib_cofinsaliqsaida, "
              + "id_cst, id_cfop, id_ncm, id_cest, id_unidade, id_categoria, "
              + "id_subcategoria, id_fabricante, id_fornecedor, ativo, id_empresa) "
              + "VALUES ('" + TIPO_MERCADORIA + "',?,?,?,?,?,"
              + "?,?,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP,"
              + "?,?,?,"
              + "?,?,?,"
              + "?,?,?,?,"
              + "?,?,?,?,?,'" + ORIGEM_PADRAO + "',"
              + "?,?,?,?,"
              + "?,?,?,?,?,?,"
              + "?,?,?,'1'," + ID_EMPRESA + ")");

            while (rs.next()) {
                Integer id = toIntOrNull(rs.getString("id"));
                String nome = I9Util.s(rs.getString("descricao")).toUpperCase();
                if (id == null || nome.isEmpty()) { semNome++; ign++; continue; }

                boolean ehBalanca   = umOuZero(rs.getString("adi_pode_balanca"));
                boolean fracionado  = ehBalanca || umOuZero(rs.getString("adi_pode_fracionado"));
                if (ehBalanca) balanca++;

                String codigoCru = I9Util.s(rs.getString("cod"));
                String codigo = ehBalanca ? I9Util.codigoBalanca(codigoCru, modoBalanca) : codigoCru;
                if (ehBalanca && !codigo.equals(codigoCru)) codigoCompletado++;
                if (codigo.isEmpty()) semCodigo++;

                String referencia = I9Util.s(rs.getString("cod_referencia"));
                if (referencia.isEmpty()) referencia = I9Util.s(rs.getString("cod_fabricante"));

                String ncm = I9Util.ncm(rs.getString("ncm"));
                Integer idNcm = ncm.isEmpty() ? null : mapaNcm.get(ncm);
                if (idNcm == null) semNcm++;

                String cest = I9Util.soDigitos(rs.getString("cest"));
                Integer idCest = cest.length() == 7 ? mapaCest.get(cest) : null;

                String unidade = I9Util.s(rs.getString("unidade")).toUpperCase();
                if (unidade.isEmpty()) unidade = I9UnidadeStep.PADRAO;
                Integer idUnidade = mapaUnidade.get(unidade);
                if (idUnidade == null) idUnidade = mapaUnidade.get(I9UnidadeStep.PADRAO);

                Integer sub = toIntOrNull(rs.getString("id_subcategoria"));
                Integer idSubcategoria = sub == null ? null : mapaSubcategoria.get(sub);
                if (idSubcategoria == null) idSubcategoria = Integer.valueOf(SUBCATEGORIA_PADRAO);
                Integer idCategoria = sub == null ? null : categoriaDaSub.get(sub);
                if (idCategoria == null) idCategoria = Integer.valueOf(CATEGORIA_PADRAO);

                Integer fab = toIntOrNull(rs.getString("fabricante"));
                Integer idFabricante = fab == null ? null : mapaFabricante.get(fab);
                if (idFabricante == null) idFabricante = Integer.valueOf(FABRICANTE_PADRAO);

                Integer fornOrigem = fornecedorDoProduto.get(id);
                if (fornOrigem == null) fornOrigem = toIntOrNull(rs.getString("fornecedor"));
                Integer idFornecedor = fornOrigem == null ? null : mapaFornecedor.get(fornOrigem);

                String codigoTributario = I9Util.codigoTributario(rs.getString("cst_origem"), simples);
                if (I9Util.ehSubstituicao(codigoTributario)) comSt++;
                Integer idCst = csts.get(codigoTributario);
                int idCfop = I9Util.cfop(codigoTributario);

                Linha linha = new Linha();
                linha.nome       = nome;
                linha.descricao  = I9Util.s(rs.getString("descricao2")).toUpperCase();
                linha.balanca    = ehBalanca ? "S" : "N";
                linha.fracionado = fracionado ? "S" : "N";
                linha.custo      = numBR(rs, "pre_vCusto_medio");
                linha.custoMedio = numBR(rs, "pre_vCusto_Inicial");
                linha.venda      = numBR(rs, "pre_vPreco_venda");
                linha.venda2     = numBR(rs, "pre_vPreco_venda2");
                linha.qtdMin2    = numBR(rs, "pre_qtd_minimapv2");
                linha.desc2      = numBR(rs, "pre_pdesconto_max2");
                linha.venda3     = numBR(rs, "pre_vPreco_venda3");
                linha.qtdMin3    = numBR(rs, "pre_qtd_minimapv3");
                linha.desc3      = numBR(rs, "pre_pdesconto_max3");
                linha.venda4     = numBR(rs, "pre_vPreco_prazo");
                linha.estoque    = numBR(rs, "est_qtd");
                linha.estoqueMin = numBR(rs, "est_minimo");
                linha.estoqueMax = numBR(rs, "est_max");
                linha.local      = I9Util.s(rs.getString("est_local")).toUpperCase();
                linha.genero     = ncm.length() >= 2 ? ncm.substring(0, 2) : "";
                linha.pisCst     = I9Util.s(rs.getString("pis_cst"));
                linha.pisAliq    = numBR(rs, "pis_aliq");
                linha.cofinsCst  = I9Util.s(rs.getString("cofins_cst"));
                linha.cofinsAliq = numBR(rs, "cofins_aliq");
                linha.idCst = idCst; linha.idCfop = idCfop;
                linha.idNcm = idNcm; linha.idCest = idCest; linha.idUnidade = idUnidade;
                linha.idCategoria = idCategoria; linha.idSubcategoria = idSubcategoria;
                linha.idFabricante = idFabricante; linha.idFornecedor = idFornecedor;

                List<String> codigos = gtins.get(id);
                String barrasPrincipal = (codigos == null || codigos.isEmpty()) ? "" : codigos.get(0);

                // 1) o produto de verdade
                if (gravar(ctx, pst, linha, codigo, referencia, barrasPrincipal, true)) ins++;
                else err++;

                // 2) um produto a mais para cada codigo de barras que sobrou
                if (codigos != null) {
                    for (int k = 1; k < codigos.size(); k++) {
                        if (gravar(ctx, pst, linha, "", "", codigos.get(k), false)) { ins++; extras++; }
                        else err++;
                    }
                }

                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(),
                "Erro lendo " + I9Produtos.TABELA + ": " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[" + getNome() + "] regime=" + (simples ? "SIMPLES" : "NORMAL")
               + " substituicao=" + comSt + " | balanca=" + balanca
               + " (modo=" + modoBalanca + ", codigo completado=" + codigoCompletado + ")"
               + " | produtos extras por codigo de barras=" + extras
               + " | sem nome=" + semNome + " sem codigo=" + semCodigo
               + " sem NCM no de-para=" + semNcm);

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** Grava uma linha de produto. Devolve {@code false} quando falhou (já logado). */
    private boolean gravar(MigracaoContext ctx, PreparedStatement pst, Linha l,
                           String codigo, String referencia, String barras, boolean principal) {
        try {
            int i = 1;
            pst.setString(i++, fit(codigo, 50));
            pst.setString(i++, fit(referencia, 50));
            pst.setString(i++, fit(barras, 15));
            pst.setString(i++, fit(l.nome, 250));
            pst.setString(i++, fit(l.descricao, 250));
            pst.setString(i++, l.balanca);
            pst.setString(i++, l.fracionado);
            pst.setDouble(i++, I9Util.clamp(l.custo));
            pst.setDouble(i++, I9Util.clamp(l.custoMedio));
            pst.setDouble(i++, I9Util.clamp(l.venda));
            pst.setDouble(i++, I9Util.clamp(l.venda2));
            pst.setDouble(i++, I9Util.clamp(l.qtdMin2));
            pst.setDouble(i++, I9Util.clamp(l.desc2));
            pst.setDouble(i++, I9Util.clamp(l.venda3));
            pst.setDouble(i++, I9Util.clamp(l.qtdMin3));
            pst.setDouble(i++, I9Util.clamp(l.desc3));
            pst.setDouble(i++, I9Util.clamp(l.venda4));
            // O estoque fica SO' no produto principal: repetir cria estoque fantasma.
            pst.setDouble(i++, principal ? I9Util.clamp(l.estoque) : 0.0);
            pst.setDouble(i++, principal ? I9Util.clamp(l.estoqueMin) : 0.0);
            pst.setDouble(i++, principal ? I9Util.clamp(l.estoqueMax) : 0.0);
            pst.setString(i++, fit(l.local, 80));
            pst.setString(i++, fit(l.genero, 2));
            pst.setString(i++, fit(l.pisCst, 3));
            pst.setDouble(i++, I9Util.clamp(l.pisAliq));
            pst.setString(i++, fit(l.cofinsCst, 3));
            pst.setDouble(i++, I9Util.clamp(l.cofinsAliq));
            setInteiro(pst, i++, l.idCst);
            pst.setInt(i++, l.idCfop);
            setInteiro(pst, i++, l.idNcm);
            setInteiro(pst, i++, l.idCest);
            setInteiro(pst, i++, l.idUnidade);
            pst.setInt(i++, l.idCategoria.intValue());
            pst.setInt(i++, l.idSubcategoria.intValue());
            pst.setInt(i++, l.idFabricante.intValue());
            setInteiro(pst, i++, l.idFornecedor);
            pst.executeUpdate();
            return true;
        } catch (SQLException e) {
            LOG.warning("[" + getNome() + "] produto=" + l.nome + " barras=" + barras
                      + ": " + e.getMessage());
            guardarAmostraErro(ctx, "produto " + l.nome + " -> " + e.getMessage());
            return false;
        }
    }

    /** {@code cad_subcategoria.id} → categoria.id do destino, pelo pai da subcategoria. */
    private Map<Integer, Integer> categoriaDaSubcategoria(Connection origem,
                                                          Map<Integer, Integer> mapaCategoria) {
        Map<Integer, Integer> mapa = new HashMap<Integer, Integer>();
        Statement st = null; ResultSet rs = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery("SELECT id, id_categoria FROM " + I9Produtos.TABELA_SUBCAT);
            while (rs.next()) {
                Integer sub = toIntOrNull(rs.getString("id"));
                Integer cat = toIntOrNull(rs.getString("id_categoria"));
                if (sub == null || cat == null) continue;
                Integer destino = mapaCategoria.get(cat);
                if (destino != null) mapa.put(sub, destino);
            }
        } catch (SQLException e) {
            LOG.warning("[" + getNome() + "] categoria da subcategoria: " + e.getMessage());
        } finally { close(rs); close(st); }
        return mapa;
    }

    /** As flags da origem são {@code tinyint(1)}: 1 é sim, o resto é não. */
    private static boolean umOuZero(String v) {
        Integer n = toIntOrNull(v);
        return n != null && n.intValue() == 1;
    }

    private static void setInteiro(PreparedStatement pst, int i, Integer v) throws SQLException {
        if (v == null) pst.setNull(i, Types.INTEGER); else pst.setInt(i, v.intValue());
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Integer> mapaTexto(MigracaoContext ctx, String chave) {
        Object o = ctx.get(chave);
        return o instanceof Map ? (Map<String, Integer>) o : new HashMap<String, Integer>();
    }

    /** O regime vem do portal, nunca de heurística (contrato, seção 5). */
    private static boolean regimeSimples(MigracaoContext ctx) {
        String regime = ctx.getConfig().getRegimeTributario();
        return regime == null || regime.trim().isEmpty()
            || regime.trim().toUpperCase().startsWith("SIMPLES");
    }

    /** Os campos de um produto que as linhas extras repetem. */
    private static final class Linha {
        String nome, descricao, balanca, fracionado, local, genero, pisCst, cofinsCst;
        double custo, custoMedio, venda, venda2, qtdMin2, desc2, venda3, qtdMin3, desc3, venda4;
        double estoque, estoqueMin, estoqueMax, pisAliq, cofinsAliq;
        Integer idCst, idNcm, idCest, idUnidade, idCategoria, idSubcategoria,
                idFabricante, idFornecedor;
        int idCfop;
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto", "rollback I9ProdutoStep");
    }
}

package br.com.lcsistemas.syspdv.tcl.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;
import br.com.lcsistemas.syspdv.tcl.TclTributacao;

import java.sql.*;
import java.util.Map;

/**
 * TCL ERP ({@code tclerp.produto} + preço + estoque + fornecedor) → {@code lc_sistemas.produto}.
 * 10.628 produtos na base medida em 18/11/2026.
 *
 * <p><b>De onde vem cada coisa, e por quê</b> (tudo medido na base real):
 *
 * <ul>
 *   <li><b>preço de venda:</b> de {@code tabela_preco_produto} (1 = VAREJO, 2 = ATACADO), nunca
 *       de {@code produto.VALOR_VENDA} — essa coluna está <b>zerada ou nula nos 10.628
 *       produtos</b>. 10.610 têm preço de varejo; o atacado só tem preço em <b>16</b>.</li>
 *   <li><b>custo:</b> {@code VALOR_COMPRA} (10.558 preenchidos), {@code CUSTO_MEDIO_LIQUIDO}
 *       (10.495) e {@code VALOR_CUSTO} (10.558), cada um no seu campo. O script do setor
 *       buscava o custo em {@code fornecedor_produto} com {@code LIMIT 1,1} — que pega a
 *       <b>segunda</b> linha: para os 8.731 produtos de fornecedor único não devolve nada, e
 *       para os 1.827 restantes traz o custo do segundo fornecedor (medimos uma linha de
 *       R$ 743,76 num produto de R$ 22,99). O cadastro do próprio produto é mais confiável.</li>
 *   <li><b>estoque:</b> de {@code produto_estoque} (empresa 1, uma linha por produto).
 *       {@code produto.QUANTIDADE_ESTOQUE} é <b>NULL nos 10.628</b>. 706 produtos têm estoque
 *       negativo (soma −21.517,231) e vão como estão: é o que a loja tem.</li>
 *   <li><b>referência e fornecedor:</b> da linha de {@code fornecedor_produto} de compra mais
 *       recente ({@code DATA_ULTIMA_COMPRA}), não de uma qualquer.</li>
 *   <li><b>código:</b> sai do {@code ID}. {@code CODIGO_BALANCA} é nulo nos 10.628.</li>
 *   <li><b>balança:</b> {@code EXPORTA_PARA_BALANCA}, que é 'N' em todos — nenhum produto
 *       desta loja vai para balança.</li>
 *   <li><b>tributação:</b> {@link TclTributacao}, lida das tabelas {@code tribut_*} da origem.</li>
 * </ul>
 *
 * <p>PIS/COFINS de saída saem como '07' (isenta), que é o que o script do setor grava — não há
 * medição na origem que diga outra coisa, e é decisão fiscal deles.
 */
public class TclProdutoStep extends StepBase {

    @Override public String getNome() { return "ProdutoStep"; }

    @Override
    @SuppressWarnings("unchecked")
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my     = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = 100000", "reset AI produto");

        Map<Integer, Integer> mapaUnid = (Map<Integer, Integer>) ctx.get("mapaUnidadeTcl");
        Map<Integer, Integer> mapaCat  = (Map<Integer, Integer>) ctx.get("mapaCategoriaTcl");
        Map<Integer, Integer> mapaFab  = (Map<Integer, Integer>) ctx.get("mapaFabricanteTcl");
        Map<Integer, Integer> mapaNcm  = (Map<Integer, Integer>) ctx.get("mapaNcmTcl");
        Map<Integer, Integer> mapaForn = (Map<Integer, Integer>) ctx.get("mapaFornecedorTcl");
        Map<String, Integer>  mapaCest = ctx.getMapaCest();
        TclTributacao trib = (TclTributacao) ctx.get("tributacaoTcl");

        int ins = 0, ign = 0, err = 0, negativos = 0;

        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT p.ID, p.NOME, p.DESCRICAO, p.GTIN, p.NCM, p.CODIGO_CEST, p.LOCALIZACAO, "
                + "       p.INATIVO, p.DATA_CADASTRO, p.PORCENTO_COMISSAO, p.EXPORTA_PARA_BALANCA, "
                + "       p.CODIGO_BALANCA, p.ID_UNIDADE_PRODUTO, p.ID_NCM, p.ID_PRODUTO_CATEGORIA, "
                + "       p.ID_MARCA_PRODUTO, p.ID_GRUPO_TRIBUTARIO, "
                + "       p.VALOR_COMPRA, p.VALOR_CUSTO, p.CUSTO_MEDIO_LIQUIDO, "
                + "       e.QUANTIDADE_ESTOQUE, e.ESTOQUE_MINIMO, e.ESTOQUE_MAXIMO, "
                + "       v.PRECO AS preco_varejo, a.PRECO AS preco_atacado, "
                + "       f.CODIGO_FORNECEDOR_PRODUTO AS referencia, f.ID_FORNECEDOR "
                + "FROM tclerp.produto p "
                + "LEFT JOIN tclerp.produto_estoque e "
                + "       ON e.ID_PRODUTO = p.ID AND e.ID_EMPRESA = 1 "
                + "LEFT JOIN tclerp.tabela_preco_produto v "
                + "       ON v.ID_PRODUTO = p.ID AND v.ID_TABELA_PRECO = 1 "
                + "LEFT JOIN tclerp.tabela_preco_produto a "
                + "       ON a.ID_PRODUTO = p.ID AND a.ID_TABELA_PRECO = 2 "
                + "LEFT JOIN tclerp.fornecedor_produto f ON f.ID = ("
                + "    SELECT ff.ID FROM tclerp.fornecedor_produto ff WHERE ff.ID_PRODUTO = p.ID "
                + "    ORDER BY ff.DATA_ULTIMA_COMPRA DESC, ff.ID DESC LIMIT 1) "
                + "WHERE CHAR_LENGTH(TRIM(p.NOME)) >= 1 "
                + "ORDER BY p.ID");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.produto(codigo, codigo_barras, trib_genero, nome, "
                + "descricao, preco_compra, custo_medio, preco_custo, preco_venda, preco_venda2, "
                + "ativo, datahora_cadastro, comissao, pode_balanca, pode_fracionado, local, "
                + "id_unidade, id_cst, id_cfop, trib_icmsaliqsaida, trib_pissaida, trib_cofinssaida, "
                + "id_ncm, id_cest, id_fabricante, id_categoria, referencia, id_fornecedor, "
                + "estoque, estoque_minimo, estoque_max, id_empresa) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,'07','07',?,?,?,?,?,?,?,?,?,1)");

            while (rs.next()) {
                int    id   = rs.getInt("ID");
                String nome = fit(octets(rs, "NOME"), 250).trim();
                if (nome.isEmpty()) { ign++; continue; }

                // CODIGO_BALANCA é nulo nos 10.628 desta base — a regra fica porque a próxima
                // loja do TCL pode usar balança, e aí o código dela é que vale.
                String codBal = s(rs.getString("CODIGO_BALANCA"));
                String codigo = (!codBal.isEmpty() && !"0".equals(codBal)) ? codBal : String.valueOf(id);

                String ncmTxt  = s(rs.getString("NCM"));
                String genero  = ncmTxt.length() >= 2 ? ncmTxt.substring(0, 2) : "";
                String balanca = "S".equalsIgnoreCase(s(rs.getString("EXPORTA_PARA_BALANCA"))) ? "S" : "N";

                double estoque = numBR(rs, "QUANTIDADE_ESTOQUE");
                if (estoque < 0) negativos++;

                Integer idUnid = mapaUnid != null ? mapaUnid.get(rs.getInt("ID_UNIDADE_PRODUTO")) : null;
                Integer idCat  = mapaCat  != null ? mapaCat.get(rs.getInt("ID_PRODUTO_CATEGORIA")) : null;
                Integer idFab  = mapaFab  != null ? mapaFab.get(rs.getInt("ID_MARCA_PRODUTO")) : null;
                Integer idNcm  = mapaNcm  != null ? mapaNcm.get(rs.getInt("ID_NCM")) : null;
                Integer idForn = mapaForn != null ? mapaForn.get(rs.getInt("ID_FORNECEDOR")) : null;
                Integer idCest = null;
                String cestTxt = s(rs.getString("CODIGO_CEST"));
                if (mapaCest != null && cestTxt.length() == 7) idCest = mapaCest.get(cestTxt);

                int grupo = rs.getInt("ID_GRUPO_TRIBUTARIO");
                TclTributacao.Resultado t = trib != null
                    ? trib.resolver(rs.wasNull() ? null : Integer.valueOf(grupo))
                    : new TclTributacao.Resultado(null, TclTributacao.CFOP_NORMAL, 0.0);

                Date cadastro = safeGetDate(rs, "DATA_CADASTRO");

                try {
                    pst.setString(1, fit(codigo, 50));
                    pst.setString(2, fit(s(rs.getString("GTIN")), 15));
                    pst.setString(3, fit(genero, 3));
                    pst.setString(4, nome);
                    pst.setString(5, fit(octets(rs, "DESCRICAO"), 250));
                    pst.setDouble(6, numBR(rs, "VALOR_COMPRA"));
                    pst.setDouble(7, numBR(rs, "CUSTO_MEDIO_LIQUIDO"));
                    pst.setDouble(8, numBR(rs, "VALOR_CUSTO"));
                    pst.setDouble(9, numBR(rs, "preco_varejo"));
                    pst.setDouble(10, numBR(rs, "preco_atacado"));
                    pst.setString(11, "N".equalsIgnoreCase(s(rs.getString("INATIVO"))) ? "1" : "0");
                    if (cadastro != null) pst.setString(12, cadastro.toString() + " 00:00:00");
                    else pst.setNull(12, Types.VARCHAR);
                    pst.setDouble(13, numBR(rs, "PORCENTO_COMISSAO"));
                    pst.setString(14, balanca);
                    pst.setString(15, balanca);
                    pst.setString(16, fit(octets(rs, "LOCALIZACAO"), 80));
                    setIntOrNull(pst, 17, idUnid);
                    setIntOrNull(pst, 18, t.idCst);
                    pst.setInt(19, t.idCfop);
                    pst.setDouble(20, t.aliquotaIcms);
                    setIntOrNull(pst, 21, idNcm);
                    setIntOrNull(pst, 22, idCest);
                    setIntOrNull(pst, 23, idFab);
                    setIntOrNull(pst, 24, idCat);
                    pst.setString(25, fit(s(rs.getString("referencia")), 50));
                    setIntOrNull(pst, 26, idForn);
                    pst.setDouble(27, estoque);
                    pst.setDouble(28, numBR(rs, "ESTOQUE_MINIMO"));
                    pst.setDouble(29, numBR(rs, "ESTOQUE_MAXIMO"));
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[TclProdutoStep] produto=" + id + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto id=" + id + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err + ign) % 500 == 0) {
                    try { my.commit(); } catch (SQLException ignored) { /* segue */ }
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo produto: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        if (negativos > 0) {
            LOG.info("[TclProdutoStep] " + negativos + " produto(s) com estoque NEGATIVO na origem"
                + " — migrados como estão.");
        }
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    private static void setIntOrNull(PreparedStatement pst, int pos, Integer v) throws SQLException {
        if (v != null) pst.setInt(pos, v); else pst.setNull(pos, Types.INTEGER);
    }

    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto", "rollback TclProdutoStep");
    }
}

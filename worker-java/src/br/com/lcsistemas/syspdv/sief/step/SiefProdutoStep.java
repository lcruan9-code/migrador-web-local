package br.com.lcsistemas.syspdv.sief.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * SIEF PRODUTOS → lc_sistemas.produto. Espelha o bloco PRODUTO do SCRIPT.txt.
 *
 * <p>INSERT (colunas conferidas em banco_novo.sql — tabela produto):
 * (codigo, referencia, nome, descricao, preco_venda, preco_custo, estoque, codigo_barras,
 *  id_subcategoria, id_fornecedor, id_unidade, id_categoria, id_ncm, id_empresa, id_cst, id_cfop).
 *
 * <p>Mapeamentos:
 * <ul>
 *   <li>codigo = PRODUTOS.ID; referencia = REFERENCIA; nome = descricao = DESCRICAO</li>
 *   <li>preco_venda = PRECOVENDA (BIGINT scale-2 — Jaybird já aplica a escala via getDouble)</li>
 *   <li>preco_custo = PRECOCUSTO (DOUBLE scale-2)</li>
 *   <li>estoque ← ESTOQUES.ESTOQUE por REFERENCIA (1 filial, join simples)</li>
 *   <li>codigo_barras ← CODIGOS_BARRAS.CODIGOBARRAS por REFERENCIA</li>
 *   <li>id_unidade ← UNIDADE (6 chars); id_categoria ← GRUPO; id_subcategoria ← COMPLEMENTO;
 *       id_ncm ← CLASSIFICACAOFISCAL (8 díg); id_fornecedor ← CNPJFORNECEDOR (→CNPJ, fallback nome)</li>
 *   <li>id_cst: todos CST=40 → codigotributario '300' (tabela B); id_cfop = 289; id_empresa = 1</li>
 * </ul>
 */
public class SiefProdutoStep extends SiefStepBase {

    // Lookups destino
    private final Map<String, Integer> ncmCodToId = new HashMap<>();   // codigo (8 díg) → id
    private final Map<String, Integer> unidToId   = new HashMap<>();   // UPPER(descricao 6) → id
    private final Map<String, Integer> catToId    = new HashMap<>();   // UPPER(nome) → id
    private final Map<String, Integer> cstB       = new HashMap<>();   // codigotributario → id (tabela B)
    private Integer idCstPadrao = null;
    // Lookups origem (FB) por REFERENCIA
    private final Map<String, Double> estoquePorRef   = new HashMap<>();
    private final Map<String, String> codBarrasPorRef = new HashMap<>();
    // Mapas do FornecedorStep
    @SuppressWarnings("unchecked")
    private Map<String, Integer> fornCnpj = new HashMap<>();
    @SuppressWarnings("unchecked")
    private Map<String, Integer> fornNome = new HashMap<>();
    @SuppressWarnings("unchecked")
    private Map<String, Integer> subcatMap = new HashMap<>();

    @Override public String getNome() { return "ProdutoStep"; }

    @Override
    @SuppressWarnings("unchecked")
    public void prepare(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();
        try {
            loadStrInt(my, "SELECT codigo, id FROM lc_sistemas.ncm", ncmCodToId, false);
            loadStrInt(my, "SELECT descricao, id FROM lc_sistemas.unidade", unidToId, true);
            loadStrInt(my, "SELECT nome, id FROM lc_sistemas.categoria", catToId, true);

            Statement st = my.createStatement();
            ResultSet rs = st.executeQuery("SELECT id, codigotributario, tabela FROM lc_sistemas.cst");
            while (rs.next()) {
                String cod = s(rs.getString("codigotributario"));
                String tab = s(rs.getString("tabela"));
                if ("B".equalsIgnoreCase(tab)) cstB.put(cod, rs.getInt("id"));
            }
            close(rs); close(st);
            idCstPadrao = cstB.get(CST_CODIGOTRIBUTARIO); // '300' (CST 40 → Simples)

            // Estoque por REFERENCIA (1 filial)
            st = fb.createStatement();
            rs = st.executeQuery("SELECT REFERENCIA, ESTOQUE FROM ESTOQUES");
            while (rs.next()) {
                String ref = sCol(rs, "REFERENCIA");
                if (!ref.isEmpty()) estoquePorRef.put(ref, clampD(rs.getDouble("ESTOQUE")));
            }
            close(rs); close(st);

            // Código de barras por REFERENCIA
            st = fb.createStatement();
            rs = st.executeQuery("SELECT REFERENCIA, CODIGOBARRAS FROM CODIGOS_BARRAS");
            while (rs.next()) {
                String ref = sCol(rs, "REFERENCIA");
                if (!ref.isEmpty() && !codBarrasPorRef.containsKey(ref))
                    codBarrasPorRef.put(ref, sCol(rs, "CODIGOBARRAS"));
            }
            close(rs); close(st);
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro carregando lookups: " + e.getMessage(), e);
        }

        Object mc = ctx.get("mapaFornCnpjSief");
        if (mc instanceof Map) fornCnpj = (Map<String, Integer>) mc;
        Object mn = ctx.get("mapaFornNomeSief");
        if (mn instanceof Map) fornNome = (Map<String, Integer>) mn;
        Object ms = ctx.get("mapaSubcategoriaSief");
        if (ms instanceof Map) subcatMap = (Map<String, Integer>) ms;

        LOG.info("[SiefProdutoStep] lookups: ncm=" + ncmCodToId.size() + " unid=" + unidToId.size()
            + " cat=" + catToId.size() + " idCstPadrao=" + idCstPadrao
            + " estoque=" + estoquePorRef.size() + " codbarras=" + codBarrasPorRef.size()
            + " fornCnpj=" + fornCnpj.size() + " subcat=" + subcatMap.size());
    }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto ALTER COLUMN id RESTART WITH 100000", "reset produto AI");

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT ID, REFERENCIA, DESCRICAO, COMPLEMENTO, PRECOVENDA, PRECOCUSTO, UNIDADE, " +
                "CLASSIFICACAOFISCAL, GRUPO, CNPJFORNECEDOR FROM PRODUTOS");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.produto(codigo, referencia, nome, descricao, preco_venda, preco_custo, " +
                "estoque, codigo_barras, id_subcategoria, id_fornecedor, id_unidade, id_categoria, id_ncm, " +
                "id_cst, id_cfop, id_empresa) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 1)");

            while (rs.next()) {
                int codigo = rs.getInt("ID");
                String descricao = sCol(rs, "DESCRICAO");
                if (descricao.isEmpty()) { ign++; continue; }

                String ref = sCol(rs, "REFERENCIA");
                double precoVenda = clampD(rs.getDouble("PRECOVENDA")); // BIGINT scale-2 → escala aplicada
                double precoCusto = clampD(rs.getDouble("PRECOCUSTO")); // DOUBLE scale-2

                double estoque = estoquePorRef.getOrDefault(ref, 0.0);
                String codBarras = codBarrasPorRef.getOrDefault(ref, "");

                String complemento = sCol(rs, "COMPLEMENTO").toUpperCase();
                Integer idSub = subcatMap.get(complemento);

                String unidade = fit(sCol(rs, "UNIDADE"), 6).toUpperCase();
                if (unidade.isEmpty()) unidade = "UN";
                Integer idUnid = unidToId.get(unidade);

                String grupo = sCol(rs, "GRUPO").toUpperCase();
                Integer idCat = catToId.get(grupo);

                String ncmPad = digits(sCol(rs, "CLASSIFICACAOFISCAL"));
                Integer idNcm = ncmPad.length() == 8 ? ncmCodToId.get(ncmPad) : null;

                String cnpjForn = digits(sCol(rs, "CNPJFORNECEDOR"));
                Integer idForn = !cnpjForn.isEmpty() ? fornCnpj.get(cnpjForn) : null;

                try {
                    pst.setString(1, fit(String.valueOf(codigo), 50)); // codigo
                    pst.setString(2, fit(ref, 50));                    // referencia
                    pst.setString(3, fit(descricao, 250));             // nome
                    pst.setString(4, fit(descricao, 250));             // descricao
                    pst.setDouble(5, precoVenda);                      // preco_venda
                    pst.setDouble(6, precoCusto);                      // preco_custo
                    pst.setDouble(7, estoque);                         // estoque
                    pst.setString(8, fit(codBarras, 15));              // codigo_barras
                    setIntOrNull(pst, 9, idSub);                       // id_subcategoria
                    setIntOrNull(pst, 10, idForn);                     // id_fornecedor
                    setIntOrNull(pst, 11, idUnid);                     // id_unidade
                    setIntOrNull(pst, 12, idCat);                      // id_categoria
                    setIntOrNull(pst, 13, idNcm);                      // id_ncm
                    setIntOrNull(pst, 14, idCstPadrao);                // id_cst (CST 40 → '300')
                    pst.setInt(15, ID_CFOP_PADRAO);                    // id_cfop = 289
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException ex) {
                    err++;
                    guardarAmostraErro(ctx, "produto id=" + codigo + " → " + ex.getMessage());
                }
                if ((ins + err + ign) % 500 == 0) { try { my.commit(); } catch (SQLException ex2) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo PRODUTOS: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins); contarIgnorados(ctx, ign); contarErros(ctx, err);
    }

    /** FK não-resolvida vira NULL (e não 0) para o AjusteGeralStep aplicar o default correto. */
    private static void setIntOrNull(PreparedStatement pst, int idx, Integer v) throws SQLException {
        if (v == null) pst.setNull(idx, Types.INTEGER); else pst.setInt(idx, v);
    }

    private static void loadStrInt(Connection c, String sql, Map<String, Integer> dest, boolean upperKey) throws SQLException {
        Statement st = c.createStatement(); ResultSet rs = st.executeQuery(sql);
        while (rs.next()) {
            String k = s(rs.getString(1));
            if (upperKey) k = k.toUpperCase();
            if (!k.isEmpty()) dest.put(k, rs.getInt(2));
        }
        close(rs); close(st);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto", "rollback ProdutoStep");
    }
}

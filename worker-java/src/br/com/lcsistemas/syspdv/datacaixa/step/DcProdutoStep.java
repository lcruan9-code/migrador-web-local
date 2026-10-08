package br.com.lcsistemas.syspdv.datacaixa.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.HashMap;
import java.util.Map;

/**
 * DATACAIXA ({@code ITENS}) &rarr; {@code lc_sistemas.produto}.
 *
 * <p><b>Tributação: o padrão do regime, e só.</b> A {@code ITENS} tem NCM e CEST, mas
 * <b>nenhuma</b> coluna de CST, CFOP ou origem — e a {@code CONVERSAO_FISCAL} do DATACAIXA
 * chegou vazia. Não existe de onde tirar a situação tributária, então todo produto entra com o
 * padrão do regime escolhido na tela: CSOSN 102 no SIMPLES, CST 00 no NORMAL, sempre com CFOP
 * de venda. É a mesma exceção do MODERNIZA.
 *
 * <p>Isso <b>precisa</b> ser feito aqui: o script do setor insere o produto sem {@code id_cst}
 * e logo depois monta o grupo de tributação com {@code INNER JOIN cst ON cst.id = p.id_cst} —
 * que não casa com nada e deixa o cliente sem nenhum grupo.
 *
 * <p><b>Código de barras.</b> SCRIPT: acima de 14 caracteres não é EAN e vai para a
 * referência; abaixo disso, a referência é o {@code REFERENCIA_ID} (que o script zera quando é
 * igual ao próprio código).
 *
 * <p>{@code EXCLUIDO = 'N'}: o DATACAIXA apaga marcando, não removendo.
 */
public class DcProdutoStep extends StepBase {

    private static final int AUTO_INCREMENT_INICIAL = 100000;
    /** CFOP de venda tributada normal. */
    private static final int CFOP_PADRAO = 289;
    /** Acima disso o "código de barras" é outra coisa guardada ali. */
    private static final int EAN_TAMANHO_MAX = 14;

    @Override public String getNome() { return "ProdutoStep"; }

    @SuppressWarnings("unchecked")
    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = " + AUTO_INCREMENT_INICIAL,
                   "reset AI produto");

        boolean simples = !"NORMAL".equalsIgnoreCase(ctx.getConfig().getRegimeTributario());
        Integer idCst = cstPadrao(my, simples);

        Map<String, Integer> mNcm  = (Map<String, Integer>) mapa(ctx, DcFiscalStep.CHAVE_MAPA_NCM);
        Map<String, Integer> mCest = (Map<String, Integer>) mapa(ctx, DcFiscalStep.CHAVE_MAPA_CEST);
        Map<Integer, Integer> mCat  = (Map<Integer, Integer>) mapa(ctx, DcCategoriaStep.CHAVE_MAPA);
        Map<String, Integer> mUnid  = (Map<String, Integer>) mapa(ctx, DcUnidadeStep.CHAVE_MAPA);
        Map<Integer, Integer> mForn = (Map<Integer, Integer>) mapa(ctx, DcFornecedorStep.CHAVE_MAPA);

        LOG.info("[DcProdutoStep] regime=" + (simples ? "SIMPLES" : "NORMAL")
            + " | a origem nao tem CST: todo produto entra com o padrao do regime (id_cst="
            + idCst + ").");

        String agora = new java.sql.Timestamp(System.currentTimeMillis()).toString();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT ID_ITEM, ID_GRUPO, ID_FORNECEDOR, CODIGO, DESCRICAO, CODIGO_BARRAS, "
                + "UNIDADE, NCM, CEST, PRECO_CUSTO, PRECO_VENDA, ATIVO, CODIGO_ANP, "
                + "DESCRICAO_ANP, DERIVADO_GLP, GLGNN, GLGNI, VALOR_PARTIDA_GLP, "
                + "ESTOQUE_MINIMO, ESTOQUE_MAXIMO, ESTOQUE, DATA_CADASTRO, REFERENCIA_ID, "
                + "LOCALIZACAO_ESTOQUE, PRECO_VENDA_B, PRECO_VENDA_P, PRECO_VENDA_M, "
                + "COMISSAO, OBSERVACAO "
                + "FROM ITENS WHERE EXCLUIDO = 'N'");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.produto(codigo, nome, codigo_barras, referencia, "
                + "trib_genero, preco_custo, preco_venda, preco_venda2, preco_venda3, "
                + "preco_venda4, estoque, estoque_minimo, estoque_max, comissao, descricao, "
                + "local, datahora_cadastro, ativo, comb_cprodanp, comb_descanp, "
                + "comb_percentualgaspetroleo, comb_percentualgasnaturalnacional, "
                + "comb_percentualgasnaturalimportado, comb_valorpartida, id_ncm, id_cest, "
                + "id_cst, id_cfop, id_categoria, id_fornecedor, id_unidade, id_empresa) "
                + "VALUES (?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, "
                + "?, " + ID_EMPRESA + ")");

            while (rs.next()) {
                String nome = DcUtil.txt(rs.getString("DESCRICAO"));
                if (nome.isEmpty()) { ign++; continue; }

                String codigo = DcUtil.txt(rs.getString("CODIGO"));
                String[] barraRef = resolverBarras(rs.getString("CODIGO_BARRAS"),
                                                   rs.getString("REFERENCIA_ID"), codigo);
                String ncm  = DcFiscalStep.normNcm(rs.getString("NCM"));
                String cest = DcFiscalStep.normCest(rs.getString("CEST"));
                String cadastro = DcUtil.data(rs, "DATA_CADASTRO");

                try {
                    pst.setString(1,  fit(codigo, 50));
                    pst.setString(2,  fit(nome, 250));
                    pst.setString(3,  fit(barraRef[0], 15));
                    pst.setString(4,  fit(barraRef[1], 50));
                    pst.setString(5,  ncm.length() >= 2 ? ncm.substring(0, 2) : "");
                    pst.setDouble(6,  numBR(rs, "PRECO_CUSTO"));
                    pst.setDouble(7,  numBR(rs, "PRECO_VENDA"));
                    pst.setDouble(8,  numBR(rs, "PRECO_VENDA_B"));
                    pst.setDouble(9,  numBR(rs, "PRECO_VENDA_P"));
                    pst.setDouble(10, numBR(rs, "PRECO_VENDA_M"));
                    pst.setDouble(11, numBR(rs, "ESTOQUE"));
                    pst.setDouble(12, numBR(rs, "ESTOQUE_MINIMO"));
                    pst.setDouble(13, numBR(rs, "ESTOQUE_MAXIMO"));
                    pst.setDouble(14, numBR(rs, "COMISSAO"));
                    pst.setString(15, fit(DcUtil.txt(rs.getString("OBSERVACAO")), 250));
                    pst.setString(16, fit(DcUtil.txt(rs.getString("LOCALIZACAO_ESTOQUE")), 80));
                    pst.setString(17, cadastro != null ? cadastro + " 00:00:00" : agora);
                    pst.setString(18, DcUtil.ativo(rs.getString("ATIVO")));
                    pst.setString(19, fit(DcUtil.txt(rs.getString("CODIGO_ANP")), 10));
                    pst.setString(20, fit(DcUtil.txt(rs.getString("DESCRICAO_ANP")), 100));
                    pst.setDouble(21, numBR(rs, "DERIVADO_GLP"));
                    pst.setDouble(22, numBR(rs, "GLGNN"));
                    pst.setDouble(23, numBR(rs, "GLGNI"));
                    pst.setDouble(24, numBR(rs, "VALOR_PARTIDA_GLP"));
                    setIntOrNull(pst, 25, ncm.isEmpty()  ? null : mNcm.get(ncm));
                    setIntOrNull(pst, 26, cest.isEmpty() ? null : mCest.get(cest));
                    setIntOrNull(pst, 27, idCst);
                    pst.setInt(28, CFOP_PADRAO);
                    setIntOrNull(pst, 29, mCat.get(Integer.valueOf(rs.getInt("ID_GRUPO"))));
                    setIntOrNull(pst, 30, mForn.get(Integer.valueOf(rs.getInt("ID_FORNECEDOR"))));
                    setIntOrNull(pst, 31, mUnid.get(DcUtil.txt(rs.getString("UNIDADE")).toUpperCase()));
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[DcProdutoStep] " + nome + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto " + nome + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo ITENS: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /**
     * SCRIPT: código de barras com mais de 14 caracteres não é EAN e vai para a referência; e
     * referência igual ao próprio código não é referência ({@code update ... set referencia_id
     * = '' where referencia_id = codigo}).
     *
     * @return {@code {codigo_barras, referencia}}
     */
    static String[] resolverBarras(String codigoBarras, String referencia, String codigo) {
        String b = DcUtil.txt(codigoBarras);
        String r = DcUtil.txt(referencia);
        if (r.equals(DcUtil.txt(codigo))) r = "";
        if (b.length() > EAN_TAMANHO_MAX) return new String[]{ "", b };
        return new String[]{ b, r };
    }

    /** O CST padrão do regime: CSOSN 102 no SIMPLES, CST 00 no NORMAL. */
    private Integer cstPadrao(Connection my, boolean simples) throws MigracaoException {
        String tabela = simples ? "B" : "A";
        String codigo = simples ? "102" : "00";
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, codigotributario, tabela FROM lc_sistemas.cst");
            while (rs.next()) {
                if (!tabela.equalsIgnoreCase(DcUtil.txt(rs.getString(3)))) continue;
                if (codigo.equals(DcUtil.txt(rs.getString(2)))) return Integer.valueOf(rs.getInt(1));
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo cst: " + e.getMessage(), e);
        } finally { close(rs); close(st); }
        LOG.warning("[DcProdutoStep] CST " + codigo + " (tabela " + tabela + ") nao existe no destino.");
        return null;
    }

    private static Object mapa(MigracaoContext ctx, String chave) {
        Object o = ctx.get(chave);
        return o instanceof Map ? o : new HashMap<Object, Integer>();
    }

    private static void setIntOrNull(PreparedStatement pst, int idx, Integer v) throws SQLException {
        if (v != null) pst.setInt(idx, v.intValue()); else pst.setNull(idx, Types.INTEGER);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto", "rollback produto");
    }
}

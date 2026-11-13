package br.com.lcsistemas.syspdv.lcdashboard.step;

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
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * LC DASHBOARD {@code produto} (+ {@code saldoproduto}) → {@code lc_sistemas.produto}.
 *
 * <p><b>O estoque NÃO vem do produto.</b> A coluna {@code produto.estoque} existe, mas chega
 * <b>zerada nas 645 linhas</b> da base de referência {@code db_23012} (medido em 13/11/2026).
 * O saldo mora em {@code saldoproduto}, uma linha por produto e por empresa — 625 linhas,
 * somando <b>6.498 unidades</b>. O script do setor reconhece isso e faz exatamente a mesma
 * coisa: {@code update produto set estoque = 0} e depois puxa do saldo. Ler
 * {@code produto.estoque} entregaria a loja inteira com estoque zero e nenhum erro no log.
 *
 * <p><b>Por que SOMA o saldo.</b> O {@code saldoproduto} é por empresa. O script do setor usa
 * um {@code JOIN} direto, que com mais de uma empresa pegaria uma linha qualquer; aqui soma,
 * que é a regra do destino — a migração entrega UMA empresa. Na base de referência há uma só,
 * então os dois caminhos dão o mesmo número; a diferença aparece no cliente com filial.
 *
 * <p><b>Tributação pelo regime, não por default.</b> A origem não tem CST, CSOSN, NCM nem CEST
 * — nenhuma coluna fiscal. Deixar {@code id_cst} nulo faria o {@code AjusteGeralStep} preencher
 * 15, que é CSOSN <b>102</b> (tabela B, Simples Nacional): certo para o cliente no Simples e
 * errado para o cliente no regime Normal, que receberia um CSOSN do Simples. Por isso o step
 * resolve pelo regime que o portal mandou, como manda o contrato, seção 5.
 *
 * <p>Categoria, subcategoria e fabricante entram pelos mapas publicados pelos steps de
 * cadastro. Sem correspondência o campo fica <b>nulo</b>, e o {@code AjusteGeralStep} põe o
 * padrão 1 do LC no fim — que é o destino certo nesta base, onde os três cadastros só têm a
 * linha 'PADRAO'.
 */
public class LdProdutoStep extends StepBase {

    /** CFOP de venda comum. É o id em {@code lc_sistemas.cfop}, não o código fiscal. */
    private static final int ID_CFOP_VENDA = 289;

    /** O que o LC usa quando o produto não diz nada: CSOSN 102 no Simples, CST 00 no Normal. */
    private static final String CSOSN_SIMPLES = "102";
    private static final String CST_NORMAL    = "00";

    @Override public String getNome() { return "ProdutoStep"; }

    @Override
    @SuppressWarnings("unchecked")
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem  = ctx.getOrigemConn();
        Connection destino = ctx.getDestinoConn();

        boolean simples = !"NORMAL".equalsIgnoreCase(ctx.getConfig().getRegimeTributario());

        Map<Integer, Integer> mCat = mapa(ctx, LdCategoriaStep.CHAVE_MAPA);
        Map<Integer, Integer> mSub = mapa(ctx, LdSubcategoriaStep.CHAVE_MAPA);
        Map<Integer, Integer> mFab = mapa(ctx, LdFabricanteStep.CHAVE_MAPA);

        Integer idCst  = resolverCst(destino, simples);
        Set<Integer> unidadesDoLc = carregarUnidades(destino);
        Map<Integer, Double> saldo = carregarSaldo(origem);

        LOG.info("[LcDashboard] regime=" + (simples ? "SIMPLES" : "NORMAL")
            + "; id_cst=" + idCst + "; saldo lido para " + saldo.size() + " produto(s).");

        exec(destino, "DELETE FROM lc_sistemas.produto");
        execIgnore(destino, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = 100000",
                   "reset AI produto");

        int ins = 0, ign = 0, err = 0, semUnidade = 0, semSaldo = 0;
        PreparedStatement pst = null;
        Statement st = null; ResultSet rs = null;
        try {
            pst = destino.prepareStatement(SQL_INSERT);
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT id, codigo, referencia, codigo_barras, nome, descricao, "
                + "id_categoria, id_fabricante, id_unidade, id_subcategoria, "
                + "preco_compra, valor_compra, preco_custo, preco_venda, margem_lucro, "
                + "preco_venda2, margem_lucro2, preco_venda3, margem_lucro3, "
                + "preco_venda4, margem_lucro4, estoque_minimo, estoque_max, ativo "
                + "FROM produto");

            while (rs.next()) {
                int codigoOrigem = rs.getInt("id");
                String nome = rs.getString("nome");
                if (nome == null || nome.trim().isEmpty()) { ign++; continue; }

                try {
                    pst.setString(1, fit(rs.getString("codigo"), 50));
                    pst.setString(2, fit(rs.getString("referencia"), 50));
                    pst.setString(3, fit(rs.getString("codigo_barras"), 15));
                    pst.setString(4, fit(nome.trim(), 250));
                    pst.setString(5, fit(rs.getString("descricao"), 250));

                    setIntOrNull(pst, 6, mCat.get(Integer.valueOf(rs.getInt("id_categoria"))));
                    setIntOrNull(pst, 7, mFab.get(Integer.valueOf(rs.getInt("id_fabricante"))));

                    // id_unidade chega como id numérico e NÃO há tabela `unidade` na origem
                    // para traduzir. O script do setor insere o número cru; na base de
                    // referência todos são 1, e 1 é UN no LC, então funciona — por acaso.
                    // Aqui o id só passa se existir mesmo na `unidade` do LC; senão fica nulo
                    // e o ajuste geral põe 1 (UN). A contagem sai no log para o operador saber.
                    Integer uni = Integer.valueOf(rs.getInt("id_unidade"));
                    if (rs.wasNull() || !unidadesDoLc.contains(uni)) { uni = null; semUnidade++; }
                    setIntOrNull(pst, 8, uni);

                    setIntOrNull(pst, 9, mSub.get(Integer.valueOf(rs.getInt("id_subcategoria"))));

                    pst.setDouble(10, rs.getDouble("preco_compra"));
                    pst.setDouble(11, rs.getDouble("valor_compra"));
                    pst.setDouble(12, rs.getDouble("preco_custo"));
                    pst.setDouble(13, rs.getDouble("preco_venda"));
                    pst.setDouble(14, rs.getDouble("margem_lucro"));
                    pst.setDouble(15, rs.getDouble("preco_venda2"));
                    pst.setDouble(16, rs.getDouble("margem_lucro2"));
                    pst.setDouble(17, rs.getDouble("preco_venda3"));
                    pst.setDouble(18, rs.getDouble("margem_lucro3"));
                    pst.setDouble(19, rs.getDouble("preco_venda4"));
                    pst.setDouble(20, rs.getDouble("margem_lucro4"));

                    Double s = saldo.get(Integer.valueOf(codigoOrigem));
                    if (s == null) semSaldo++;
                    pst.setDouble(21, s == null ? 0.0 : s.doubleValue());

                    pst.setDouble(22, rs.getDouble("estoque_minimo"));
                    pst.setDouble(23, rs.getDouble("estoque_max"));

                    String ativo = rs.getString("ativo");
                    pst.setString(24, (ativo == null || ativo.trim().isEmpty()) ? "1" : fit(ativo.trim(), 1));

                    setIntOrNull(pst, 25, idCst);
                    pst.setInt(26, ID_CFOP_VENDA);

                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    err++;
                    guardarAmostraErro(ctx, "produto id=" + codigoOrigem + " → " + e.getMessage());
                }
                if ((ins + err) % 500 == 0) {
                    try { destino.commit(); } catch (SQLException ignored) { /* segue */ }
                }
            }
            destino.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo produto: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        if (semSaldo > 0) {
            LOG.info("[LcDashboard] " + semSaldo + " produto(s) sem linha em saldoproduto — estoque 0.");
        }
        if (semUnidade > 0) {
            LOG.warning("[LcDashboard] " + semUnidade + " produto(s) com id_unidade que não existe "
                + "na unidade do LC — ficam com UN pelo ajuste geral.");
        }

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /**
     * O INSERT do produto. Constante para o teste poder executá-lo contra o
     * {@code banco_novo.sql} de verdade: o compilador não lê SQL em String, e coluna inexistente
     * ou {@code ?} a mais só estoura na casa do cliente (contrato, seção 8).
     */
    public static final String SQL_INSERT =
        "INSERT INTO lc_sistemas.produto("
        + "codigo, referencia, codigo_barras, nome, descricao, "
        + "id_categoria, id_fabricante, id_unidade, id_subcategoria, "
        + "preco_compra, valor_compra, preco_custo, preco_venda, margem_lucro, "
        + "preco_venda2, margem_lucro2, preco_venda3, margem_lucro3, "
        + "preco_venda4, margem_lucro4, estoque, estoque_minimo, estoque_max, ativo, "
        + "id_cst, id_cfop, id_empresa) "
        + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,1)";

    /** Saldo por produto, SOMADO entre as empresas da origem. */
    private Map<Integer, Double> carregarSaldo(Connection origem) throws MigracaoException {
        Map<Integer, Double> out = new HashMap<Integer, Double>();
        Statement st = null; ResultSet rs = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery("SELECT id_produto, SUM(saldo) AS total FROM saldoproduto GROUP BY id_produto");
            while (rs.next()) out.put(Integer.valueOf(rs.getInt("id_produto")),
                                      Double.valueOf(rs.getDouble("total")));
        } catch (SQLException e) {
            throw new MigracaoException(getNome(),
                "Erro lendo saldoproduto (é de onde vem TODO o estoque): " + e.getMessage(), e);
        } finally { close(rs); close(st); }
        return out;
    }

    /** Os ids que a tabela `unidade` do LC realmente tem. */
    private Set<Integer> carregarUnidades(Connection destino) throws MigracaoException {
        Set<Integer> out = new HashSet<Integer>();
        Statement st = null; ResultSet rs = null;
        try {
            st = destino.createStatement();
            rs = st.executeQuery("SELECT id FROM lc_sistemas.unidade");
            while (rs.next()) out.add(Integer.valueOf(rs.getInt(1)));
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo unidade: " + e.getMessage(), e);
        } finally { close(rs); close(st); }
        return out;
    }

    /** O id do CST/CSOSN que o regime do portal manda: tabela 'B' no Simples, 'A' no Normal. */
    private Integer resolverCst(Connection destino, boolean simples) throws MigracaoException {
        String tabela = simples ? "B" : "A";
        String codigo = simples ? CSOSN_SIMPLES : CST_NORMAL;
        Statement st = null; ResultSet rs = null;
        try {
            st = destino.createStatement();
            rs = st.executeQuery("SELECT id, codigotributario, tabela FROM lc_sistemas.cst");
            while (rs.next()) {
                String cod = rs.getString("codigotributario");
                String tab = rs.getString("tabela");
                if (cod != null && tab != null
                        && codigo.equals(cod.trim()) && tabela.equalsIgnoreCase(tab.trim())) {
                    return Integer.valueOf(rs.getInt("id"));
                }
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo cst: " + e.getMessage(), e);
        } finally { close(rs); close(st); }
        LOG.warning("[LcDashboard] CST " + codigo + " da tabela " + tabela
            + " não existe no destino — produto sai sem tributação e o ajuste geral decide.");
        return null;
    }

    @SuppressWarnings("unchecked")
    private static Map<Integer, Integer> mapa(MigracaoContext ctx, String chave) {
        Object o = ctx.get(chave);
        return (o instanceof Map) ? (Map<Integer, Integer>) o : new HashMap<Integer, Integer>();
    }

    private static void setIntOrNull(PreparedStatement pst, int idx, Integer v) throws SQLException {
        if (v == null) pst.setNull(idx, Types.INTEGER); else pst.setInt(idx, v.intValue());
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto", "rollback ProdutoStep");
    }
}

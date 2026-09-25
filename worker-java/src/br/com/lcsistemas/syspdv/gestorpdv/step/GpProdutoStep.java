package br.com.lcsistemas.syspdv.gestorpdv.step;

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
 * GESTOR PDV ({@code produtos}) &rarr; {@code lc_sistemas.produto}.
 *
 * <p>Cadastro enxuto: nome, código, código de barras, preço, custo, estoque, estoque mínimo,
 * unidade, categoria e descrição. O primeiro produto do LC nasce em 100000, como nos demais.
 *
 * <p><b>Tributação.</b> A origem <b>não tem</b> CST, NCM nem CEST — é um PDV de loja de roupa,
 * sem nota fiscal. Então o produto sai com o CST padrão do regime escolhido na tela (CSOSN 102
 * no Simples, CST 00 no Normal) e CFOP 289; é o mínimo para o produto abrir no LC, e é o que o
 * suporte ajusta depois pelo grupo de tributação.
 *
 * <p><b>Peso.</b> {@code vendido_por_peso} liga {@code pode_balanca} e {@code pode_fracionado};
 * na base de referência está desligado nos 220 produtos.
 */
public class GpProdutoStep extends StepBase {

    private static final int AUTO_INCREMENT_INICIAL = 100000;
    private static final int CFOP_PADRAO = 289;

    /** Sem CST na origem: o padrão de cada regime. */
    private static final String CSOSN_PADRAO = "102";
    private static final String CST_PADRAO   = "00";

    @Override public String getNome() { return "ProdutoStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection sq = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = " + AUTO_INCREMENT_INICIAL,
                   "reset AI produto");

        boolean simples = !"NORMAL".equalsIgnoreCase(ctx.getConfig().getRegimeTributario());
        Integer idCst = carregarCstPadrao(my, simples);
        Map<String, Integer> mapaCat  = mapaTexto(ctx, GpCategoriaStep.CHAVE_MAPA);
        Map<String, Integer> mapaUnid = mapaTexto(ctx, GpUnidadeStep.CHAVE_MAPA);

        LOG.info("[GpProdutoStep] regime=" + (simples ? "SIMPLES" : "NORMAL")
            + " | id_cst padrao=" + idCst);

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = sq.createStatement();
            rs = st.executeQuery(
                "SELECT nome, codigo, barcode, preco, preco_custo, estoque, estoque_minimo, "
                + "unidade, categoria, descricao, vendido_por_peso, created_at FROM produtos");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.produto(nome, codigo, codigo_barras, preco_venda, "
                + "preco_custo, estoque, estoque_minimo, descricao, pode_balanca, "
                + "pode_fracionado, pode_desconto, ativo, datahora_cadastro, id_categoria, "
                + "id_unidade, id_cst, id_cfop, id_empresa) "
                + "VALUES (?,?,?,?,?, ?,?,?,?,?, 'S', '1', ?,?,?, ?, " + CFOP_PADRAO + ", "
                + ID_EMPRESA + ")");

            while (rs.next()) {
                String nome = GpUtil.txt(rs.getString("nome"));
                if (nome.isEmpty()) { ign++; continue; }

                boolean porPeso = "1".equals(GpUtil.txt(rs.getString("vendido_por_peso")));
                Integer idCat  = mapaCat.get(GpUtil.txt(rs.getString("categoria")).toUpperCase());
                Integer idUnid = mapaUnid.get(GpUtil.txt(rs.getString("unidade")).toUpperCase());

                try {
                    pst.setString(1, fit(nome, 250));
                    pst.setString(2, fit(GpUtil.txt(rs.getString("codigo")), 50));
                    pst.setString(3, fit(barras(rs.getString("barcode")), 15));
                    pst.setDouble(4, numBR(rs, "preco"));
                    pst.setDouble(5, numBR(rs, "preco_custo"));
                    pst.setDouble(6, numBR(rs, "estoque"));
                    pst.setDouble(7, numBR(rs, "estoque_minimo"));
                    pst.setString(8, fit(GpUtil.txt(rs.getString("descricao")), 250));
                    pst.setString(9,  porPeso ? "S" : "N");
                    pst.setString(10, porPeso ? "S" : "N");
                    pst.setString(11, GpUtil.dataHora(rs, "created_at"));
                    setIntOrNull(pst, 12, idCat);
                    setIntOrNull(pst, 13, idUnid);
                    setIntOrNull(pst, 14, idCst);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[GpProdutoStep] " + nome + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto " + nome + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo produtos: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /**
     * Código de barras só quando é número de verdade.
     *
     * <p>O campo é livre no app e o operador digita o que quiser: no banco de referência há
     * {@code ~}, {@code RF00033782} e até uma URL colada. Isso não é EAN e não pode ir para a
     * coluna de código de barras — vira vazio.
     */
    static String barras(String raw) {
        String v = GpUtil.txt(raw);
        return v.matches("[0-9]{6,14}") ? v : "";
    }

    /** O CST/CSOSN padrão do regime — a origem não guarda tributação nenhuma. */
    private Integer carregarCstPadrao(Connection my, boolean simples) throws MigracaoException {
        String tabela = simples ? "B" : "A";
        String alvo   = simples ? CSOSN_PADRAO : CST_PADRAO;
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, codigotributario, tabela FROM lc_sistemas.cst");
            while (rs.next()) {
                String cod = rs.getString(2);
                if (cod != null && alvo.equals(cod.trim()) && tabela.equals(rs.getString(3))) {
                    return Integer.valueOf(rs.getInt(1));
                }
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo lc_sistemas.cst: " + e.getMessage(), e);
        } finally { close(rs); close(st); }
        LOG.warning("[GpProdutoStep] CST " + alvo + " (tabela " + tabela + ") nao encontrado.");
        return null;
    }

    @SuppressWarnings("unchecked")
    static Map<String, Integer> mapaTexto(MigracaoContext ctx, String chave) {
        Object o = ctx.get(chave);
        return o instanceof Map ? (Map<String, Integer>) o : new HashMap<String, Integer>();
    }

    private static void setIntOrNull(PreparedStatement pst, int idx, Integer v) throws SQLException {
        if (v != null) pst.setInt(idx, v.intValue()); else pst.setNull(idx, Types.INTEGER);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto", "rollback produto");
    }
}

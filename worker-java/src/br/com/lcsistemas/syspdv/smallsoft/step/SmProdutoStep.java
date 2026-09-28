package br.com.lcsistemas.syspdv.smallsoft.step;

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
 * SMALLSOFT ({@code ESTOQUE}) &rarr; {@code lc_sistemas.produto}.
 *
 * <p>Uma tabela só: cadastro, preço e saldo no mesmo lugar. {@code auto_increment = 100000};
 * entra quem tem {@code DESCRICAO} (o {@code NOME} da origem é a categoria).
 *
 * <p><b>Código de barras.</b> É a {@code REFERENCIA} — menos quando o campo traz a palavra
 * "GTIN", que é anotação do operador e não código (5 casos no banco de referência).
 *
 * <p><b>Preço promocional.</b> {@code OFFPROMO} só vale como segundo preço quando é DIFERENTE
 * do preço normal: em 1.587 dos 1.615 produtos os dois são iguais, e copiar isso encheria o LC
 * de promoção que não existe.
 *
 * <p><b>Custo.</b> A origem grava {@code -922337203685477.5808} (o mínimo do Currency do
 * Delphi) quando o custo nunca foi informado — vira zero.
 *
 * <p><b>Tributação.</b> O produto traz as duas colunas: {@code CST} (regime normal) e
 * {@code CSOSN} (Simples). No Simples, CSOSN fora da tabela ou vazio cai em 102; no Normal, o
 * CST entra com dois dígitos (a origem grava {@code "0 "}) e o que não existir cai em 00. CFOP
 * de ST para 60/500.
 *
 * <p>O fornecedor do produto é o <b>nome</b> ({@code ESTOQUE.FORNECEDOR}), não um código — 1.126
 * dos 1.615 casam com o cadastro.
 */
public class SmProdutoStep extends StepBase {

    private static final int AUTO_INCREMENT_INICIAL = 100000;
    private static final int CFOP_ST     = 355;
    private static final int CFOP_PADRAO = 289;

    @Override public String getNome() { return "ProdutoStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = " + AUTO_INCREMENT_INICIAL,
                   "reset AI produto");

        boolean simples = !"NORMAL".equalsIgnoreCase(ctx.getConfig().getRegimeTributario());
        Map<String, Integer> mapaCst = carregarCst(my, simples ? "B" : "A");

        Map<String, Integer> mapaNcm  = ctx.getMapaNcm();
        Map<String, Integer> mapaCest = ctx.getMapaCest();
        Map<String, Integer> mapaUnid = mapaTexto(ctx, SmUnidadeStep.CHAVE_MAPA);
        Map<String, Integer> mapaCat  = mapaTexto(ctx, SmCategoriaStep.CHAVE_MAPA);
        Map<String, Integer> mapaForn = mapaTexto(ctx, SmFornecedorStep.CHAVE_MAPA_NOME);

        LOG.info("[SmProdutoStep] regime=" + (simples ? "SIMPLES" : "NORMAL"));

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT CODIGO, REFERENCIA, DESCRICAO, NOME, FORNECEDOR, MEDIDA, PRECO, OFFPROMO, "
                + "CUSTOCOMPR, CUSTOMEDIO, QTD_ATUAL, QTD_MINIM, LOCAL, CF, CEST, CST, CSOSN "
                + "FROM ESTOQUE");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.produto(codigo, codigo_barras, nome, preco_venda, "
                + "preco_venda2, custo_medio, preco_custo, estoque, estoque_minimo, local, "
                + "id_ncm, id_cest, id_cst, id_cfop, id_unidade, id_categoria, id_fornecedor, "
                + "id_empresa) VALUES (?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?, "
                + ID_EMPRESA + ")");

            while (rs.next()) {
                String nome = SmUtil.txt(rs.getString("DESCRICAO"));
                if (nome.isEmpty()) { ign++; continue; }

                String ncm  = SmUtil.ncm(rs.getString("CF"));
                String cest = SmUtil.cest(rs.getString("CEST"));

                double preco  = numBR(rs, "PRECO");
                double promo  = numBR(rs, "OFFPROMO");
                int[] cstCfop = simples ? resolverSimples(SmUtil.txt(rs.getString("CSOSN")), mapaCst)
                                        : resolverNormal(SmUtil.txt(rs.getString("CST")), mapaCst);

                try {
                    pst.setString(1, fit(SmUtil.txt(rs.getString("CODIGO")), 50));
                    pst.setString(2, fit(codigoBarras(rs.getString("REFERENCIA")), 15));
                    pst.setString(3, fit(nome, 250));
                    pst.setDouble(4, preco);
                    pst.setDouble(5, promo == preco ? 0.0 : promo);
                    pst.setDouble(6, SmUtil.custo(numBR(rs, "CUSTOCOMPR")));
                    pst.setDouble(7, SmUtil.custo(numBR(rs, "CUSTOMEDIO")));
                    pst.setDouble(8, numBR(rs, "QTD_ATUAL"));
                    pst.setDouble(9, numBR(rs, "QTD_MINIM"));
                    pst.setString(10, fit(SmUtil.txt(rs.getString("LOCAL")), 30));
                    setIntOrNull(pst, 11, ncm.isEmpty()  ? null : mapaNcm.get(ncm));
                    setIntOrNull(pst, 12, cest.isEmpty() ? null : mapaCest.get(cest));
                    setIntOrNull(pst, 13, cstCfop[0] > 0 ? Integer.valueOf(cstCfop[0]) : null);
                    pst.setInt(14, cstCfop[1]);
                    setIntOrNull(pst, 15, mapaUnid.get(SmUtil.txt(rs.getString("MEDIDA")).toUpperCase()));
                    setIntOrNull(pst, 16, mapaCat.get(SmUtil.txt(rs.getString("NOME")).toUpperCase()));
                    setIntOrNull(pst, 17, mapaForn.get(SmUtil.txt(rs.getString("FORNECEDOR")).toUpperCase()));
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[SmProdutoStep] " + nome + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto " + nome + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo ESTOQUE: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** SCRIPT: {@code if(referencia like '%gtin%','',referencia)}. */
    static String codigoBarras(String referencia) {
        String v = SmUtil.txt(referencia);
        return v.toUpperCase().contains("GTIN") ? "" : v;
    }

    /** SIMPLES (tabela 'B'): CSOSN vazio ou fora da tabela cai em 102. */
    static int[] resolverSimples(String csosn, Map<String, Integer> mapaCstB) {
        String alvo = SmUtil.txt(csosn).replaceAll("[^0-9]", "");
        if (alvo.isEmpty() || !mapaCstB.containsKey(alvo)) alvo = "102";
        Integer id = mapaCstB.get(alvo);
        return new int[]{ id != null ? id.intValue() : -1, cfop(alvo) };
    }

    /** NORMAL (tabela 'A'): CST com dois dígitos; fora da tabela cai em 00. */
    static int[] resolverNormal(String cst, Map<String, Integer> mapaCstA) {
        String alvo = SmUtil.cst2(cst);
        if (!mapaCstA.containsKey(alvo)) alvo = "00";
        Integer id = mapaCstA.get(alvo);
        return new int[]{ id != null ? id.intValue() : -1, cfop(alvo) };
    }

    private static int cfop(String alvo) {
        return ("500".equals(alvo) || "60".equals(alvo)) ? CFOP_ST : CFOP_PADRAO;
    }

    private Map<String, Integer> carregarCst(Connection my, String tabela) throws MigracaoException {
        Map<String, Integer> mapa = new HashMap<String, Integer>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, codigotributario, tabela FROM lc_sistemas.cst");
            while (rs.next()) {
                String cod = rs.getString(2);
                if (cod == null || !tabela.equals(rs.getString(3))) continue;
                mapa.put(cod.trim(), Integer.valueOf(rs.getInt(1)));
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo lc_sistemas.cst: " + e.getMessage(), e);
        } finally { close(rs); close(st); }
        return mapa;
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

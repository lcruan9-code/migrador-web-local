package br.com.lcsistemas.syspdv.plana.step;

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
 * PLANA ({@code ITEM} ⋈ {@code ESTOQUE} ⋈ {@code TRIBUTACAO}) &rarr; {@code lc_sistemas.produto}.
 *
 * <p>SCRIPT: {@code auto_increment = 100000}, {@code where length(trim(descricao))>=1}, e a
 * correção dos preços absurdos ({@code prcprazo > 1.000.000 → 0}).
 *
 * <p><b>Tributação.</b> O item aponta para {@code TRIBUTACAO} por {@code ITE_TRIBUTACAO}, e de lá
 * sai o {@code TRI_CSTUFPJ}, que o script converte numa cascata para CSOSN: 0→102, 10→201,
 * 20→102, 40→300, 60→500, código de 4 dígitos→os 3 últimos. No banco de referência são 4 grupos
 * (000, 010 e 0400). A cascata vale no SIMPLES (CST tabela 'B'); no NORMAL o CST vem da tabela
 * 'A' pelo mesmo número.
 *
 * <p><b>Estoque.</b> Vem de {@code ESTOQUE} da loja escolhida (1 por padrão). No banco de
 * referência <b>nenhuma das 10.543 linhas tem saldo positivo</b> — o ajuste final zera os
 * negativos, e o LC recebe tudo zerado.
 */
public class PlanaProdutoStep extends StepBase {

    private static final int AUTO_INCREMENT_INICIAL = 100000;
    private static final int CFOP_ST     = 355;
    private static final int CFOP_PADRAO = 289;
    /** SCRIPT: acima disso o preço é erro de digitação, não preço. */
    private static final double PRECO_ABSURDO = 1000000.0;
    /** A loja do estoque, como no script. */
    private static final int LOJA = 1;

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
        Map<String, Integer> mapaCst = carregarCst(my, simples ? "B" : "A");
        Map<String, String> cstDaTributacao = carregarTributacao(fb);
        Map<Integer, Double> estoque = carregarEstoque(fb);

        Map<String, Integer> mapaNcm  = ctx.getMapaNcm();
        Map<String, Integer> mapaCest = ctx.getMapaCest();
        Map<String, Integer> mapaUni  = mapaTexto(ctx, PlanaUtil.MAPA_UNIDADE);
        Map<String, Integer> mapaCat  = mapaTexto(ctx, PlanaUtil.MAPA_CATEGORIA);
        Map<String, Integer> mapaForn = mapaTexto(ctx, PlanaUtil.MAPA_FORNECEDOR);

        LOG.info("[PlanaProdutoStep] regime=" + (simples ? "SIMPLES" : "NORMAL")
            + " | " + cstDaTributacao.size() + " grupo(s) de tributacao | "
            + estoque.size() + " saldo(s) da loja " + LOJA);

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT CODIGO, CODBARRA, DESCRICAO, REFERENCIA, UM, PESO_LIQ, PESO, ESTMIN, "
                + "PRCCOMPRA, PRCCUSTO, PRCVISTA, PRCPRAZO, PRCPRAZO2, PRCPRAZO3, GRUPO, "
                + "FORNECEDOR, ITEM_CF, ITE_PRCMEDIO, ITE_DESCRICAONF, ITE_PECASERV, ITE_LOTE, "
                + "ITE_BALANCA, ITE_DATAINC, ITE_LOCAL, ITE_TRIBUTACAO, ITE_CEST FROM ITEM");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.produto(codigo, codigo_barras, nome, referencia, "
                + "peso_liquido, peso_bruto, estoque_minimo, preco_compra, preco_custo, "
                + "preco_venda, preco_venda2, preco_venda3, preco_venda4, trib_genero, "
                + "custo_medio, descricao, tipo_produto, pode_lote, pode_balanca, "
                + "datahora_cadastro, local, estoque, id_unidade, id_categoria, id_fornecedor, "
                + "id_ncm, id_cest, id_cst, id_cfop, id_empresa) "
                + "VALUES (?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?,?,?, "
                + ID_EMPRESA + ")");

            while (rs.next()) {
                String nome = PlanaUtil.txt(rs, "DESCRICAO");
                if (nome.isEmpty()) { ign++; continue; }

                String codigo = PlanaUtil.txt(rs, "CODIGO");
                String ncm = PlanaNcmStep.norm(PlanaUtil.txt(rs, "ITEM_CF"));
                String cest = PlanaCestStep.norm(PlanaUtil.txt(rs, "ITE_CEST"));

                Integer idUni  = mapaUni.get(PlanaUtil.upper(rs, "UM"));
                Integer idCat  = mapaCat.get(PlanaUtil.txt(rs, "GRUPO"));
                Integer idForn = mapaForn.get(PlanaUtil.txt(rs, "FORNECEDOR"));
                Integer idNcm  = ncm.isEmpty() ? null : mapaNcm.get(ncm);
                Integer idCest = cest.isEmpty() ? null : mapaCest.get(cest);

                String csosn = cstDaTributacao.get(PlanaUtil.txt(rs, "ITE_TRIBUTACAO"));
                int[] cstCfop = resolver(csosn, mapaCst, simples);

                boolean servico = "S".equalsIgnoreCase(PlanaUtil.txt(rs, "ITE_PECASERV"));
                boolean balanca = "SIM".equalsIgnoreCase(PlanaUtil.txt(rs, "ITE_BALANCA"));
                Integer cod = toIntOrNull(codigo);
                Double saldo = cod == null ? null : estoque.get(cod);

                try {
                    pst.setString(1,  fit(codigo, 50));
                    pst.setString(2,  fit(PlanaUtil.digitos(PlanaUtil.txt(rs, "CODBARRA")), 15));
                    pst.setString(3,  fit(nome, 250));
                    pst.setString(4,  fit(PlanaUtil.txt(rs, "REFERENCIA"), 50));
                    pst.setDouble(5,  PlanaUtil.clamp(rs.getDouble("PESO_LIQ")));
                    pst.setDouble(6,  PlanaUtil.clamp(rs.getDouble("PESO")));
                    pst.setDouble(7,  PlanaUtil.clamp(rs.getDouble("ESTMIN")));
                    pst.setDouble(8,  PlanaUtil.clamp(rs.getDouble("PRCCOMPRA")));
                    pst.setDouble(9,  PlanaUtil.clamp(rs.getDouble("PRCCUSTO")));
                    pst.setDouble(10, PlanaUtil.clamp(rs.getDouble("PRCVISTA")));
                    pst.setDouble(11, preco(rs.getDouble("PRCPRAZO")));
                    pst.setDouble(12, preco(rs.getDouble("PRCPRAZO2")));
                    pst.setDouble(13, preco(rs.getDouble("PRCPRAZO3")));
                    pst.setString(14, ncm.isEmpty() ? "" : ncm.substring(0, 2));   // trib_genero
                    pst.setDouble(15, PlanaUtil.clamp(rs.getDouble("ITE_PRCMEDIO")));
                    pst.setString(16, fit(PlanaUtil.txt(rs, "ITE_DESCRICAONF"), 250));
                    pst.setString(17, servico ? "SERVICO" : "PRODUTO");
                    pst.setString(18, fit(PlanaUtil.txt(rs, "ITE_LOTE"), 1));
                    pst.setString(19, balanca ? "S" : "N");
                    pst.setString(20, PlanaUtil.data(rs, "ITE_DATAINC"));
                    pst.setString(21, fit(PlanaUtil.txt(rs, "ITE_LOCAL"), 30));
                    pst.setDouble(22, saldo == null ? 0.0 : PlanaUtil.clamp(saldo.doubleValue()));
                    setIntOrNull(pst, 23, idUni);
                    setIntOrNull(pst, 24, idCat);
                    setIntOrNull(pst, 25, idForn);
                    setIntOrNull(pst, 26, idNcm);
                    setIntOrNull(pst, 27, idCest);
                    setIntOrNull(pst, 28, cstCfop[0] > 0 ? Integer.valueOf(cstCfop[0]) : null);
                    pst.setInt(29, cstCfop[1]);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[PlanaProdutoStep] " + nome + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto " + nome + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo ITEM: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** SCRIPT: preço acima de um milhão é erro de digitação e vira zero. */
    static double preco(double v) {
        double d = PlanaUtil.clamp(v);
        return d > PRECO_ABSURDO ? 0.0 : d;
    }

    /**
     * A cascata do script: {@code TRI_CSTUFPJ} da tabela TRIBUTACAO &rarr; CSOSN.
     *
     * <p>0 → 102, 10 → 201, 20 → 102, 40 → 300, 60 → 500; código de 4 dígitos entra pelos três
     * últimos ({@code 0400 → 400}); sem tributação, 102.
     */
    static String csosnDoCst(String triCst) {
        String v = triCst == null ? "" : triCst.trim();
        if (v.isEmpty()) return "102";
        if (v.length() == 4) v = v.substring(1);
        String so = v.replaceAll("[^0-9]", "");
        int i = 0;
        while (i < so.length() - 1 && so.charAt(i) == '0') i++;
        String n = so.substring(i);
        if ("0".equals(n) || n.isEmpty()) return "102";
        if ("10".equals(n)) return "201";
        if ("20".equals(n)) return "102";
        if ("40".equals(n)) return "300";
        if ("60".equals(n)) return "500";
        return n;
    }

    /** O par {id_cst, id_cfop} para o regime escolhido. */
    static int[] resolver(String csosn, Map<String, Integer> mapaCst, boolean simples) {
        String alvo = csosnDoCst(csosn);
        if (!simples) {
            // Tabela 'A': o CSOSN não existe lá; 500 é a ST (CST 60) e o resto cai em 00.
            alvo = "500".equals(alvo) ? "60" : "00";
        }
        if (!mapaCst.containsKey(alvo)) alvo = simples ? "102" : "00";
        Integer id = mapaCst.get(alvo);
        boolean st = "500".equals(alvo) || "60".equals(alvo) || "201".equals(alvo);
        return new int[]{ id != null ? id.intValue() : -1, st ? CFOP_ST : CFOP_PADRAO };
    }

    /** {@code TRIBUTACAO.TRI_CODIGO → TRI_CSTUFPJ}. */
    private Map<String, String> carregarTributacao(Connection fb) {
        Map<String, String> mapa = new HashMap<String, String>();
        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT TRI_CODIGO, TRI_CSTUFPJ FROM TRIBUTACAO");
            while (rs.next()) {
                String cod = PlanaUtil.txt(rs, "TRI_CODIGO");
                if (!cod.isEmpty()) mapa.put(cod, PlanaUtil.txt(rs, "TRI_CSTUFPJ"));
            }
        } catch (SQLException e) {
            LOG.warning("[PlanaProdutoStep] lendo TRIBUTACAO: " + e.getMessage());
        } finally { close(rs); close(st); }
        return mapa;
    }

    /** {@code ESTOQUE.CODIGO → ESTOQUE} da loja. */
    private Map<Integer, Double> carregarEstoque(Connection fb) {
        Map<Integer, Double> mapa = new HashMap<Integer, Double>();
        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT CODIGO, ESTOQUE FROM ESTOQUE WHERE LOJA = " + LOJA);
            while (rs.next()) {
                mapa.put(Integer.valueOf(rs.getInt("CODIGO")),
                         Double.valueOf(rs.getDouble("ESTOQUE")));
            }
        } catch (SQLException e) {
            LOG.warning("[PlanaProdutoStep] lendo ESTOQUE: " + e.getMessage());
        } finally { close(rs); close(st); }
        return mapa;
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
    private static Map<String, Integer> mapaTexto(MigracaoContext ctx, String chave) {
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

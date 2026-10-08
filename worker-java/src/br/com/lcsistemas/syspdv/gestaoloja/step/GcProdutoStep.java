package br.com.lcsistemas.syspdv.gestaoloja.step;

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
 * GESTÃO LOJA / GC ({@code produto} &#8904; {@code estoque} &#8904; {@code regrafiscal})
 * &rarr; {@code lc_sistemas.produto}.
 *
 * <p><b>Estoque.</b> SCRIPT: vem da tabela {@code estoque} com {@code local_est = 1}. A origem
 * tem dois locais (os 990 produtos aparecem nos dois); é o local 1 que o script usa.
 *
 * <p><b>Tributação.</b> O produto aponta para uma regra em {@code regrafiscal} pelo
 * {@code reg_fiscal_prod}, e é ela que traz o CST do ICMS e o CFOP. No banco de referência são
 * duas regras: a 1 (CFOP 5102, CST 00) em 610 produtos e a 2 (CFOP 5405, CST 60) em 380. O
 * script do setor não migra nada disso — o produto chegaria ao LC sem {@code id_cst}, e o
 * {@code GrupoTributacaoStep}, que faz {@code INNER JOIN cst ON cst.id = p.id_cst}, não geraria
 * grupo nenhum. O CST da origem vira o código da tabela do regime, como no resto do worker.
 *
 * <p><b>O que mais o script deixava para trás</b> e a origem tem: NCM (nos 990 produtos), CEST
 * (345), categoria e subcategoria (seção/grupo), fabricante (marca), fornecedor, referência,
 * estoque mínimo, comissão e as alíquotas de PIS/COFINS/IPI.
 */
public class GcProdutoStep extends StepBase {

    private static final int AUTO_INCREMENT_INICIAL = 100000;
    /** CFOP de venda com substituição tributária. */
    private static final int CFOP_ST = 355;
    /** CFOP de venda tributada normal. */
    private static final int CFOP_PADRAO = 289;
    /** SCRIPT: o estoque é o do local 1. */
    private static final int LOCAL_ESTOQUE = 1;

    @Override public String getNome() { return "ProdutoStep"; }

    @SuppressWarnings("unchecked")
    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = " + AUTO_INCREMENT_INICIAL,
                   "reset AI produto");

        boolean simples = !"NORMAL".equalsIgnoreCase(ctx.getConfig().getRegimeTributario());
        Map<String, Integer> mapaCst = carregarCst(my, simples ? "B" : "A");

        Map<String, Integer> mNcm  = (Map<String, Integer>) mapa(ctx, GcFiscalStep.CHAVE_MAPA_NCM);
        Map<String, Integer> mCest = (Map<String, Integer>) mapa(ctx, GcFiscalStep.CHAVE_MAPA_CEST);
        Map<Integer, Integer> mCat  = (Map<Integer, Integer>) mapa(ctx, GcCategoriaStep.CHAVE_MAPA);
        Map<Integer, Integer> mSub  = (Map<Integer, Integer>) mapa(ctx, GcCategoriaStep.CHAVE_MAPA_SUB);
        Map<Integer, Integer> mUnid = (Map<Integer, Integer>) mapa(ctx, GcUnidadeStep.CHAVE_MAPA);
        Map<Integer, Integer> mMarc = (Map<Integer, Integer>) mapa(ctx, GcMarcaStep.CHAVE_MAPA);
        Map<Integer, Integer> mForn = (Map<Integer, Integer>) mapa(ctx, GcFornecedorStep.CHAVE_MAPA);

        LOG.info("[GcProdutoStep] regime=" + (simples ? "SIMPLES" : "NORMAL")
            + " | CSTs na tabela " + (simples ? "B" : "A") + "=" + mapaCst.size());

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(
                "SELECT p.cod_prod, p.nom_prod, p.cod_barra_prod, p.ref_prod, p.sit_prod, "
                + "p.val_cpa_prod, p.val_cut_prod, p.val_vda_prod, p.est_min_prod, "
                + "p.comissao_prod, p.pesavel_prod, p.ncm_prod, p.cest_prod, p.origem_prod, "
                + "p.aliqpis_prod, p.aliqcofins_prod, p.aliqipi_prod, p.redbcicms_prod, "
                + "p.obs_prod, p.sec_prod, p.grp_prod, p.marca_prod, p.for_prod, p.unid_prod, "
                + "e.qtd_atual_est, r.csticms_rfiscal, r.cstpis_rfiscal, r.cstcofins_rfiscal, "
                + "r.cstipi_rfiscal "
                + "FROM " + GcUtil.SCHEMA + ".produto p "
                + "LEFT JOIN " + GcUtil.SCHEMA + ".estoque e "
                + "       ON e.prod_est = p.cod_prod AND e.local_est = " + LOCAL_ESTOQUE + " "
                + "LEFT JOIN " + GcUtil.SCHEMA + ".regrafiscal r ON r.cod_rfiscal = p.reg_fiscal_prod");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.produto(codigo, nome, codigo_barras, referencia, "
                + "preco_compra, valor_compra, preco_custo, preco_venda, estoque, estoque_minimo, "
                + "comissao, pode_balanca, pode_fracionado, ativo, observacoes, "
                + "trib_pissaida, trib_pisaliqsaida, trib_cofinssaida, trib_cofinsaliqsaida, "
                + "trib_ipisaida, trib_ipialiqsaida, trib_icmsaliqredbasecalcsaida, "
                + "origem_produto, id_ncm, id_cest, id_cst, id_cfop, id_categoria, "
                + "id_subcategoria, id_fabricante, id_fornecedor, id_unidade, id_empresa) "
                + "VALUES (?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, "
                + "?,?, " + ID_EMPRESA + ")");

            while (rs.next()) {
                String nome = GcUtil.txt(rs.getString("nom_prod"));
                if (nome.isEmpty()) { ign++; continue; }

                String ncm  = GcFiscalStep.normNcm(rs.getString("ncm_prod"));
                String cest = GcFiscalStep.normCest(rs.getString("cest_prod"));
                boolean balanca = rs.getBoolean("pesavel_prod");
                int[] cstCfop = resolver(GcUtil.txt(rs.getString("csticms_rfiscal")),
                                         mapaCst, simples);

                try {
                    pst.setString(1,  fit(String.valueOf(rs.getInt("cod_prod")), 50));
                    pst.setString(2,  fit(nome, 250));
                    pst.setString(3,  fit(GcUtil.txt(rs.getString("cod_barra_prod")), 15));
                    pst.setString(4,  fit(GcUtil.txt(rs.getString("ref_prod")), 50));
                    pst.setDouble(5,  numBR(rs, "val_cpa_prod"));
                    pst.setDouble(6,  numBR(rs, "val_cpa_prod"));
                    pst.setDouble(7,  numBR(rs, "val_cut_prod"));
                    pst.setDouble(8,  numBR(rs, "val_vda_prod"));
                    pst.setDouble(9,  numBR(rs, "qtd_atual_est"));
                    pst.setDouble(10, numBR(rs, "est_min_prod"));
                    pst.setDouble(11, numBR(rs, "comissao_prod"));
                    pst.setString(12, balanca ? "S" : "N");
                    pst.setString(13, balanca ? "S" : "N");
                    pst.setString(14, rs.getInt("sit_prod") == GcUtil.SITUACAO_ATIVO ? "1" : "0");
                    pst.setString(15, GcUtil.txt(rs.getString("obs_prod")));
                    pst.setString(16, cstDoisDigitos(rs.getString("cstpis_rfiscal"), "99"));
                    pst.setDouble(17, numBR(rs, "aliqpis_prod"));
                    pst.setString(18, cstDoisDigitos(rs.getString("cstcofins_rfiscal"), "99"));
                    pst.setDouble(19, numBR(rs, "aliqcofins_prod"));
                    pst.setString(20, cstDoisDigitos(rs.getString("cstipi_rfiscal"), "53"));
                    pst.setDouble(21, numBR(rs, "aliqipi_prod"));
                    pst.setDouble(22, numBR(rs, "redbcicms_prod"));
                    pst.setString(23, fit(GcUtil.txt(rs.getString("origem_prod")), 1));
                    setIntOrNull(pst, 24, ncm.isEmpty()  ? null : mNcm.get(ncm));
                    setIntOrNull(pst, 25, cest.isEmpty() ? null : mCest.get(cest));
                    setIntOrNull(pst, 26, cstCfop[0] > 0 ? Integer.valueOf(cstCfop[0]) : null);
                    pst.setInt(27, cstCfop[1]);
                    setIntOrNull(pst, 28, mCat.get(Integer.valueOf(rs.getInt("sec_prod"))));
                    setIntOrNull(pst, 29, mSub.get(Integer.valueOf(rs.getInt("grp_prod"))));
                    setIntOrNull(pst, 30, mMarc.get(Integer.valueOf(rs.getInt("marca_prod"))));
                    setIntOrNull(pst, 31, mForn.get(Integer.valueOf(rs.getInt("for_prod"))));
                    setIntOrNull(pst, 32, mUnid.get(Integer.valueOf(rs.getInt("unid_prod"))));
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[GcProdutoStep] " + nome + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto " + nome + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo produto: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** CST com dois dígitos; sem valor na origem, o padrão informado. */
    static String cstDoisDigitos(String raw, String padrao) {
        String v = GcUtil.txt(raw).replaceAll("[^0-9]", "");
        if (v.isEmpty()) return padrao;
        if (v.length() == 1) return "0" + v;
        return v.length() > 2 ? v.substring(0, 2) : v;
    }

    /**
     * O CST do ICMS da regra fiscal vira o código da tabela do regime, e o CFOP acompanha.
     *
     * <p>No SIMPLES o LC usa CSOSN (tabela 'B'); no NORMAL o próprio CST já é o código da
     * tabela 'A'. O que não existir na tabela cai no padrão do regime. CFOP de ST para 60/500.
     */
    static int[] resolver(String icmsCst, Map<String, Integer> mapaCst, boolean simples) {
        String origem = GcUtil.txt(icmsCst).replaceAll("[^0-9]", "");
        String alvo;
        if (simples) {
            alvo = csosnDoCst(origem);
            if (!mapaCst.containsKey(alvo)) alvo = "102";
        } else {
            alvo = origem.length() == 1 ? "0" + origem : origem;
            if (alvo.isEmpty() || !mapaCst.containsKey(alvo)) alvo = "00";
        }
        Integer id = mapaCst.get(alvo);
        boolean st = "500".equals(alvo) || "60".equals(alvo);
        return new int[]{ id != null ? id.intValue() : -1, st ? CFOP_ST : CFOP_PADRAO };
    }

    /** CST do ICMS &rarr; CSOSN equivalente, para o Simples Nacional. */
    static String csosnDoCst(String cst) {
        String v = cst == null ? "" : cst.replaceAll("[^0-9]", "");
        while (v.length() > 1 && v.charAt(0) == '0') v = v.substring(1);
        if ("10".equals(v)) return "201";
        if ("40".equals(v) || "41".equals(v) || "50".equals(v)) return "300";
        if ("60".equals(v)) return "500";
        if ("70".equals(v)) return "201";
        if ("90".equals(v)) return "900";
        return "102";
    }

    /** Os CSTs do destino na tabela do regime: código &rarr; id. */
    private Map<String, Integer> carregarCst(Connection my, String tabela) throws MigracaoException {
        Map<String, Integer> mapa = new HashMap<String, Integer>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, codigotributario, tabela FROM lc_sistemas.cst");
            while (rs.next()) {
                if (!tabela.equalsIgnoreCase(GcUtil.txt(rs.getString(3)))) continue;
                String cod = GcUtil.txt(rs.getString(2));
                if (!cod.isEmpty()) mapa.putIfAbsent(cod, Integer.valueOf(rs.getInt(1)));
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo cst: " + e.getMessage(), e);
        } finally { close(rs); close(st); }
        return mapa;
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

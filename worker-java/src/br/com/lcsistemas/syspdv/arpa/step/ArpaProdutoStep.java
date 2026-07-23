package br.com.lcsistemas.syspdv.arpa.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * ARPA (Postgres public.produtos) → lc_sistemas.produto
 *
 * Espelha o bloco PRODUTO do script. Resolve FKs via mapas montados pelos steps
 * anteriores (mapaNcmArpa, mapaCestArpa, mapaUnidadeArpa, mapaCategoriaArpa,
 * mapaSubcategoriaArpa, mapaFabricanteArpa, mapaCstA/B) e calcula id_cst/id_cfop
 * a partir de st_fora conforme o regime (Simples → tabela B; Normal → tabela A).
 */
@SuppressWarnings("unchecked")
public class ArpaProdutoStep extends StepBase {

    @Override public String getNome() { return "ProdutoStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = 100000", "reset AI produto");

        Map<String, Integer> mNcm  = mapa(ctx, "mapaNcmArpa");
        Map<String, Integer> mCest = mapa(ctx, "mapaCestArpa");
        Map<String, Integer> mUnid = mapa(ctx, "mapaUnidadeArpa");
        Map<String, Integer> mCat  = mapa(ctx, "mapaCategoriaArpa");
        Map<String, Integer> mSub  = mapa(ctx, "mapaSubcategoriaArpa");
        Map<String, Integer> mFab  = mapa(ctx, "mapaFabricanteArpa");
        Map<String, Integer> mCstA = mapa(ctx, "mapaCstA");
        Map<String, Integer> mCstB = mapa(ctx, "mapaCstB");

        boolean simples = !"NORMAL".equalsIgnoreCase(ctx.getConfig().getRegimeTributario());

        int ins = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(
                "SELECT codigo, codigodefabrica, descricao, quantidade, estoqueminimo, estoquemaximo, " +
                "precovenda, precocusto, icms, codbarra, localizacao, comissao, " +
                "peso_bruto, peso_liquido, desc_catalogo, genero_item, codigo_anvisa, " +
                "pesado, cod_ncm, cest, unidade, grupo, subgrupo, marca, st_fora " +
                "FROM produtos WHERE length(descricao) >= 1");

            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.produto(" +
                "codigo, referencia, nome, estoque, estoque_minimo, estoque_max, " +
                "preco_venda, preco_compra, preco_custo, trib_icmsaliqsaida, " +
                "codigo_barras, local, comissao_valor, peso_bruto, peso_liquido, " +
                "descricao, trib_genero, rms_med, pode_balanca, pode_fracionado, " +
                "id_ncm, id_cest, id_unidade, id_categoria, id_subcategoria, " +
                "id_cst, id_cfop, id_fabricante, id_empresa) " +
                "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,1)");

            while (rs.next()) {
                String codigo    = s(rs.getString(1));
                String codFab    = rs.getString(2);
                String descricao = rs.getString(3);
                if (descricao == null || descricao.trim().isEmpty()) continue;
                double qtd       = clamp(rs.getDouble(4));
                double estMin    = clamp(rs.getDouble(5));
                double estMax    = clamp(rs.getDouble(6));
                double prcVda    = clamp(rs.getDouble(7));
                double prcCst    = clamp(rs.getDouble(8));
                double icms      = rs.getDouble(9);
                String codbarra  = rs.getString(10);
                String local     = rs.getString(11);
                double comissao  = clamp(rs.getDouble(12));
                double pesoB     = clamp(rs.getDouble(13));
                double pesoL     = clamp(rs.getDouble(14));
                String descCat   = rs.getString(15);
                String genero    = s(rs.getString(16));
                String anvisa    = rs.getString(17);
                boolean pesado   = rs.getBoolean(18);
                String codNcm    = s(rs.getString(19)).replaceAll("[^0-9]", "");
                String cest      = s(rs.getString(20)).replaceAll("[^0-9]", "");
                String unidade   = s(rs.getString(21)).toUpperCase();
                String grupo     = s(rs.getString(22));
                String subgrupo  = s(rs.getString(23));
                String marca     = s(rs.getString(24));
                String stFora    = rs.getString(25);

                // trib_genero: pad p/ 2 dígitos
                String tribGenero = genero;
                if (tribGenero.length() == 1) tribGenero = "0" + tribGenero;

                String balanca = pesado ? "S" : "N";

                // FKs
                Integer idNcm  = mNcm.get(codNcm);
                Integer idCest = mCest.get(cest);
                Integer idUnid = mUnid.get(unidade);
                Integer idCat  = mCat.get(grupo);
                Integer idSub  = mSub.get(subgrupo);
                Integer idFab  = mFab.get(marca);

                // CST/CFOP a partir de st_fora + regime
                Integer idCst = resolverCst(stFora, simples, mCstA, mCstB);
                Integer idCfop = (idCst != null) ? ((idCst == 10 || idCst == 22) ? 355 : 289) : null;

                try {
                    pst.setString(1,  fit(codigo, 50));
                    pst.setString(2,  fit(codFab, 50));
                    pst.setString(3,  fit(descricao, 250).toUpperCase());
                    pst.setDouble(4,  qtd);
                    pst.setDouble(5,  estMin);
                    pst.setDouble(6,  estMax);
                    pst.setDouble(7,  prcVda);
                    pst.setDouble(8,  prcCst);
                    pst.setDouble(9,  prcCst);
                    pst.setDouble(10, icms);
                    pst.setString(11, fit(codbarra, 15));
                    pst.setString(12, fit(local, 80));
                    pst.setDouble(13, comissao);
                    pst.setDouble(14, pesoB);
                    pst.setDouble(15, pesoL);
                    pst.setString(16, fit(descCat, 250).toUpperCase());
                    pst.setString(17, fit(tribGenero, 2));
                    pst.setString(18, fit(anvisa, 17));
                    pst.setString(19, balanca);
                    pst.setString(20, balanca);
                    setIntOrNull(pst, 21, idNcm);
                    setIntOrNull(pst, 22, idCest);
                    setIntOrNull(pst, 23, idUnid);
                    setIntOrNull(pst, 24, idCat);
                    setIntOrNull(pst, 25, idSub);
                    setIntOrNull(pst, 26, idCst);
                    setIntOrNull(pst, 27, idCfop);
                    setIntOrNull(pst, 28, idFab);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[ArpaProdutoStep] codigo=" + codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto codigo=" + codigo + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo produtos: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        // BALANÇA: padrão 4 dígitos (lpad) — espelha o script
        execIgnore(my,
            "UPDATE lc_sistemas.produto SET codigo = LPAD(codigo,4,'0') " +
            "WHERE pode_balanca='S' AND LENGTH(codigo) < 4", "lpad balança");
        try { my.commit(); } catch (SQLException e) { /* ignora */ }

        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    /** Resolve id_cst a partir de st_fora conforme regime (script CST/CFOP). */
    private static Integer resolverCst(String stFora, boolean simples,
                                       Map<String, Integer> mCstA, Map<String, Integer> mCstB) {
        String st = stFora == null ? "" : stFora.trim();
        String digits = st.replaceAll("[^0-9]", "");
        int stNum = 0;
        try { if (!digits.isEmpty()) stNum = Integer.parseInt(digits); } catch (NumberFormatException ignored) {}

        if (!simples) {
            // Regime Normal (tabela A): codigotributario = substr(st_fora, 2, 2)
            String key = (st.length() >= 3) ? st.substring(1, 3)
                       : (st.length() == 2 ? st.substring(1) : st);
            return mCstA.get(key);
        }
        // Simples (tabela B): csosn calculado
        String csosn;
        if (digits.isEmpty() || stNum == 0) csosn = "102";
        else if (stNum == 41) csosn = "400";
        else if (stNum == 50) csosn = "300";
        else if (stNum == 60) csosn = "500";
        else if (st.length() == 4) csosn = st.substring(1, 4);   // substr(2,3)
        else csosn = null;
        return (csosn != null) ? mCstB.get(csosn) : null;
    }

    private static Map<String, Integer> mapa(MigracaoContext ctx, String chave) {
        Map<String, Integer> m = ctx.get(chave);
        return m != null ? m : new HashMap<String, Integer>();
    }

    private static void setIntOrNull(PreparedStatement pst, int idx, Integer v) throws SQLException {
        if (v != null) pst.setInt(idx, v); else pst.setNull(idx, Types.INTEGER);
    }

    /** Limita valores absurdos que estouram double(12,4) do destino. */
    private static double clamp(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return 0;
        if (v > 99999999.9999 || v < -99999999.9999) return 0;
        return v;
    }

    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto", "rollback ArpaProdutoStep");
    }
}

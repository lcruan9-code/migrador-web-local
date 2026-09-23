package br.com.lcsistemas.syspdv.sgf.step;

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
 * SGF ({@code TABEST1}) → {@code lc_sistemas.produto}.
 *
 * <p>SCRIPT SERVSIC (bloco PRODUTO), adaptado ao que este banco realmente tem:
 * {@code auto_increment = 100000}, {@code where length(produto)>=1}, estoque em
 * {@code QUANT}, estoque mínimo com o teto do script ({@code if(estminimo>1000000, 0, ...)}).
 *
 * <p><b>Código e barras — medido.</b> O script monta a barra a partir de {@code codInterno} e a
 * referência a partir de {@code codorigem}. Aqui {@code CODIGOINTERNO} está <b>vazio nos 21.492
 * produtos</b> e quem tem cara de GTIN é o próprio {@code CODIGO} (20.332 com 13 dígitos).
 * Então: {@code codigo ← CODIGO} sempre; {@code codigo_barras} recebe o CODIGO quando ele é um
 * GTIN plausível, senão o {@code CODIGOAUXLIAR} quando este for; e o que sobrar do
 * {@code CODIGOAUXLIAR} (5.846 preenchidos) vai para {@code referencia}.
 *
 * <p><b>Tributação.</b> Escada do script sobre o CST/CSOSN do produto. Nesta base os 21.492
 * produtos têm {@code CST='060'} e {@code CSOSN='0500'} — substituição tributária —, então
 * todos caem no CFOP de ST.
 *
 * <p><b>Fabricante</b> vem de {@code TABLAB} (ver {@link SgfFabricanteStep}), não do campo
 * texto {@code FABRICANTE}, que tem um único valor em todo o cadastro.
 */
public class SgfProdutoStep extends StepBase {

    private static final int AUTO_INCREMENT_INICIAL = 100000;

    /** ids de {@code lc_sistemas.cfop}: substituição tributária e operação comum. */
    private static final int CFOP_ST     = 355;
    private static final int CFOP_PADRAO = 289;

    /** SCRIPT: {@code if(estminimo > 1000000.0, 0.0, estminimo)} — lixo de digitação. */
    private static final double TETO_ESTOQUE_MINIMO = 1000000.0;

    @Override public String getNome() { return "ProdutoStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = " + AUTO_INCREMENT_INICIAL,
                   "reset AI produto");

        boolean simples = !"NORMAL".equalsIgnoreCase(ctx.getConfig().getRegimeTributario());
        boolean somenteAtivos = ctx.getConfig().isSomenteAtivos();
        Map<String, Integer> mapaCst = carregarCst(my, simples ? "B" : "A");

        Map<String, Integer> mapaNcm  = ctx.getMapaNcm();
        Map<String, Integer> mapaCest = ctx.getMapaCest();
        Map<String, Integer> mapaUnid = ctx.getMapaUnidade();
        Map<String, Integer> mapaCat  = mapaTexto(ctx, SgfCategoriaStep.CHAVE_MAPA);
        Map<String, Integer> mapaFab  = mapaTexto(ctx, SgfFabricanteStep.CHAVE_MAPA);
        Map<String, Integer> mapaForn = mapaTexto(ctx, SgfFornecedorStep.CHAVE_MAPA);

        LOG.info("[SgfProdutoStep] regime=" + (simples ? "SIMPLES" : "NORMAL")
            + " | somenteAtivos=" + somenteAtivos);

        int ins = 0, ign = 0, err = 0, inativos = 0, semBarras = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT CODIGO, CODIGOAUXLIAR, CODIGOINTERNO, PRODUTO, LKSETOR, LKLAB, LKFORNEC, "
                + "UNIDADE, NCM, CEST, CST, CSOSN, PRECOCUSTO, CUSTOMEDIO, PRECOVENDA, "
                + "PRECOREVENDA, QUANT, ESTMINIMO, PESO, DATACADASTRO, INATIVO, SGF_REGISTROMS "
                + "FROM TABEST1");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.produto(codigo, codigo_barras, referencia, nome, "
                + "preco_custo, custo_medio, preco_venda, preco_venda2, estoque, estoque_minimo, "
                + "peso_bruto, datahora_cadastro, rms_med, trib_genero, ativo, id_categoria, "
                + "id_fabricante, id_fornecedor, id_unidade, id_cst, id_cfop, id_ncm, id_cest, "
                + "id_empresa) "
                + "VALUES (?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?,?, " + ID_EMPRESA + ")");

            while (rs.next()) {
                String nome = SgfUtil.txt(rs.getString("PRODUTO"));
                if (nome.isEmpty()) { ign++; continue; }     // SCRIPT: length(produto)>=1

                boolean inativo = "S".equalsIgnoreCase(SgfUtil.txt(rs.getString("INATIVO")));
                if (inativo) inativos++;
                if (inativo && somenteAtivos) { ign++; continue; }

                String codigo  = SgfUtil.txt(rs.getString("CODIGO"));
                String auxiliar = SgfUtil.txt(rs.getString("CODIGOAUXLIAR"));

                String barras;
                String referencia;
                if (SgfUtil.pareceGtin(codigo)) {
                    barras = codigo;
                    referencia = auxiliar.equals(codigo) ? "" : auxiliar;
                } else if (SgfUtil.pareceGtin(auxiliar)) {
                    barras = auxiliar;
                    referencia = "";
                } else {
                    barras = "";
                    referencia = auxiliar;
                    semBarras++;
                }

                String ncm = SgfNcmStep.norm(rs.getString("NCM"));
                String genero = ncm.length() >= 2 ? ncm.substring(0, 2) : "";
                String cest = SgfCestStep.norm(rs.getString("CEST"));

                Integer idNcm  = ncm.isEmpty()  ? null : mapaNcm.get(ncm);
                Integer idCest = cest.isEmpty() ? null : mapaCest.get(cest);
                Integer idUnid = mapaUnid.get(SgfUnidadeStep.norm(rs.getString("UNIDADE")));
                Integer idCat  = porChave(mapaCat,  rs.getString("LKSETOR"));
                Integer idFab  = porChave(mapaFab,  rs.getString("LKLAB"));
                Integer idForn = porChave(mapaForn, rs.getString("LKFORNEC"));

                double estMin = numBR(rs, "ESTMINIMO");
                if (estMin > TETO_ESTOQUE_MINIMO) estMin = 0.0;

                int[] cstCfop = simples
                    ? resolverSimples(rs.getString("CSOSN"), rs.getString("CST"), mapaCst)
                    : resolverNormal(rs.getString("CST"), rs.getString("CSOSN"), mapaCst);

                try {
                    pst.setString(1,  fit(codigo, 50));
                    pst.setString(2,  fit(barras, 15));
                    pst.setString(3,  fit(referencia, 50));
                    pst.setString(4,  fit(nome, 250));
                    pst.setDouble(5,  numBR(rs, "PRECOCUSTO"));
                    pst.setDouble(6,  numBR(rs, "CUSTOMEDIO"));
                    pst.setDouble(7,  numBR(rs, "PRECOVENDA"));
                    pst.setDouble(8,  numBR(rs, "PRECOREVENDA"));
                    pst.setDouble(9,  numBR(rs, "QUANT"));
                    pst.setDouble(10, estMin);
                    pst.setDouble(11, numBR(rs, "PESO"));
                    pst.setString(12, SgfUtil.dataHora(rs, "DATACADASTRO"));
                    pst.setString(13, fit(SgfUtil.txt(rs.getString("SGF_REGISTROMS")), 20));
                    pst.setString(14, fit(genero, 3));
                    pst.setString(15, inativo ? "0" : "1");
                    setIntOrNull(pst, 16, idCat);
                    setIntOrNull(pst, 17, idFab);
                    setIntOrNull(pst, 18, idForn);
                    setIntOrNull(pst, 19, idUnid);
                    setIntOrNull(pst, 20, cstCfop[0] > 0 ? Integer.valueOf(cstCfop[0]) : null);
                    pst.setInt(21, cstCfop[1]);
                    setIntOrNull(pst, 22, idNcm);
                    setIntOrNull(pst, 23, idCest);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[SgfProdutoStep] CODIGO=" + codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto cod=" + codigo + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo TABEST1: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[SgfProdutoStep] inativos na origem: " + inativos
            + " | produtos sem código de barras plausível: " + semBarras);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    // ── CST / CFOP ───────────────────────────────────────────────────────────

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
        LOG.info("[SgfProdutoStep] CST tabela '" + tabela + "': " + mapa.size() + " codigo(s)");
        return mapa;
    }

    /**
     * SIMPLES (tabela 'B') — escada do SCRIPT: nulo/0 → 102; 60 → 500; 41 → 400; 30 → 102;
     * 40 → 300; o resto vale por si. Usa o CSOSN do produto e cai no CST quando não há CSOSN.
     */
    static int[] resolverSimples(String csosn, String cst, Map<String, Integer> mapaCstB) {
        String v = normalizar(csosn);
        if (v.isEmpty()) v = normalizar(cst);
        String alvo;
        if (v.isEmpty() || eq(v, 0)) alvo = "102";
        else if (eq(v, 60))          alvo = "500";
        else if (eq(v, 41))          alvo = "400";
        else if (eq(v, 30))          alvo = "102";
        else if (eq(v, 40))          alvo = "300";
        else                         alvo = v;
        if (!mapaCstB.containsKey(alvo)) alvo = "102";
        Integer id = mapaCstB.get(alvo);
        return new int[]{ id != null ? id.intValue() : -1, "500".equals(alvo) ? CFOP_ST : CFOP_PADRAO };
    }

    /**
     * NORMAL (tabela 'A') — escada do SCRIPT: nulo → 00; 102 → 00; 400 → 41; 500 → 60;
     * 19 → 00; o resto vale por si. Usa o CST do produto e cai no CSOSN quando não há CST.
     */
    static int[] resolverNormal(String cst, String csosn, Map<String, Integer> mapaCstA) {
        String v = normalizar(cst);
        if (v.isEmpty()) v = normalizar(csosn);
        String alvo;
        if (v.isEmpty())      alvo = "00";
        else if (eq(v, 102))  alvo = "00";
        else if (eq(v, 400))  alvo = "41";
        else if (eq(v, 500))  alvo = "60";
        else if (eq(v, 19))   alvo = "00";
        else                  alvo = v;
        if (!mapaCstA.containsKey(alvo)) alvo = "00";
        Integer id = mapaCstA.get(alvo);
        return new int[]{ id != null ? id.intValue() : -1, "60".equals(alvo) ? CFOP_ST : CFOP_PADRAO };
    }

    /** Só dígitos, sem zeros à esquerda ('060' → '60', '0500' → '500', '0'/'' → vazio). */
    static String normalizar(String raw) {
        if (raw == null) return "";
        String v = raw.trim();
        int decimal = v.length();
        for (int i = 0; i < v.length(); i++) {
            char c = v.charAt(i);
            if (c == '.' || c == ',') { decimal = i; break; }
        }
        v = v.substring(0, decimal).replaceAll("[^0-9]", "");
        int i = 0;
        while (i < v.length() && v.charAt(i) == '0') i++;
        v = v.substring(i);
        return v;
    }

    private static boolean eq(String v, int n) { return v.equals(String.valueOf(n)); }

    // ── auxiliares ───────────────────────────────────────────────────────────

    @SuppressWarnings("unchecked")
    private static Map<String, Integer> mapaTexto(MigracaoContext ctx, String chave) {
        Object o = ctx.get(chave);
        return o instanceof Map ? (Map<String, Integer>) o : new HashMap<String, Integer>();
    }

    private static Integer porChave(Map<String, Integer> mapa, String valor) {
        String k = SgfUtil.chave(valor);
        return k.isEmpty() ? null : mapa.get(k);
    }

    private static void setIntOrNull(PreparedStatement pst, int idx, Integer v) throws SQLException {
        if (v != null) pst.setInt(idx, v.intValue()); else pst.setNull(idx, Types.INTEGER);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto", "rollback produto");
    }
}

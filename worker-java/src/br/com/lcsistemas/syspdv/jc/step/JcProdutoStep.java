package br.com.lcsistemas.syspdv.jc.step;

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
import java.util.Set;

/**
 * JC Sistemas ({@code PRODUTOS}) &rarr; {@code lc_sistemas.produto}.
 *
 * <p>SCRIPT: {@code auto_increment = 100000}, {@code where length(descpro)>=1}, alíquota de
 * ICMS de saída fixa em 18.
 *
 * <p><b>Código de barras.</b> Regra do script, em três casos: com mais de 13 dígitos não é EAN
 * e vai para {@code referencia}; igual ao código do produto não é código de barras nenhum e
 * some; o resto vai para {@code codigo_barras}. Na base de referência são 89 e 345 casos.
 *
 * <p><b>Tributação.</b> O CST/CSOSN da origem é um float (chega "102.0") e mora em coluna
 * diferente conforme a versão do JC: {@code DARF} na antiga, {@code CSOSN}/{@code CST} na nova
 * — ver {@link #codigoTributario(ResultSet)}. No SIMPLES vale a escada do script — vazio vira
 * 102, 60 vira 500 e o que não existir na tabela de CST cai em 102; no NORMAL o caminho é o
 * inverso (102 vira 00, 500 vira 60). CFOP de ST para 60/500.
 *
 * <p><b>Schema que varia.</b> Além da tributação, mudam de nome o NCM, o CEST, o fabricante e a
 * data de cadastro; e {@code PROMOCAO} nem existe na versão nova. Todas entram pela projeção
 * adaptativa de {@link JcUtil#proj}, com alias fixo — pedir uma coluna que não existe derrubava
 * a migração inteira com "Invalid column name".
 */
public class JcProdutoStep extends StepBase {

    private static final int AUTO_INCREMENT_INICIAL = 100000;
    private static final int CFOP_ST     = 355;
    private static final int CFOP_PADRAO = 289;

    /** SCRIPT: {@code trib_icmsaliqsaida} entra 18 para todo produto. */
    private static final double ICMS_SAIDA = 18.0;

    /** Acima disso o "código de barras" da origem é outra coisa — vai para a referência. */
    private static final int EAN_TAMANHO_MAX = 13;

    @Override public String getNome() { return "ProdutoStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = " + AUTO_INCREMENT_INICIAL,
                   "reset AI produto");

        boolean simples = !"NORMAL".equalsIgnoreCase(ctx.getConfig().getRegimeTributario());
        Map<String, Integer> mapaCst = carregarCst(my, simples ? "B" : "A");

        Map<String, Integer> mapaNcm  = ctx.getMapaNcm();
        Map<String, Integer> mapaCest = ctx.getMapaCest();
        Map<String, Integer> mapaUnid = mapaTexto(ctx, JcUnidadeStep.CHAVE_MAPA);
        Map<String, Integer> mapaCat  = mapaTexto(ctx, JcCategoriaStep.CHAVE_MAPA);
        Map<String, Integer> mapaFab  = mapaTexto(ctx, JcFabricanteStep.CHAVE_MAPA);
        Map<String, Integer> mapaForn = mapaTexto(ctx, JcFornecedorStep.CHAVE_MAPA);

        LOG.info("[JcProdutoStep] regime=" + (simples ? "SIMPLES" : "NORMAL"));

        Set<String> cols = probeColumns(ms, "dbo.Produtos");

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery(
                "SELECT CODPRO, DESCPRO, UNIPRO, CODGRU, CODFOR, CUSTOCOM, CUSTO, "
                + "PREVENDA, ESTOQATU, ESTOQMIN, CODBAR, "
                + JcUtil.proj(cols, "FAB_COD",   JcUtil.COL_FAB)  + ", "
                + JcUtil.proj(cols, "NCM_ORIG",  JcUtil.COL_NCM)  + ", "
                + JcUtil.proj(cols, "CEST_ORIG", JcUtil.COL_CEST) + ", "
                + JcUtil.proj(cols, "DT_CAD",    JcUtil.COL_DATA) + ", "
                + JcUtil.proj(cols, "PROMOCAO",  "PROMOCAO")      + ", "
                + JcUtil.proj(cols, "TRIB_DARF",  "DARF")         + ", "
                + JcUtil.proj(cols, "TRIB_CSOSN", "CSOSN")        + ", "
                + JcUtil.proj(cols, "TRIB_CST",   "CST")
                + " FROM dbo.Produtos");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.produto(datahora_cadastro, codigo, nome, preco_compra, "
                + "preco_custo, preco_venda, preco_promocao, estoque, estoque_minimo, referencia, "
                + "codigo_barras, trib_icmsaliqsaida, id_unidade, id_categoria, id_fornecedor, "
                + "id_fabricante, id_cst, id_cfop, id_ncm, id_cest, id_empresa) "
                + "VALUES (?,?,?,?,?, ?,?,?,?,?, ?, " + ICMS_SAIDA + ", ?,?,?, ?,?,?,?,?, "
                + ID_EMPRESA + ")");

            while (rs.next()) {
                String nome = JcUtil.txt(rs.getString("DESCPRO"));
                if (nome.isEmpty()) { ign++; continue; }

                String codigo = JcUtil.txt(rs.getString("CODPRO"));
                String[] codRef = resolverBarras(rs.getString("CODBAR"), codigo);

                String ncm  = JcUtil.ncm(rs.getString("NCM_ORIG"));
                String cest = JcUtil.cest(rs.getString("CEST_ORIG"));

                Integer idNcm  = ncm.isEmpty()  ? null : mapaNcm.get(ncm);
                Integer idCest = cest.isEmpty() ? null : mapaCest.get(cest);
                Integer idUnid = mapaUnid.get(JcUtil.unidade(rs.getString("UNIPRO")));
                Integer idCat  = mapaCat.get(JcUtil.txt(rs.getString("CODGRU")));
                Integer idFab  = mapaFab.get(JcUtil.txt(rs.getString("FAB_COD")));
                Integer idForn = mapaForn.get(JcUtil.txt(rs.getString("CODFOR")));

                String darf = codigoTributario(rs);
                int[] cstCfop = simples ? resolverSimples(darf, mapaCst)
                                        : resolverNormal(darf, mapaCst);

                try {
                    pst.setString(1,  JcUtil.dataHora(rs, "DT_CAD"));
                    pst.setString(2,  fit(codigo, 50));
                    pst.setString(3,  fit(nome, 250));
                    pst.setDouble(4,  numBR(rs, "CUSTOCOM"));
                    pst.setDouble(5,  numBR(rs, "CUSTO"));
                    pst.setDouble(6,  numBR(rs, "PREVENDA"));
                    pst.setDouble(7,  numBR(rs, "PROMOCAO"));
                    pst.setDouble(8,  numBR(rs, "ESTOQATU"));
                    pst.setDouble(9,  numBR(rs, "ESTOQMIN"));
                    pst.setString(10, fit(codRef[1], 50));
                    pst.setString(11, fit(codRef[0], 15));
                    setIntOrNull(pst, 12, idUnid);
                    setIntOrNull(pst, 13, idCat);
                    setIntOrNull(pst, 14, idForn);
                    setIntOrNull(pst, 15, idFab);
                    setIntOrNull(pst, 16, cstCfop[0] > 0 ? Integer.valueOf(cstCfop[0]) : null);
                    pst.setInt(17, cstCfop[1]);
                    setIntOrNull(pst, 18, idNcm);
                    setIntOrNull(pst, 19, idCest);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[JcProdutoStep] " + nome + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto " + nome + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 1000 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo Produtos: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /**
     * O código tributário do produto, venha da coluna que vier.
     *
     * <p>Na versão antiga do JC o CST/CSOSN mora no {@code DARF}; na nova há {@code CSOSN} e
     * {@code CST} separados, os dois <b>float</b> e os dois preenchidos — mas um deles com zero,
     * que ali quer dizer "não é esta a tabela". Zero some em {@link JcUtil#darf(String)} (que
     * corta a parte decimal e os zeros à esquerda), então basta pegar o primeiro que sobrar.
     *
     * <p>O resultado alimenta a mesma escada de sempre ({@link #resolverSimples} /
     * {@link #resolverNormal}), que já converte entre as duas tabelas conforme o regime.
     */
    static String codigoTributario(ResultSet rs) throws SQLException {
        return codigoTributario(rs.getString("TRIB_DARF"),
                                rs.getString("TRIB_CSOSN"),
                                rs.getString("TRIB_CST"));
    }

    /** A escolha em si, sem banco: o primeiro dos tres que sobrar depois da limpeza. */
    static String codigoTributario(String darf, String csosn, String cst) {
        String v = JcUtil.darf(darf);
        if (!v.isEmpty()) return v;
        v = JcUtil.darf(csosn);
        if (!v.isEmpty()) return v;
        return JcUtil.darf(cst);
    }

    /** Devolve {@code {codigo_barras, referencia}} pela regra do script. */
    static String[] resolverBarras(String codbar, String codpro) {
        String b = JcUtil.txt(codbar);
        if (b.length() > EAN_TAMANHO_MAX) return new String[]{ "", b };
        if (b.equals(JcUtil.txt(codpro)))  return new String[]{ "", "" };
        return new String[]{ b, "" };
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

    /** SIMPLES (tabela 'B'): vazio &rarr; 102, 60 &rarr; 500, fora da tabela &rarr; 102. */
    static int[] resolverSimples(String darf, Map<String, Integer> mapaCstB) {
        String alvo = darf == null || darf.isEmpty() ? "102" : ("60".equals(darf) ? "500" : darf);
        if (!mapaCstB.containsKey(alvo)) alvo = "102";
        Integer id = mapaCstB.get(alvo);
        return new int[]{ id != null ? id.intValue() : -1, cfop(alvo) };
    }

    /** NORMAL (tabela 'A'): vazio/102 &rarr; 00, 500 &rarr; 60, fora da tabela &rarr; 00. */
    static int[] resolverNormal(String darf, Map<String, Integer> mapaCstA) {
        String alvo;
        if (darf == null || darf.isEmpty() || "102".equals(darf)) alvo = "00";
        else if ("500".equals(darf))                              alvo = "60";
        else alvo = darf.length() == 1 ? "0" + darf : darf;
        if (!mapaCstA.containsKey(alvo)) alvo = "00";
        Integer id = mapaCstA.get(alvo);
        return new int[]{ id != null ? id.intValue() : -1, cfop(alvo) };
    }

    private static int cfop(String alvo) {
        return ("500".equals(alvo) || "60".equals(alvo)) ? CFOP_ST : CFOP_PADRAO;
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

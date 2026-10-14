package br.com.lcsistemas.syspdv.siac.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * SIAC ({@code SACMERC}) &rarr; {@code lc_sistemas.produto}.
 *
 * <p><b>Um produto do LC por código de barras.</b> O SIAC guarda até quatro no mesmo registro
 * ({@code COD_BARR} e {@code COD_BARR1..3}) e o LC tem uma coluna só, então o produto é
 * repetido, uma linha por código — mesma decisão já tomada no SYSPDV e no NEOPDV. No banco de
 * referência só o {@code COD_BARR} está preenchido (1.530 dos 1.532 produtos), então ali dá
 * uma linha por produto; as outras três colunas existem e são tratadas.
 *
 * <p><b>O estoque fica só na primeira linha</b>, senão o inventário seria multiplicado pelo
 * número de códigos de barras.
 *
 * <p><b>Estoque é o {@code SALDO_FIS}.</b> O SACMERC tem seis colunas de saldo; no banco de
 * referência só duas têm algo, e a {@code SALDO_MER} soma 1.072.392 contra 9.228 da
 * {@code SALDO_FIS} — a primeira é valor em reais, não quantidade. As outras quatro
 * ({@code SALDO_EST}, {@code SALDO_AV}, {@code SALDO_COMP}, {@code SALDO_ANT}) vieram zeradas.
 *
 * <p><b>Tributação: a origem tem, e o regime manda.</b> O {@code SITTRIB}/{@code CST_NFCE} do
 * SIAC junta origem e código num campo de 4 posições — {@code 0102} é origem 0 com CSOSN 102,
 * em 886 dos 1.532 produtos; 642 vêm em branco. O código da origem é usado quando existe na
 * tabela do regime escolhido na tela (B para SIMPLES, A para NORMAL); quando não existe, ou
 * quando o campo vem vazio, entra o padrão do regime. É o padrão do migrador, só que aqui
 * aproveitando o que a origem tem.
 */
public class SiacProdutoStep extends StepBase {

    private static final int AUTO_INCREMENT_INICIAL = 100000;
    /** CFOP de venda tributada normal. */
    private static final int CFOP_PADRAO = 289;
    /** CFOP de venda com substituição tributária. */
    private static final int CFOP_ST = 355;
    /** {@code codigo_barras} do LC é varchar(15). */
    private static final int BARRAS_MAX = 15;
    /** As quatro colunas de código de barras do SACMERC. */
    static final String[] COLUNAS_BARRAS = { "COD_BARR", "COD_BARR1", "COD_BARR2", "COD_BARR3" };

    @Override public String getNome() { return "ProdutoStep"; }

    @SuppressWarnings("unchecked")
    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = " + AUTO_INCREMENT_INICIAL,
                   "reset AI produto");

        boolean simples = !"NORMAL".equalsIgnoreCase(ctx.getConfig().getRegimeTributario());
        Map<String, Integer> cstsDoRegime = cstsDoRegime(my, simples);
        Integer cstPadrao = cstsDoRegime.get(simples ? "102" : "00");
        LOG.info("[SiacProdutoStep] regime=" + (simples ? "SIMPLES" : "NORMAL")
            + " | " + cstsDoRegime.size() + " codigo(s) na tabela do regime, padrao=" + cstPadrao);

        Map<String, Integer> mUnid = (Map<String, Integer>) mapa(ctx, SiacUtil.MAPA_UNIDADE);
        Map<String, Integer> mUnidFab = (Map<String, Integer>) mapa(ctx, SiacUnidadeStep.CHAVE_FABRICA);
        Map<String, Integer> mNcm  = (Map<String, Integer>) mapa(ctx, SiacUtil.MAPA_NCM);
        Map<String, Integer> mCest = (Map<String, Integer>) mapa(ctx, SiacUtil.MAPA_CEST);
        Map<String, Integer> mCat  = (Map<String, Integer>) mapa(ctx, SiacUtil.MAPA_CATEGORIA);

        String agora = new java.sql.Timestamp(System.currentTimeMillis()).toString();
        int ins = 0, ign = 0, err = 0;
        PreparedStatement pst = null;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.produto(codigo, codigo_barras, referencia, nome, "
                + "estoque, estoque_minimo, estoque_max, preco_custo, custo_medio, "
                + "preco_venda, preco_venda2, comissao, peso_bruto, peso_liquido, "
                + "origem_produto, trib_genero, pode_balanca, pode_fracionado, local, "
                + "datahora_cadastro, ativo, id_categoria, id_unidade, id_ncm, id_cest, "
                + "id_cst, id_cfop, id_empresa) "
                + "VALUES (?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?, "
                + ID_EMPRESA + ")");

            for (Map<String, Object> r : SiacUtil.banco(ctx).ler("SACMERC")) {
                String nome = SiacUtil.upper(r, "MERC");
                if (nome.isEmpty()) { ign++; continue; }

                String codigo = SiacUtil.txt(r, "COD_MERC");
                String ncm = SiacUtil.normNcm(SiacUtil.txt(r, "NBM"));
                String cest = SiacUtil.normCest(SiacUtil.txt(r, "CEST"));
                String[] oc = SiacUtil.origemECodigo(primeiroPreenchido(r, "SITTRIB", "CST_NFCE"));
                Integer idCst = cstsDoRegime.get(oc[1]);
                if (idCst == null) idCst = cstPadrao;
                boolean balanca = SiacUtil.sim(SiacUtil.txt(r, "BALANCA"))
                               || SiacUtil.sim(SiacUtil.txt(r, "PESADO"));
                double estoque = SiacUtil.num(r, "SALDO_FIS");
                Integer idUnid = unidade(SiacUtil.upper(r, "UNIDADE"), mUnid, mUnidFab);
                Integer idCat = mCat.get(SiacUtil.grupoDe(SiacUtil.txt(r, "GRU_SUB")));

                List<String> codigos = barrasDe(r);
                boolean primeira = true;
                for (String barras : codigos) {
                    try {
                        pst.setString(1,  fit(codigo, 50));
                        pst.setString(2,  fit(barras, BARRAS_MAX));
                        pst.setString(3,  fit(SiacUtil.txt(r, "REF"), 50));
                        pst.setString(4,  fit(nome, 250));
                        // Só a primeira linha leva o estoque: o produto se repete por código
                        // de barras e repetir o saldo multiplicaria o inventário.
                        pst.setDouble(5,  primeira ? estoque : 0.0);
                        pst.setDouble(6,  SiacUtil.num(r, "EST_MIN"));
                        pst.setDouble(7,  SiacUtil.num(r, "EST_MAX"));
                        pst.setDouble(8,  SiacUtil.num(r, "CUST_MERC"));
                        pst.setDouble(9,  SiacUtil.num(r, "PR_MEDIO"));
                        pst.setDouble(10, SiacUtil.num(r, "PR_VENDA"));
                        pst.setDouble(11, SiacUtil.num(r, "PR_VENDA1"));
                        pst.setDouble(12, SiacUtil.num(r, "COMISSAO"));
                        pst.setDouble(13, SiacUtil.num(r, "PESO"));
                        pst.setDouble(14, SiacUtil.num(r, "PESO_LIQ"));
                        pst.setString(15, oc[0].isEmpty() ? "0" : oc[0]);
                        pst.setString(16, ncm.length() >= 2 ? ncm.substring(0, 2) : "");
                        pst.setString(17, balanca ? "S" : "N");
                        pst.setString(18, balanca ? "S" : "N");
                        pst.setString(19, fit(SiacUtil.txt(r, "LOCAL"), 80));
                        String cadastro = SiacUtil.data(r, "DATA_CAD");
                        pst.setString(20, cadastro != null ? cadastro + " 00:00:00" : agora);
                        pst.setString(21, SiacUtil.sim(SiacUtil.txt(r, "DISP")) ? "1" : "0");
                        setIntOrNull(pst, 22, idCat);
                        setIntOrNull(pst, 23, idUnid);
                        setIntOrNull(pst, 24, ncm.isEmpty() ? null : mNcm.get(ncm));
                        setIntOrNull(pst, 25, cest.isEmpty() ? null : mCest.get(cest));
                        setIntOrNull(pst, 26, idCst);
                        pst.setInt(27, cest.isEmpty() ? CFOP_PADRAO : CFOP_ST);
                        pst.executeUpdate();
                        ins++;
                        primeira = false;
                    } catch (SQLException e) {
                        LOG.warning("[SiacProdutoStep] COD_MERC=" + codigo + " barras=" + barras
                            + ": " + e.getMessage());
                        guardarAmostraErro(ctx, "produto COD_MERC=" + codigo + " -> " + e.getMessage());
                        err++;
                    }
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ex) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro gravando produto: " + e.getMessage(), e);
        } finally { close(pst); }

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /**
     * Os códigos de barras de um produto, sem repetido e sem vazio.
     *
     * <p><b>Os zeros à esquerda ficam.</b> Tirar parece limpeza, mas destrói GTIN: o
     * {@code 073952422091} da CALCA JEANS LAUNIX é um UPC-A de 12 dígitos, e sem o zero vira
     * um número de 11 que não é comprimento de GTIN nenhum — o corretor do
     * {@code AjusteGeralStep} então tira do campo e joga na referência. Quem sabe distinguir
     * zero de enchimento de zero do código é o {@code GtinValidator.normalizar}, que roda
     * depois; aqui o valor passa como está.
     *
     * @return pelo menos um item — produto sem nenhum código rende uma linha com barras vazio
     */
    static List<String> barrasDe(Map<String, Object> r) {
        List<String> codigos = new ArrayList<String>();
        for (String coluna : COLUNAS_BARRAS) {
            String b = SiacUtil.txt(r, coluna);
            if (b.isEmpty() || b.replaceAll("0", "").isEmpty()) continue;
            if (b.length() > BARRAS_MAX) continue;
            if (!codigos.contains(b)) codigos.add(b);
        }
        if (codigos.isEmpty()) codigos.add("");
        return codigos;
    }

    /** O primeiro dos campos que disser alguma coisa. */
    static String primeiroPreenchido(Map<String, Object> r, String... campos) {
        for (String c : campos) {
            String v = SiacUtil.txt(r, c);
            if (!v.isEmpty()) return v;
        }
        return "";
    }

    /** A unidade do produto: a que o step cadastrou, ou a que o LC já trazia. */
    private static Integer unidade(String descricao, Map<String, Integer> novas,
                                   Map<String, Integer> fabrica) {
        Integer id = novas.get(descricao);
        return id != null ? id : fabrica.get(descricao);
    }

    /**
     * Os códigos de situação tributária da tabela do regime.
     *
     * @param simples SIMPLES usa a tabela B (CSOSN); NORMAL usa a A (CST)
     * @return código tributário &rarr; cst.id
     */
    private Map<String, Integer> cstsDoRegime(Connection my, boolean simples)
            throws MigracaoException {
        String tabela = simples ? "B" : "A";
        Map<String, Integer> m = new HashMap<String, Integer>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, codigotributario, tabela FROM lc_sistemas.cst");
            while (rs.next()) {
                String t = rs.getString(3);
                if (t == null || !tabela.equalsIgnoreCase(t.trim())) continue;
                String codigo = rs.getString(2);
                if (codigo != null && !codigo.trim().isEmpty()) {
                    m.put(codigo.trim(), Integer.valueOf(rs.getInt(1)));
                }
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo cst: " + e.getMessage(), e);
        } finally { close(rs); close(st); }
        return m;
    }

    private static Object mapa(MigracaoContext ctx, String chave) {
        Object o = ctx.get(chave);
        return o instanceof Map ? o : new HashMap<Object, Integer>();
    }

    private static void setIntOrNull(PreparedStatement pst, int idx, Integer v) throws SQLException {
        if (v != null && v.intValue() > 0) pst.setInt(idx, v.intValue());
        else pst.setNull(idx, Types.INTEGER);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto", "rollback produto");
    }
}

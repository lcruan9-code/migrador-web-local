package br.com.lcsistemas.syspdv.sic.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;

/**
 * SIC ({@code TabEst1}) &rarr; {@code lc_sistemas.produto}.
 *
 * <p>Na base de referência são 602 produtos de uma relojoaria (BATERIA, ALIANÇA, RELÓGIO).
 *
 * <p><b>Código de barras só entra se for código de barras.</b> O {@code Codigo} do SIC é o
 * sequencial do sistema, zerado à esquerda ({@code 000001}): nos 602 produtos desta base
 * nenhum começa com 789 nem tem tamanho de GTIN. Mandar isso para {@code codigo_barras} faria
 * o PDV bipar um código que não existe em embalagem nenhuma — então o sequencial vai para
 * {@code codigo} e o campo de barras fica vazio, que é o que o próprio script manual faz ao
 * copiar para barras só quem começa com 789.
 *
 * <p><b>Sem balança.</b> O script manual marca {@code pode_balanca} para todo código de 6
 * dígitos, mas no SIC <b>todo</b> código tem 6 dígitos — a regra foi escrita para um cliente
 * de mercearia e aqui marcaria os 602 relógios como produto pesável. Decisão do Ruan em
 * out/2026: não marcar.
 *
 * <p><b>Tributação pelo regime</b> (regra fixa da casa): o código da origem só vale se existir
 * na tabela do regime escolhido no portal — {@code B} (CSOSN) no SIMPLES, {@code A} (CST) no
 * NORMAL. Nesta base o {@code CST} vem vazio nos 602, então todos entram com o padrão do
 * regime. Produto sem {@code id_cst} não casa no {@code INNER JOIN} do grupo de tributação e
 * o cliente ficaria sem grupo nenhum.
 */
public class SicProdutoStep extends StepBase {

    private static final int AUTO_INCREMENT_INICIAL = 100000;
    /** CFOP de venda tributada normal. */
    private static final int CFOP_PADRAO = 289;
    /** CFOP de venda com substituição tributária. */
    private static final int CFOP_ST = 355;
    /** {@code codigo_barras} do LC é varchar(15). */
    private static final int BARRAS_MAX = 15;
    /** CSOSN 102 (SIMPLES) e CST 00 (NORMAL): o padrão de quem não trouxe tributação. */
    private static final String CSOSN_PADRAO = "102";
    private static final String CST_PADRAO = "00";

    @Override public String getNome() { return "ProdutoStep"; }

    @SuppressWarnings("unchecked")
    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = " + AUTO_INCREMENT_INICIAL,
                   "reset AI produto");

        Map<String, Integer> mapaCategoria  = mapa(ctx, SicUtil.MAPA_CATEGORIA);
        Map<String, Integer> mapaUnidade    = mapa(ctx, SicUtil.MAPA_UNIDADE);
        Map<String, Integer> mapaNcm        = mapa(ctx, SicUtil.MAPA_NCM);
        Map<String, Integer> mapaCest       = mapa(ctx, SicUtil.MAPA_CEST);
        Map<String, Integer> mapaFabricante = mapa(ctx, SicUtil.MAPA_FABRICANTE);
        Map<String, Integer> mapaFornecedor = mapa(ctx, SicUtil.MAPA_FORNECEDOR);
        Map<String, String>  setores        = SicUtil.setoresPorControle(ctx);

        boolean simples = ehSimples(ctx);
        Map<String, Integer> csts = cstsDoRegime(my, simples);
        Integer cstPadrao = csts.get(simples ? CSOSN_PADRAO : CST_PADRAO);
        LOG.info("[SicProdutoStep] regime=" + (simples ? "SIMPLES" : "NORMAL")
               + " | padrao id_cst=" + cstPadrao + " (" + (simples ? CSOSN_PADRAO : CST_PADRAO) + ")");

        int ins = 0, ign = 0, err = 0;
        PreparedStatement pst = null;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.produto(codigo_barras, codigo, referencia, nome, "
                + "preco_custo, preco_compra, custo_medio, preco_venda, estoque, estoque_minimo, "
                + "comissao, peso_bruto, peso_liquido, pode_balanca, pode_fracionado, "
                + "trib_genero, id_unidade, id_ncm, id_cest, id_categoria, id_fabricante, "
                + "id_fornecedor, id_cst, id_cfop, id_empresa) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,0,?,?,'N','N',?,?,?,?,?,?,?,?,?," + ID_EMPRESA + ")");

            for (Map<String, Object> r : SicUtil.produtos(ctx)) {
                String nome = SicUtil.upper(r, "Produto");
                if (nome.isEmpty()) { ign++; continue; }

                String codigo = SicUtil.txt(r, "Codigo");
                String barras = ehCodigoDeBarras(codigo) ? codigo : "";
                String ncm = SicUtil.normNcm(SicUtil.txt(r, "CodIPI"));
                String cest = SicUtil.normCest(SicUtil.txt(r, "CEST"));
                String setor = setores.get(SicUtil.chave(r, "LkSetor"));

                Integer idCst = csts.get(codigoCst(SicUtil.txt(r, "CST")));
                if (idCst == null) idCst = cstPadrao;

                try {
                    pst.setString(1, fit(barras, BARRAS_MAX));
                    pst.setString(2, fit(codigo, 20));
                    pst.setString(3, fit(referencia(r, codigo), 20));
                    pst.setString(4, fit(nome, 120));
                    pst.setDouble(5, SicUtil.num(r, "PrecoCusto"));
                    pst.setDouble(6, SicUtil.num(r, "PrecoCusto"));
                    pst.setDouble(7, SicUtil.num(r, "CustoMedio"));
                    pst.setDouble(8, SicUtil.num(r, "PrecoVenda"));
                    pst.setDouble(9, SicUtil.num(r, "Quantidade"));
                    pst.setDouble(10, SicUtil.num(r, "EstMinimo"));
                    pst.setDouble(11, SicUtil.num(r, "PesoBruto"));
                    pst.setDouble(12, SicUtil.num(r, "PesoLiq"));
                    pst.setString(13, genero(ncm));
                    setIdOuNulo(pst, 14, mapaUnidade.get(SicUnidadeStep.normalizar(SicUtil.txt(r, "Unidade"))));
                    setIdOuNulo(pst, 15, mapaNcm.get(ncm));
                    setIdOuNulo(pst, 16, mapaCest.get(cest));
                    setIdOuNulo(pst, 17, setor == null ? null : mapaCategoria.get(setor));
                    setIdOuNulo(pst, 18, mapaFabricante.get(
                            SicUtil.limparFabricante(SicUtil.txt(r, "Fabricante"))));
                    setIdOuNulo(pst, 19, mapaFornecedor.get(SicUtil.chave(r, "LkFornec")));
                    setIdOuNulo(pst, 20, idCst);
                    pst.setInt(21, cest.isEmpty() ? CFOP_PADRAO : CFOP_ST);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[SicProdutoStep] " + nome + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto " + nome + " -> " + e.getMessage());
                    err++;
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

    // ── Regras ──────────────────────────────────────────────────────────────

    /**
     * Se o código serve como código de barras.
     *
     * <p>Vale o que tem cara de GTIN: só dígitos, com 8, 12, 13 ou 14 posições, ou qualquer
     * coisa que comece com 789 (o prefixo brasileiro, que é o teste do script manual). O
     * sequencial de 6 dígitos do SIC não passa em nenhum dos dois.
     */
    static boolean ehCodigoDeBarras(String codigo) {
        String c = codigo == null ? "" : codigo.trim();
        if (c.isEmpty() || !c.matches("[0-9]+")) return false;
        if (c.replace("0", "").isEmpty()) return false;
        if (c.startsWith("789")) return true;
        int n = c.length();
        return n == 8 || n == 12 || n == 13 || n == 14;
    }

    /** A referência é o código interno, quando ele diz algo diferente do código. */
    static String referencia(Map<String, Object> r, String codigo) {
        String interno = SicUtil.txt(r, "CodInterno");
        return interno.equals(codigo) ? "" : interno;
    }

    /** O gênero fiscal são os 2 primeiros dígitos do NCM. */
    static String genero(String ncm) {
        return ncm.length() >= 2 ? ncm.substring(0, 2) : "";
    }

    /**
     * O código tributário da origem, sem o zero de enfeite.
     *
     * <p>O SIC grava o CSOSN com uma posição a mais em algumas versões ({@code 0102}); o
     * script manual resolvia com {@code substring(cst, 2, 3)}. Aqui, código de 4 posições
     * perde a primeira (que é a origem da mercadoria) e o resto passa inteiro.
     */
    static String codigoCst(String bruto) {
        String s = (bruto == null ? "" : bruto).replaceAll("[^0-9]", "");
        if (s.isEmpty()) return "";
        if (s.length() == 4) return s.substring(1);
        return s;
    }

    private static void setIdOuNulo(PreparedStatement pst, int pos, Integer id) throws SQLException {
        if (id == null) pst.setNull(pos, java.sql.Types.INTEGER);
        else pst.setInt(pos, id.intValue());
    }

    private static boolean ehSimples(MigracaoContext ctx) {
        String regime = ctx.getConfig().getRegimeTributario();
        return regime == null || regime.trim().isEmpty()
            || regime.trim().toUpperCase().startsWith("SIMPLES");
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Integer> mapa(MigracaoContext ctx, String chave) {
        Object o = ctx.get(chave);
        return o instanceof Map ? (Map<String, Integer>) o : new HashMap<String, Integer>();
    }

    /** Os CSTs/CSOSNs da tabela do regime, por código tributário. */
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

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto", "rollback produto");
    }
}

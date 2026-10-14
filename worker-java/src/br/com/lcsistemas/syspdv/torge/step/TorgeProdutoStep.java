package br.com.lcsistemas.syspdv.torge.step;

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
 * TORGE ({@code PRODUTO} do SQLite) &rarr; {@code lc_sistemas.produto}.
 *
 * <p><b>O SQLite manda, o relatório completa.</b> O banco do PDV tem o produto inteiro, com a
 * tributação que raramente vem completa: NCM e CSOSN em 100% dos 7.604, CFOP em 100%, PIS e
 * COFINS em 100%, CEST em 3.949. O que ele <b>não</b> tem é o <b>preço de custo</b> — esse só
 * existe no relatório de produtos em CSV, e entra aqui casado pelo código. Sem o CSV no ZIP o
 * produto migra do mesmo jeito, só com custo zero.
 *
 * <p><b>Tributação da origem, dentro da tabela do regime.</b> O {@code CSTCSOSN} do TORGE vem
 * preenchido ('400' em 7.596, '102' em 8) e é usado quando existe na tabela do regime
 * escolhido na tela (B para SIMPLES, A para NORMAL); quando não existe, entra o padrão do
 * regime. A {@code ORIGEM} da mercadoria vem <b>vazia</b> nos 7.604 e cai para 0 (nacional).
 *
 * <p><b>Sem categoria.</b> O TORGE não traz grupo nem no SQLite nem no relatório — o
 * cabeçalho do relatório mostra um filtro "TODOS OS GRUPOS", então o dado existe no sistema
 * online, mas não em nada do que é exportado. Todo produto entra sem categoria.
 *
 * <p><b>Sobre o estoque:</b> a {@code QUANTIDADE} é migrada como está, mas 6.148 dos 7.604 do
 * banco de referência estão <b>negativos</b> (soma de −1,43 milhão) — é loja que nunca deu
 * entrada de mercadoria. O ajuste geral do migrador zera estoque negativo, então na prática a
 * maior parte do catálogo entra zerada.
 */
public class TorgeProdutoStep extends StepBase {

    private static final int AUTO_INCREMENT_INICIAL = 100000;
    /** CFOP de venda tributada normal. */
    private static final int CFOP_PADRAO = 289;
    /** CFOP de venda com substituição tributária. */
    private static final int CFOP_ST = 355;

    @Override public String getNome() { return "ProdutoStep"; }

    @SuppressWarnings("unchecked")
    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = " + AUTO_INCREMENT_INICIAL,
                   "reset AI produto");

        boolean simples = !"NORMAL".equalsIgnoreCase(ctx.getConfig().getRegimeTributario());
        Map<String, Integer> cstsDoRegime = cstsDoRegime(my, simples);
        Integer cstPadrao = cstsDoRegime.get(simples ? "102" : "00");

        Map<String, Integer> mUnid = (Map<String, Integer>) mapa(ctx, TorgeUtil.MAPA_UNIDADE);
        Map<String, Integer> mNcm  = (Map<String, Integer>) mapa(ctx, TorgeUtil.MAPA_NCM);
        Map<String, Integer> mCest = (Map<String, Integer>) mapa(ctx, TorgeUtil.MAPA_CEST);

        Map<String, double[]> custos = TorgeUtil.custos(TorgeUtil.pasta(ctx).produtos());
        LOG.info("[TorgeProdutoStep] regime=" + (simples ? "SIMPLES" : "NORMAL")
            + " | custo vindo do relatorio para " + custos.size() + " produto(s).");

        String agora = new java.sql.Timestamp(System.currentTimeMillis()).toString();
        int ins = 0, ign = 0, err = 0, comCusto = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT CODIGO, DESCRICAO, BARRAS, UNIDADE, NCM, CEST, PRECO, PRECOATACADO, "
                + "QUANTIDADE, SALDOIDEAL, CSTCSOSN, ORIGEM, CFOP, PISCST, COFINSCST, "
                + "PESAVEL, VENDEFRACIONADO, ATIVO, CODREFERENCIA, LOCALIZACAO, "
                + "DESCRICAOCOMPLEMENTAR FROM PRODUTO");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.produto(codigo, codigo_barras, referencia, nome, "
                + "descricao, estoque, estoque_minimo, preco_custo, custo_medio, preco_venda, "
                + "preco_venda2, trib_genero, origem_produto, pode_balanca, pode_fracionado, "
                + "local, trib_pissaida, trib_cofinssaida, datahora_cadastro, ativo, "
                + "id_unidade, id_ncm, id_cest, id_cst, id_cfop, id_empresa) "
                + "VALUES (?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, "
                + ID_EMPRESA + ")");

            while (rs.next()) {
                String nome = txt(rs, "DESCRICAO").toUpperCase();
                if (nome.isEmpty()) { ign++; continue; }

                String codigo = txt(rs, "CODIGO");
                String ncm = soDigitos(txt(rs, "NCM"), 8);
                String cest = soDigitos(txt(rs, "CEST"), 7);
                String csosn = txt(rs, "CSTCSOSN");
                Integer idCst = cstsDoRegime.get(csosn);
                if (idCst == null) idCst = cstPadrao;
                double[] custo = custos.get(codigo);
                if (custo != null) comCusto++;
                boolean balanca = rs.getInt("PESAVEL") == 1;

                try {
                    pst.setString(1,  fit(codigo, 50));
                    pst.setString(2,  fit(txt(rs, "BARRAS"), 15));
                    pst.setString(3,  fit(txt(rs, "CODREFERENCIA"), 50));
                    pst.setString(4,  fit(nome, 250));
                    pst.setString(5,  fit(txt(rs, "DESCRICAOCOMPLEMENTAR"), 250));
                    pst.setDouble(6,  rs.getDouble("QUANTIDADE"));
                    pst.setDouble(7,  rs.getDouble("SALDOIDEAL"));
                    pst.setDouble(8,  custo != null ? custo[0] : 0.0);
                    pst.setDouble(9,  custo != null ? custo[1] : 0.0);
                    pst.setDouble(10, rs.getDouble("PRECO"));
                    pst.setDouble(11, rs.getDouble("PRECOATACADO"));
                    pst.setString(12, ncm.length() >= 2 ? ncm.substring(0, 2) : "");
                    pst.setString(13, origemDe(txt(rs, "ORIGEM")));
                    pst.setString(14, balanca ? "S" : "N");
                    pst.setString(15, rs.getInt("VENDEFRACIONADO") == 1 ? "S" : "N");
                    pst.setString(16, fit(txt(rs, "LOCALIZACAO"), 80));
                    pst.setString(17, fit(txt(rs, "PISCST"), 3));
                    pst.setString(18, fit(txt(rs, "COFINSCST"), 3));
                    pst.setString(19, agora);
                    pst.setString(20, rs.getInt("ATIVO") == 1 ? "1" : "0");
                    setIntOrNull(pst, 21, mUnid.get(txt(rs, "UNIDADE").toUpperCase()));
                    setIntOrNull(pst, 22, ncm.isEmpty() ? null : mNcm.get(ncm));
                    setIntOrNull(pst, 23, cest.isEmpty() ? null : mCest.get(cest));
                    setIntOrNull(pst, 24, idCst);
                    pst.setInt(25, cest.isEmpty() ? CFOP_PADRAO : CFOP_ST);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[TorgeProdutoStep] CODIGO=" + codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto CODIGO=" + codigo + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ex) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo PRODUTO: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[TorgeProdutoStep] " + comCusto + " de " + ins + " produto(s) com preco de custo.");
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** Texto do SQLite, nunca nulo. */
    static String txt(ResultSet rs, String col) {
        try {
            String v = rs.getString(col);
            return v == null ? "" : v.trim();
        } catch (SQLException e) {
            return "";
        }
    }

    /** Só os dígitos, e só quando o comprimento for o esperado. */
    static String soDigitos(String bruto, int tamanho) {
        String s = (bruto == null ? "" : bruto).replaceAll("[^0-9]", "");
        if (s.length() != tamanho) return "";
        return s.replaceAll("0", "").isEmpty() ? "" : s;
    }

    /** A origem da mercadoria vem vazia no TORGE; vazio é 0 (nacional). */
    static String origemDe(String bruto) {
        String s = bruto == null ? "" : bruto.trim();
        return s.isEmpty() ? "0" : s.substring(0, 1);
    }

    /**
     * Os códigos de situação tributária da tabela do regime.
     *
     * @param simples SIMPLES usa a tabela B (CSOSN); NORMAL usa a A (CST)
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

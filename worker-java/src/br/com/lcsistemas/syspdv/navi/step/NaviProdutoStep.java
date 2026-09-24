package br.com.lcsistemas.syspdv.navi.step;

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
 * NAVI ({@code produto} + {@code prod_cod_barras}) &rarr; {@code lc_sistemas.produto}.
 *
 * <p>SCRIPT: {@code auto_increment = 100000}, {@code where length(trim(descricao))>=1}.
 *
 * <p><b>Código de barras.</b> O script faz a dança em três tempos — o primeiro código vai para
 * {@code referencia}, a linha correspondente é apagada de {@code prod_cod_barras} e o que
 * sobrar entra no {@code codigo_barras} pelo LEFT JOIN. Depois vem a correção: se o produto
 * ficou sem {@code codigo_barras} e a {@code referencia} é um EAN de verdade
 * ({@code like '789%'} com até 14 dígitos), ela vira o código de barras e a referência esvazia.
 * Aqui isso acontece em memória, produto a produto, sem ALTER/DELETE na origem — que é
 * somente leitura. Na base de referência todo produto tem exatamente um código.
 *
 * <p><b>Tributação.</b> A origem guarda CSOSN em {@code cst_icms} (102 e 500 na base de
 * referência, além de 237 produtos sem nada). No SIMPLES vale a cascata do script; no NORMAL
 * o CSOSN é traduzido para o CST da tabela A. CFOP de ST para 60/500.
 */
public class NaviProdutoStep extends StepBase {

    /** SCRIPT: o primeiro produto do LC nasce em 100000. */
    private static final int AUTO_INCREMENT_INICIAL = 100000;
    private static final int CFOP_ST     = 355;
    private static final int CFOP_PADRAO = 289;

    /** SCRIPT: a referência só vira código de barras se for EAN mesmo. */
    private static final String PREFIXO_EAN = "789";
    private static final int    EAN_TAMANHO_MAX = 14;

    @Override public String getNome() { return "ProdutoStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection sq = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = " + AUTO_INCREMENT_INICIAL,
                   "reset AI produto");

        boolean simples = !"NORMAL".equalsIgnoreCase(ctx.getConfig().getRegimeTributario());
        Map<String, Integer> mapaCst = carregarCst(my, simples ? "B" : "A");

        Map<String, Integer> mapaNcm  = ctx.getMapaNcm();
        Map<String, Integer> mapaCest = ctx.getMapaCest();
        Map<String, Integer> mapaUnid = mapaTexto(ctx, NaviUnidadeStep.CHAVE_MAPA);
        Map<String, Integer> mapaCat  = mapaTexto(ctx, NaviCategoriaStep.CHAVE_MAPA);
        Map<String, Integer> mapaSub  = mapaTexto(ctx, NaviSubcategoriaStep.CHAVE_MAPA);
        Map<String, List<String>> barras = carregarBarras(sq);

        LOG.info("[NaviProdutoStep] regime=" + (simples ? "SIMPLES" : "NORMAL")
            + " | produtos com codigo de barras=" + barras.size());

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = sq.createStatement();
            rs = st.executeQuery(
                "SELECT id_produto, data_hora_criado, descricao, descricao_detalhada, "
                + "id_prod_unidade, id_prod_subgrupo, id_prod_grupo, preco_custo, preco_venda, "
                + "qtd_estoque, qtd_estoque_minimo, cst_icms, cst_pis_cofins, ncm, cest, "
                + "origem_mercadoria, codigo_produto FROM produto");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.produto(datahora_cadastro, nome, codigo_barras, "
                + "referencia, preco_custo, preco_venda, estoque, estoque_minimo, trib_pissaida, "
                + "trib_cofinssaida, origem_produto, codigo, descricao, id_unidade, "
                + "id_subcategoria, id_categoria, id_cst, id_cfop, id_ncm, id_cest, id_empresa) "
                + "VALUES (?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, " + ID_EMPRESA + ")");

            while (rs.next()) {
                String nome = NaviUtil.txt(rs.getString("descricao"));
                if (nome.isEmpty()) { ign++; continue; }

                String idProduto = NaviUtil.txt(rs.getString("id_produto"));
                String[] codRef  = resolverBarras(barras.get(idProduto));

                String ncm  = NaviNcmStep.norm(rs.getString("ncm"));
                String cest = NaviCestStep.norm(rs.getString("cest"));
                String pisCofins = NaviUtil.txt(rs.getString("cst_pis_cofins"));

                Integer idNcm  = ncm.isEmpty()  ? null : mapaNcm.get(ncm);
                Integer idCest = cest.isEmpty() ? null : mapaCest.get(cest);
                Integer idUnid = mapaUnid.get(NaviUtil.txt(rs.getString("id_prod_unidade")));
                Integer idCat  = mapaCat.get(NaviUtil.txt(rs.getString("id_prod_grupo")));
                Integer idSub  = mapaSub.get(NaviUtil.txt(rs.getString("id_prod_subgrupo")));

                String cstOrigem = NaviUtil.txt(rs.getString("cst_icms"));
                int[] cstCfop = simples ? resolverSimples(cstOrigem, mapaCst)
                                        : resolverNormal(cstOrigem, mapaCst);

                try {
                    pst.setString(1,  NaviUtil.dataHora(rs, "data_hora_criado"));
                    pst.setString(2,  fit(nome, 250));
                    pst.setString(3,  fit(codRef[0], 15));
                    pst.setString(4,  fit(codRef[1], 50));
                    pst.setDouble(5,  numBR(rs, "preco_custo"));
                    pst.setDouble(6,  numBR(rs, "preco_venda"));
                    pst.setDouble(7,  numBR(rs, "qtd_estoque"));
                    pst.setDouble(8,  numBR(rs, "qtd_estoque_minimo"));
                    pst.setString(9,  fit(pisCofins, 2));
                    pst.setString(10, fit(pisCofins, 2));
                    pst.setString(11, fit(NaviUtil.txt(rs.getString("origem_mercadoria")), 1));
                    pst.setString(12, fit(NaviUtil.txt(rs.getString("codigo_produto")), 50));
                    pst.setString(13, fit(NaviUtil.txt(rs.getString("descricao_detalhada")), 250));
                    setIntOrNull(pst, 14, idUnid);
                    setIntOrNull(pst, 15, idSub);
                    setIntOrNull(pst, 16, idCat);
                    setIntOrNull(pst, 17, cstCfop[0] > 0 ? Integer.valueOf(cstCfop[0]) : null);
                    pst.setInt(18, cstCfop[1]);
                    setIntOrNull(pst, 19, idNcm);
                    setIntOrNull(pst, 20, idCest);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[NaviProdutoStep] produto=" + nome + ": " + e.getMessage());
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

    // ── código de barras ─────────────────────────────────────────────────────

    /** {@code id_produto → códigos de barras vivos}, na ordem de cadastro. */
    private Map<String, List<String>> carregarBarras(Connection sq) {
        Map<String, List<String>> mapa = new HashMap<String, List<String>>();
        Statement st = null; ResultSet rs = null;
        try {
            st = sq.createStatement();
            rs = st.executeQuery("SELECT id_produto, codigo_barra, data_hora_deletado "
                + "FROM prod_cod_barras ORDER BY data_hora_criado");
            while (rs.next()) {
                if (NaviUtil.deletado(rs, "data_hora_deletado")) continue;   // SCRIPT: delete
                String id  = NaviUtil.txt(rs.getString("id_produto"));
                String cod = NaviUtil.txt(rs.getString("codigo_barra"));
                if (id.isEmpty() || cod.isEmpty()) continue;                 // SCRIPT: codigo_barra <> ''
                List<String> lista = mapa.get(id);
                if (lista == null) { lista = new ArrayList<String>(); mapa.put(id, lista); }
                lista.add(cod);
            }
        } catch (SQLException e) {
            LOG.warning("[NaviProdutoStep] prod_cod_barras: " + e.getMessage());
        } finally { close(rs); close(st); }
        return mapa;
    }

    /**
     * Devolve {@code {codigo_barras, referencia}} pela regra do script.
     *
     * <p>O primeiro código é a referência; o segundo (quando existe) é o código de barras. Se
     * não houver segundo e a referência for EAN, ela sobe para o código de barras e a
     * referência fica vazia.
     */
    static String[] resolverBarras(List<String> codigos) {
        String referencia = (codigos == null || codigos.isEmpty()) ? "" : codigos.get(0);
        String codigo     = (codigos == null || codigos.size() < 2) ? "" : codigos.get(1);
        if (codigo.isEmpty() && ehEan(referencia)) {
            codigo = referencia;
            referencia = "";
        }
        return new String[]{ codigo, referencia };
    }

    /** SCRIPT: {@code referencia like '789%' and length(referencia) <= 14}. */
    private static boolean ehEan(String v) {
        return v != null && v.startsWith(PREFIXO_EAN) && v.length() <= EAN_TAMANHO_MAX;
    }

    // ── tributação ───────────────────────────────────────────────────────────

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

    /**
     * SIMPLES (tabela 'B'): a cascata do script — o que não existir na tabela de CST cai em 102;
     * 0/10/20 viram 102, 40/50/51 viram 300, 60 vira 500 e 90 vira 900.
     */
    static int[] resolverSimples(String cstOrigem, Map<String, Integer> mapaCstB) {
        String v = normalizar(cstOrigem);
        String alvo;
        if (v.isEmpty() || v.equals("0") || v.equals("10") || v.equals("20")) alvo = "102";
        else if (v.equals("40") || v.equals("50") || v.equals("51"))          alvo = "300";
        else if (v.equals("60"))                                             alvo = "500";
        else if (v.equals("90"))                                             alvo = "900";
        else                                                                 alvo = v;
        if (!mapaCstB.containsKey(alvo)) alvo = "102";
        Integer id = mapaCstB.get(alvo);
        return new int[]{ id != null ? id.intValue() : -1, cfop(alvo) };
    }

    /**
     * NORMAL (tabela 'A'): a origem é de cliente do Simples, então o valor guardado é CSOSN —
     * traduz de volta para CST (500→60, 300→40, 400→41, resto→00). Um CST de verdade que já
     * exista na tabela A passa direto.
     */
    static int[] resolverNormal(String cstOrigem, Map<String, Integer> mapaCstA) {
        String v = normalizar(cstOrigem);
        String alvo;
        if (v.equals("500") || v.equals("60"))                   alvo = "60";
        else if (v.equals("300") || v.equals("40"))              alvo = "40";
        else if (v.equals("400") || v.equals("41"))              alvo = "41";
        else if (v.length() <= 2 && mapaCstA.containsKey(pad2(v))) alvo = pad2(v);
        else                                                     alvo = "00";
        if (!mapaCstA.containsKey(alvo)) alvo = "00";
        Integer id = mapaCstA.get(alvo);
        return new int[]{ id != null ? id.intValue() : -1, cfop(alvo) };
    }

    /** SCRIPT: {@code case cst_icms when 60 then 355 when 500 then 355 else 289 end}. */
    private static int cfop(String alvo) {
        return ("500".equals(alvo) || "60".equals(alvo)) ? CFOP_ST : CFOP_PADRAO;
    }

    /** Só dígitos, sem zeros à esquerda ('060' → '60', '000' → ''). */
    static String normalizar(String raw) {
        if (raw == null) return "";
        String v = raw.trim().replaceAll("[^0-9]", "");
        int i = 0;
        while (i < v.length() && v.charAt(i) == '0') i++;
        return v.substring(i);
    }

    private static String pad2(String v) {
        return v.isEmpty() ? "00" : (v.length() == 1 ? "0" + v : v);
    }

    // ── auxiliares ───────────────────────────────────────────────────────────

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

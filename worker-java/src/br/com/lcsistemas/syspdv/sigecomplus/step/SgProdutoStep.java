package br.com.lcsistemas.syspdv.sigecomplus.step;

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
 * SIGECOM PLUS ({@code produto} ⋈ {@code produtoi}, ou {@code pdvproduto}) &rarr;
 * {@code lc_sistemas.produto}.
 *
 * <p><b>Servidor.</b> O cadastro está em {@code produto} e o que é por loja — preço de venda,
 * preço promocional, atacado, saldo, estoque mínimo/máximo e localização — em {@code produtoi}.
 * O join é {@code produtoi.lkproduto = produto.codigo}.
 *
 * <p><b>PDV.</b> Tudo numa tabela só ({@code pdvproduto}): preço é {@code valoravista}, a
 * alíquota de ICMS vem pronta na coluna {@code icms} e não há tabela de tributação — o produto
 * sai com o CST padrão do regime.
 *
 * <p><b>Tributação (servidor).</b> O produto aponta para uma regra de ICMS
 * ({@code c_icms → icms}), que traz as duas colunas: {@code csosn} (com decimais,
 * "102.000") e {@code cst} ("000", "040", "060"). No Simples vale o CSOSN — que é o que o
 * script novo do setor usa, e resolve o caso do ISENTO: pelo caminho antigo, do {@code cst},
 * o "040" não existe na tabela de CSOSN e os 24 produtos isentos do banco de referência
 * ficariam <b>sem tributação nenhuma</b>. No Normal vale o CST.
 *
 * <p><b>Código do produto.</b> O script força {@code produto.id = codigo} da origem; aqui o
 * código vai para a coluna {@code codigo} e o id é do LC (AUTO_INCREMENT 100000), como em todo
 * o resto do migrador — id de produto é do destino, não da origem.
 */
public class SgProdutoStep extends StepBase {

    private static final int AUTO_INCREMENT_INICIAL = 100000;
    private static final int CFOP_ST     = 355;
    private static final int CFOP_PADRAO = 289;

    private static final String CSOSN_PADRAO = "102";
    private static final String CST_PADRAO   = "00";

    @Override public String getNome() { return "ProdutoStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = " + AUTO_INCREMENT_INICIAL,
                   "reset AI produto");

        boolean simples = !"NORMAL".equalsIgnoreCase(ctx.getConfig().getRegimeTributario());
        boolean pdv = SgEsquema.ehPdv(ctx, pg);
        Map<String, Integer> mapaCst = carregarCst(my, simples ? "B" : "A");

        LOG.info("[SgProdutoStep] modo=" + (pdv ? "PDV" : "SERVIDOR")
            + " | regime=" + (simples ? "SIMPLES" : "NORMAL"));

        int ins = pdv ? migrarPdv(ctx, pg, my, mapaCst, simples)
                      : migrarServidor(ctx, pg, my, mapaCst, simples);
        LOG.info("[SgProdutoStep] " + ins + " produto(s).");
    }

    // ── servidor ─────────────────────────────────────────────────────────────

    private int migrarServidor(MigracaoContext ctx, Connection pg, Connection my,
                               Map<String, Integer> mapaCst, boolean simples)
            throws MigracaoException {
        Map<String, Integer> mapaNcm  = ctx.getMapaNcm();
        Map<String, Integer> mapaCest = ctx.getMapaCest();
        Map<String, Integer> mapaUnid = mapaTexto(ctx, SgUnidadeStep.CHAVE_MAPA);
        Map<String, Integer> mapaCat  = mapaTexto(ctx, SgCategoriaStep.CHAVE_MAPA);
        Map<String, String[]> regras  = carregarIcms(ctx, pg);

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(
                "SELECT p.codigo, p.codbar, p.produto, p.precocusto, p.customedio, p.comiavista, "
                + "p.pesobruto, p.pesoliquido, p.referen, p.ativo, p.fracionado, p.ncm, p.cest, "
                + "p.unidade, p.lksetor, p.c_icms, "
                + "i.precovenda, i.precovendap, i.precoataca, i.saldoatual, i.estmin, i.estmax, "
                + "i.localizar "
                + "FROM produto p LEFT JOIN produtoi i ON i.lkproduto = p.codigo "
                + "WHERE p.produto IS NOT NULL AND p.produto <> ''");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.produto(codigo, codigo_barras, nome, preco_custo, "
                + "preco_venda, preco_venda2, preco_venda3, estoque, estoque_minimo, estoque_max, "
                + "local, comissao, peso_bruto, peso_liquido, custo_medio, referencia, ativo, "
                + "pode_fracionado, pode_balanca, trib_genero, id_categoria, id_unidade, id_ncm, "
                + "id_cest, id_cst, id_cfop, id_empresa) "
                + "VALUES (?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?, "
                + ID_EMPRESA + ")");

            while (rs.next()) {
                String nome = SgUtil.txt(rs.getString("produto"));
                if (nome.isEmpty()) { ign++; continue; }

                String ncm  = SgUtil.ncm(rs.getString("ncm"));
                String cest = SgUtil.cest(rs.getString("cest"));
                boolean fracionado = "1".equals(SgUtil.txt(rs.getString("fracionado")));

                String[] regra = regras.get(SgUtil.txt(rs.getString("c_icms")));
                int[] cstCfop = resolver(regra, mapaCst, simples);

                try {
                    pst.setString(1,  fit(SgUtil.txt(rs.getString("codigo")), 50));
                    pst.setString(2,  fit(SgUtil.txt(rs.getString("codbar")), 15));
                    pst.setString(3,  fit(nome, 250));
                    pst.setDouble(4,  numBR(rs, "precocusto"));
                    pst.setDouble(5,  numBR(rs, "precovenda"));
                    pst.setDouble(6,  numBR(rs, "precovendap"));
                    pst.setDouble(7,  numBR(rs, "precoataca"));
                    pst.setDouble(8,  numBR(rs, "saldoatual"));
                    pst.setDouble(9,  numBR(rs, "estmin"));
                    pst.setDouble(10, numBR(rs, "estmax"));
                    pst.setString(11, fit(SgUtil.txt(rs.getString("localizar")), 30));
                    pst.setDouble(12, numBR(rs, "comiavista"));
                    pst.setDouble(13, numBR(rs, "pesobruto"));
                    pst.setDouble(14, numBR(rs, "pesoliquido"));
                    pst.setDouble(15, numBR(rs, "customedio"));
                    pst.setString(16, fit(SgUtil.txt(rs.getString("referen")), 50));
                    pst.setString(17, SgUtil.ativoSN(rs.getString("ativo")) ? "1" : "0");
                    pst.setString(18, fracionado ? "S" : "N");
                    pst.setString(19, fracionado ? "S" : "N");
                    pst.setString(20, fit(ncm.length() >= 2 ? ncm.substring(0, 2) : "", 3));
                    setIntOrNull(pst, 21, mapaCat.get(SgUtil.txt(rs.getString("lksetor"))));
                    setIntOrNull(pst, 22, mapaUnid.get(SgUtil.unidade(rs.getString("unidade"))));
                    setIntOrNull(pst, 23, ncm.isEmpty()  ? null : mapaNcm.get(ncm));
                    setIntOrNull(pst, 24, cest.isEmpty() ? null : mapaCest.get(cest));
                    setIntOrNull(pst, 25, cstCfop[0] > 0 ? Integer.valueOf(cstCfop[0]) : null);
                    pst.setInt(26, cstCfop[1]);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[SgProdutoStep] " + nome + ": " + e.getMessage());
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
        return ins;
    }

    // ── PDV ──────────────────────────────────────────────────────────────────

    private int migrarPdv(MigracaoContext ctx, Connection pg, Connection my,
                          Map<String, Integer> mapaCst, boolean simples)
            throws MigracaoException {
        Map<String, Integer> mapaNcm  = ctx.getMapaNcm();
        Map<String, Integer> mapaCest = ctx.getMapaCest();
        Map<String, Integer> mapaUnid = mapaTexto(ctx, SgUnidadeStep.CHAVE_MAPA);
        int[] cstCfop = resolver(null, mapaCst, simples);   // sem tabela de ICMS no PDV

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(
                "SELECT codigo, codbar, produto, referencia, valoravista, icms, precocusto, "
                + "unidade, ncm, cest FROM pdvproduto WHERE produto IS NOT NULL AND produto <> ''");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.produto(codigo, codigo_barras, nome, descricao, "
                + "referencia, preco_venda, trib_icmsaliqsaida, preco_custo, id_unidade, id_ncm, "
                + "id_cest, id_cst, id_cfop, id_empresa) "
                + "VALUES (?,?,?,?,?, ?,?,?,?,?, ?,?, ?, " + ID_EMPRESA + ")");

            while (rs.next()) {
                String nome = SgUtil.txt(rs.getString("produto"));
                if (nome.isEmpty()) { ign++; continue; }

                String ncm  = SgUtil.ncm(rs.getString("ncm"));
                String cest = SgUtil.cest(rs.getString("cest"));

                try {
                    pst.setString(1, fit(SgUtil.txt(rs.getString("codigo")), 50));
                    pst.setString(2, fit(SgUtil.txt(rs.getString("codbar")), 15));
                    pst.setString(3, fit(nome, 250));
                    pst.setString(4, fit(nome, 250));
                    pst.setString(5, fit(SgUtil.txt(rs.getString("referencia")), 50));
                    pst.setDouble(6, numBR(rs, "valoravista"));
                    pst.setDouble(7, numBR(rs, "icms"));
                    pst.setDouble(8, numBR(rs, "precocusto"));
                    setIntOrNull(pst, 9,  mapaUnid.get(SgUtil.unidade(rs.getString("unidade"))));
                    setIntOrNull(pst, 10, ncm.isEmpty()  ? null : mapaNcm.get(ncm));
                    setIntOrNull(pst, 11, cest.isEmpty() ? null : mapaCest.get(cest));
                    setIntOrNull(pst, 12, cstCfop[0] > 0 ? Integer.valueOf(cstCfop[0]) : null);
                    pst.setInt(13, cstCfop[1]);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[SgProdutoStep/PDV] " + nome + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto " + nome + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo pdvproduto: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
        return ins;
    }

    // ── tributação ───────────────────────────────────────────────────────────

    /** {@code icms.codigo → {csosn, cst}}. */
    private Map<String, String[]> carregarIcms(MigracaoContext ctx, Connection pg) {
        Map<String, String[]> mapa = new HashMap<String, String[]>();
        if (!SgEsquema.tem(ctx, pg, "icms")) return mapa;
        Statement st = null; ResultSet rs = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery("SELECT codigo, csosn, cst FROM icms");
            while (rs.next()) {
                mapa.put(SgUtil.txt(rs.getString(1)),
                    new String[]{ SgUtil.semDecimal(rs.getString(2)),
                                  SgUtil.semDecimal(rs.getString(3)) });
            }
        } catch (SQLException e) {
            LOG.warning("[SgProdutoStep] tabela icms: " + e.getMessage());
        } finally { close(rs); close(st); }
        return mapa;
    }

    /**
     * {@code {id_cst, cfop}} para a regra de ICMS do produto.
     *
     * <p>SIMPLES: o CSOSN da regra; sem regra ou fora da tabela, 102. NORMAL: o CST da regra
     * (com dois dígitos); fora da tabela, 00. CFOP de ST para 500/60.
     */
    static int[] resolver(String[] regra, Map<String, Integer> mapaCst, boolean simples) {
        String alvo;
        if (simples) {
            String csosn = regra != null ? regra[0] : "";
            if (csosn.isEmpty() && regra != null) csosn = csosnDoCst(regra[1]);
            alvo = escadaSimples(csosn);
            if (!mapaCst.containsKey(alvo)) alvo = CSOSN_PADRAO;
        } else {
            String cst = regra != null ? regra[1] : "";
            alvo = escadaNormal(cst);
            if (!mapaCst.containsKey(alvo)) alvo = CST_PADRAO;
        }
        Integer id = mapaCst.get(alvo);
        return new int[]{ id != null ? id.intValue() : -1,
                          ("500".equals(alvo) || "60".equals(alvo)) ? CFOP_ST : CFOP_PADRAO };
    }

    /**
     * SCRIPT (bloco SIMPLES): {@code 0/10/20 → 102, 40/50/51 → 300, 60 → 500, 90 → 900}; o que
     * não estiver na tabela de CSOSN cai em 102. Vazio é o CSOSN "000" da origem, que o script
     * também joga em 102.
     */
    static String escadaSimples(String csosn) {
        String v = csosn == null ? "" : csosn;
        if (v.isEmpty() || v.equals("10") || v.equals("20"))         return "102";
        if (v.equals("40") || v.equals("50") || v.equals("51"))      return "300";
        if (v.equals("60"))                                          return "500";
        if (v.equals("90"))                                          return "900";
        return v;
    }

    /**
     * SCRIPT (bloco NORMAL): {@code 400 → 41, 500 → 60, 102 → 00}; o resto entra como veio, com
     * dois dígitos, e o que não estiver na tabela de CST cai em 00. Os três primeiros casos são
     * a instalação que gravou CSOSN na coluna de CST — sem essa tradução o produto perderia a
     * substituição tributária e viraria 00.
     */
    static String escadaNormal(String cst) {
        String v = cst == null ? "" : cst;
        if (v.isEmpty() || v.equals("102")) return "00";
        if (v.equals("400"))                return "41";
        if (v.equals("500"))                return "60";
        return v.length() == 1 ? "0" + v : v;
    }

    /** SCRIPT antigo (quando a regra não traz CSOSN): 000→102, 060→500, 041→400. */
    static String csosnDoCst(String cst) {
        if (cst == null || cst.isEmpty()) return "";        // "000" já vem vazio de semDecimal
        if (cst.equals("60")) return "500";
        if (cst.equals("41")) return "400";
        return cst;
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

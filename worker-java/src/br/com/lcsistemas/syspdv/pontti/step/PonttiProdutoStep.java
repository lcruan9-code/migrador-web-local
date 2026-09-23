package br.com.lcsistemas.syspdv.pontti.step;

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
 * PONTTI ({@code produto}) → {@code lc_sistemas.produto}.
 *
 * <p>SCRIPT: {@code insert into lc_sistemas.produto(nome, descricao, preco_venda, codigo,
 * preco_custo, codigo_barras, trib_icmsaliqsaida, trib_pissaida, trib_pisaliqsaida,
 * trib_cofinssaida, trib_cofinsaliqsaida, trib_ipisaida, trib_ipialiqsaida, id_*, id_empresa)
 * select titulo, descricao, preco1, codigo, custo, codigo_barras, aliquota, cst_pis,
 * aliquota_pis, cst_cofins, aliquota_cofins, cst_ipi, ... where length(titulo)>=1}, com
 * {@code auto_increment = 100000}.
 *
 * <p><b>Uma correção sobre o script:</b> lá o {@code trib_ipialiqsaida} recebe
 * {@code aliquota_pis} — a mesma coluna que já tinha ido para o PIS. A origem tem
 * {@code Aliquota_Ipi}, e é ela que entra aqui; repetir a alíquota do PIS no IPI seria gravar
 * imposto errado.
 *
 * <p><b>Estoque não entra</b> — e isso foi medido, não assumido: os 576 produtos têm
 * {@code Estoque_Atual = 0}. Por isso o script também não migra estoque.
 *
 * <p><b>Tributação por regime.</b> Escada do script sobre {@code Codigo_ST}, que nesta base
 * vale 102 (427), 500 (123), 202 (15), vazio (9), 10 e 40. CFOP de ST para 60/500.
 */
public class PonttiProdutoStep extends StepBase {

    private static final int AUTO_INCREMENT_INICIAL = 100000;

    private static final int CFOP_ST     = 355;
    private static final int CFOP_PADRAO = 289;

    @Override public String getNome() { return "ProdutoStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my     = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = " + AUTO_INCREMENT_INICIAL,
                   "reset AI produto");

        boolean simples = !"NORMAL".equalsIgnoreCase(ctx.getConfig().getRegimeTributario());
        boolean somenteAtivos = ctx.getConfig().isSomenteAtivos();
        Map<String, Integer> mapaCst = carregarCst(my, simples ? "B" : "A");

        Map<String, Integer> mapaNcm  = ctx.getMapaNcm();
        Map<String, Integer> mapaCest = ctx.getMapaCest();
        Map<String, Integer> mapaUnid = ctx.getMapaUnidade();
        Map<String, Integer> mapaCat  = mapaTexto(ctx, PonttiCategoriaStep.CHAVE_MAPA);
        Map<String, Integer> mapaForn = mapaTexto(ctx, PonttiFornecedorStep.CHAVE_MAPA);

        LOG.info("[PonttiProdutoStep] regime=" + (simples ? "SIMPLES" : "NORMAL")
            + " | somenteAtivos=" + somenteAtivos);

        int ins = 0, ign = 0, err = 0, inativos = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT Id, Titulo, Descricao, Codigo, Codigo_Barras, Preco1, Custo, Medida, "
                + "Id_Categoria_Produto, Id_Fornecedor, Ncm, Cest, Codigo_ST, Aliquota, "
                + "CST_Pis, Aliquota_Pis, CST_Cofins, Aliquota_Cofins, CST_Ipi, Aliquota_Ipi, "
                + "Ativo FROM produto");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.produto(nome, descricao, codigo, codigo_barras, "
                + "preco_venda, preco_custo, trib_icmsaliqsaida, trib_pissaida, trib_pisaliqsaida, "
                + "trib_cofinssaida, trib_cofinsaliqsaida, trib_ipisaida, trib_ipialiqsaida, "
                + "ativo, id_unidade, id_categoria, id_fornecedor, id_cst, id_cfop, id_ncm, "
                + "id_cest, id_empresa) "
                + "VALUES (?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?, " + ID_EMPRESA + ")");

            while (rs.next()) {
                String nome = PonttiUtil.txt(rs.getString("Titulo"));
                if (nome.isEmpty()) { ign++; continue; }   // SCRIPT: length(titulo)>=1

                boolean inativo = !"SIM".equalsIgnoreCase(PonttiUtil.txt(rs.getString("Ativo")));
                if (inativo) inativos++;
                if (inativo && somenteAtivos) { ign++; continue; }

                String ncm  = PonttiNcmStep.norm(rs.getString("Ncm"));
                String cest = PonttiCestStep.norm(rs.getString("Cest"));

                Integer idNcm  = ncm.isEmpty()  ? null : mapaNcm.get(ncm);
                Integer idCest = cest.isEmpty() ? null : mapaCest.get(cest);
                Integer idUnid = mapaUnid.get(PonttiUtil.chave(rs.getString("Medida")));
                Integer idCat  = mapaCat.get(PonttiUtil.txt(rs.getString("Id_Categoria_Produto")));
                Integer idForn = mapaForn.get(PonttiUtil.txt(rs.getString("Id_Fornecedor")));

                int[] cstCfop = simples
                    ? resolverSimples(rs.getString("Codigo_ST"), mapaCst)
                    : resolverNormal(rs.getString("Codigo_ST"), mapaCst);

                try {
                    pst.setString(1,  fit(nome, 250));
                    pst.setString(2,  fit(PonttiUtil.txt(rs.getString("Descricao")), 250));
                    pst.setString(3,  fit(PonttiUtil.txt(rs.getString("Codigo")), 50));
                    pst.setString(4,  fit(PonttiUtil.txt(rs.getString("Codigo_Barras")), 15));
                    pst.setDouble(5,  numBR(rs, "Preco1"));
                    pst.setDouble(6,  numBR(rs, "Custo"));
                    pst.setDouble(7,  numBR(rs, "Aliquota"));
                    pst.setString(8,  fit(PonttiUtil.txt(rs.getString("CST_Pis")), 2));
                    pst.setDouble(9,  numBR(rs, "Aliquota_Pis"));
                    pst.setString(10, fit(PonttiUtil.txt(rs.getString("CST_Cofins")), 2));
                    pst.setDouble(11, numBR(rs, "Aliquota_Cofins"));
                    pst.setString(12, fit(PonttiUtil.txt(rs.getString("CST_Ipi")), 2));
                    pst.setDouble(13, numBR(rs, "Aliquota_Ipi"));
                    pst.setString(14, inativo ? "0" : "1");
                    setIntOrNull(pst, 15, idUnid);
                    setIntOrNull(pst, 16, idCat);
                    setIntOrNull(pst, 17, idForn);
                    setIntOrNull(pst, 18, cstCfop[0] > 0 ? Integer.valueOf(cstCfop[0]) : null);
                    pst.setInt(19, cstCfop[1]);
                    setIntOrNull(pst, 20, idNcm);
                    setIntOrNull(pst, 21, idCest);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[PonttiProdutoStep] " + nome + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto " + nome + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo produto: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[PonttiProdutoStep] inativos na origem: " + inativos
            + (somenteAtivos ? " (nenhum migrado — filtro 'só ativos')" : " (migrados como inativos)"));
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
        LOG.info("[PonttiProdutoStep] CST tabela '" + tabela + "': " + mapa.size() + " codigo(s)");
        return mapa;
    }

    /** SIMPLES (tabela 'B'): fora da tabela → 102; 0/10/20 → 102; 40/50/51 → 300; 60 → 500; 90 → 900. */
    static int[] resolverSimples(String raw, Map<String, Integer> mapaCstB) {
        String v = normalizar(raw);
        String alvo;
        if (v.isEmpty() || eq(v, 0) || eq(v, 10) || eq(v, 20)) alvo = "102";
        else if (eq(v, 40) || eq(v, 50) || eq(v, 51))          alvo = "300";
        else if (eq(v, 60))                                    alvo = "500";
        else if (eq(v, 90))                                    alvo = "900";
        else                                                   alvo = v;
        if (!mapaCstB.containsKey(alvo)) alvo = "102";
        Integer id = mapaCstB.get(alvo);
        return new int[]{ id != null ? id.intValue() : -1, cfop(v) };
    }

    /** NORMAL (tabela 'A'): fora da tabela → 00; 400 → 41; 500 → 60; 102 → 00. */
    static int[] resolverNormal(String raw, Map<String, Integer> mapaCstA) {
        String v = normalizar(raw);
        String alvo;
        if (v.isEmpty())     alvo = "00";
        else if (eq(v, 400)) alvo = "41";
        else if (eq(v, 500)) alvo = "60";
        else if (eq(v, 102)) alvo = "00";
        else                 alvo = v;
        if (!mapaCstA.containsKey(alvo)) alvo = "00";
        Integer id = mapaCstA.get(alvo);
        return new int[]{ id != null ? id.intValue() : -1, cfop(v) };
    }

    /** SCRIPT: {@code CASE codigo_st WHEN 60 THEN 355 WHEN 500 THEN 355 ELSE 289} — ST à parte. */
    static int cfop(String normalizado) {
        return (eq(normalizado, 60) || eq(normalizado, 500)) ? CFOP_ST : CFOP_PADRAO;
    }

    /** Só dígitos, sem parte decimal e sem zeros à esquerda. */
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
        return v.substring(i);
    }

    private static boolean eq(String v, int n) { return v.equals(String.valueOf(n)); }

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

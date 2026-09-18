package br.com.lcsistemas.syspdv.hiper.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * HIPER (SQL Server dbo.produto + produto_variacao) → lc_sistemas.produto
 *
 * <p>SCRIPT.txt (linhas 1-38, 258-280) — "COM GRADE": explode produto × produto_variacao
 * (excluido=0). Se a variação é de grade real (id_item_tabela_variacao_a NÃO nulo e nome≠'Diversos'),
 * o nome vira "produto - variacaoA[ - variacaoB]" e emite 1 linha por variação; caso contrário
 * (Diversos) emite a linha base. Neste backup NÃO há grade (todas Diversos) → 1 linha/produto.
 *
 * <p>Mapeamento (SCRIPT 268-269): codigo←produto.codigo, referencia←variação(ref) ou produto(ref),
 * codigo_barras←produto_sinonimo (blank se &gt;14, o corretor GTIN do AjusteGeral valida/realoca),
 * datahora_cadastro←data_hora_cadastro, pode_balanca/pode_fracionado←(id_unidade_medida=3?'S':'N'),
 * ativo←(situacao=2?0:1), preco_custo, preco_compra←preco_aquisicao, preco_venda,
 * preco_venda2←preco_minimo_venda, estoque←SUM(saldo_estoque) por produto/variação (todos os locais),
 * id_categoria/id_fabricante/id_unidade/id_ncm/id_cest/id_fornecedor via mapas. id_empresa=1.
 *
 * <p><b>Decisão (Ruan):</b> a coluna custom {@code estoque_2} (2ª filial) do script foi
 * DESCARTADA (fora do schema LC; local vazio neste backup) — estoque é a soma dos saldos.
 *
 * <p><b>Duas gerações do HIPER.</b> Os trechos acima descrevem a geração nova. A antiga não
 * tem {@code excluido} nem {@code produto.codigo}: aqui o schema é sondado uma vez
 * ({@link br.com.lcsistemas.syspdv.hiper.HiperVariante}) e as três consultas montam o filtro
 * e a expressão de código a partir do que foi encontrado. Nenhum {@code excluido} literal
 * pode voltar a este arquivo — é o que derrubava o backup antigo no meio do job.
 */
@SuppressWarnings("unchecked")
public class HiperProdutoStep extends StepBase {

    @Override public String getNome() { return "ProdutoStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = 100000", "reset AI produto");

        Map<String, Integer> mapaCat  = mapa(ctx, "mapaCategoriaHiper");
        Map<String, Integer> mapaFab  = mapa(ctx, "mapaFabricanteHiper");
        Map<String, Integer> mapaUni  = mapa(ctx, "mapaUnidadeHiper");
        Map<String, Integer> mapaNcm  = mapa(ctx, "mapaNcmHiper");
        Map<String, Integer> mapaCest = mapa(ctx, "mapaCestHiper");
        Map<String, Integer> mapaForn = mapa(ctx, "mapaFornecedorHiper");

        // Sonda o schema UMA vez, ANTES de qualquer consulta: existem duas geracoes do
        // HIPER em campo e a antiga nao tem 'excluido' nem 'produto.codigo'. Detectar
        // depois de carregarBarras/carregarEstoque seria tarde — sao elas que quebram
        // primeiro. Ver HiperVariante.
        br.com.lcsistemas.syspdv.hiper.HiperVariante variante =
            br.com.lcsistemas.syspdv.hiper.HiperVariante.detectar(ms);
        ctx.put(br.com.lcsistemas.syspdv.hiper.HiperVariante.CHAVE, variante);

        Map<String, String>  mapaBarras  = carregarBarras(ms, variante);
        Map<String, Double>  mapaEstoque = carregarEstoque(ms, variante);

        int ins = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;

        try {
            st = ms.createStatement();
            rs = st.executeQuery(
                "SELECT CAST(p.id_produto AS VARCHAR(30)) AS id_produto, " + variante.exprCodigoProduto() + " AS codigo, " +
                "p.referencia_interna_produto, p.nome, p.situacao, p.preco_custo, p.preco_aquisicao, p.preco_venda, " +
                "p.preco_minimo_venda, CAST(p.id_hierarquia_produto AS VARCHAR(30)) AS id_hier, " +
                "CAST(p.id_marca_produto AS VARCHAR(30)) AS id_marca, CAST(p.id_unidade_medida AS VARCHAR(30)) AS id_unid, " +
                "CAST(p.id_ncm AS VARCHAR(30)) AS id_ncm, CAST(p.id_entidade_fornecedor AS VARCHAR(30)) AS id_forn, " +
                "p.data_hora_cadastro, CAST(v.id_variacao AS VARCHAR(30)) AS id_variacao, v.nome AS v_nome, " +
                "v.nome_variacao_b, v.referencia_interna_variacao, CAST(v.id_item_tabela_variacao_a AS VARCHAR(30)) AS item_a " +
                "FROM dbo.produto p " +
                "LEFT JOIN dbo.produto_variacao v ON v.id_produto = p.id_produto" +
                variante.filtroExcluido("AND", "v.") + " " +
                "WHERE LEN(LTRIM(RTRIM(ISNULL(p.nome,'')))) >= 1");

            pst = prepararInsert(my, 
                "INSERT INTO lc_sistemas.produto(" +
                "codigo, referencia, codigo_barras, datahora_cadastro, pode_balanca, pode_fracionado, " +
                "nome, ativo, preco_custo, preco_compra, preco_venda, preco_venda2, estoque, " +
                "id_categoria, id_ncm, id_cest, id_unidade, id_fabricante, id_fornecedor, id_empresa) " +
                "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,1)");

            while (rs.next()) {
                String idProd = s(rs.getString("id_produto"));
                String nomeP  = s(rs.getString("nome"));
                if (nomeP.isEmpty()) { contarIgnorados(ctx, 1); continue; }
                String codigo = s(rs.getString("codigo"));
                String refP   = s(rs.getString("referencia_interna_produto"));
                int situacao  = rs.getInt("situacao");
                double pCusto = clamp(rs.getDouble("preco_custo"));
                double pAquis = clamp(rs.getDouble("preco_aquisicao"));
                double pVenda = clamp(rs.getDouble("preco_venda"));
                double pMin   = clamp(rs.getDouble("preco_minimo_venda"));
                String idHier = s(rs.getString("id_hier"));
                String idMarca = s(rs.getString("id_marca"));
                String idUnid = s(rs.getString("id_unid"));
                String idNcmRaw = s(rs.getString("id_ncm"));
                String idForn = s(rs.getString("id_forn"));
                Timestamp dtCad = safeTs(rs, "data_hora_cadastro");
                String idVar   = s(rs.getString("id_variacao"));
                String vNome   = s(rs.getString("v_nome"));
                String vNomeB  = s(rs.getString("nome_variacao_b"));
                String refVar  = s(rs.getString("referencia_interna_variacao"));
                String itemA   = s(rs.getString("item_a"));

                boolean grade = !itemA.isEmpty() && !vNome.isEmpty() && !"Diversos".equalsIgnoreCase(vNome);
                String nome = grade
                    ? nomeP + " - " + vNome + (vNomeB.isEmpty() ? "" : " - " + vNomeB)
                    : nomeP;
                String referencia = !refVar.isEmpty() ? refVar : refP;

                String key = idProd + "|" + idVar;
                String barras = mapaBarras.get(key);
                if (barras == null) barras = "";
                if (barras.length() > 14) barras = "";   // SCRIPT: >14 → limpa (corretor GTIN cuida do resto)
                Double est = mapaEstoque.get(key);
                double estoque = est != null ? clamp(est) : 0.0;

                String balancaSN = "3".equals(idUnid) ? "S" : "N";
                int ativo = situacao == 2 ? 0 : 1;

                Integer idCat  = mapaCat.get(idHier);
                Integer idFab  = mapaFab.get(idMarca);
                Integer idUniD = mapaUni.get(idUnid);
                Integer idNcm  = mapaNcm.get(HiperNcmStep.limpar(idNcmRaw));
                Integer idCest = mapaCest.get(idNcmRaw);         // cest mapeado pelo código NCM COM pontos
                Integer idForW = mapaForn.get(idForn);

                try {
                    pst.setString(1, fit(codigo, 50));
                    pst.setString(2, fit(referencia, 50));
                    pst.setString(3, fit(barras, 15));
                    if (dtCad != null) pst.setTimestamp(4, dtCad); else pst.setNull(4, Types.TIMESTAMP);
                    pst.setString(5, balancaSN);
                    pst.setString(6, balancaSN);
                    pst.setString(7, fit(nome, 250));
                    pst.setInt(8, ativo);
                    pst.setDouble(9, pCusto);
                    pst.setDouble(10, pAquis);
                    pst.setDouble(11, pVenda);
                    pst.setDouble(12, pMin);
                    pst.setDouble(13, estoque);
                    setIntOrNull(pst, 14, idCat);
                    setIntOrNull(pst, 15, idNcm);
                    setIntOrNull(pst, 16, idCest);
                    setIntOrNull(pst, 17, idUniD);
                    setIntOrNull(pst, 18, idFab);
                    setIntOrNull(pst, 19, idForW);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[HiperProdutoStep] id_produto=" + idProd + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto id_produto=" + idProd + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo produto: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    /** produto_sinonimo: (id_produto|id_variacao) → primeiro codigo_barras não-excluído. */
    /**
     * Quao parecido com codigo de barras de verdade um sinonimo e'.
     *
     * <p>So' contam os comprimentos de GTIN: 13 (EAN-13, o comum no Brasil), 14 (DUN-14),
     * 12 (UPC-A) e 8 (EAN-8), e so' se for tudo digito. Qualquer outra coisa pontua zero —
     * e' codigo interno, referencia ou lixo de digitacao.
     *
     * <p>Empate mantem o primeiro: sem isso a escolha viraria loteria da ordem do SELECT.
     */
    static int pontuarBarras(String cb) {
        if (cb == null) return 0;
        String d = cb.trim();
        if (d.isEmpty()) return 0;
        for (int i = 0; i < d.length(); i++) if (!Character.isDigit(d.charAt(i))) return 0;
        switch (d.length()) {
            case 13: return 4;
            case 14: return 3;
            case 12: return 2;
            case 8:  return 1;
            default: return 0;
        }
    }

    private Map<String, String> carregarBarras(Connection ms,
            br.com.lcsistemas.syspdv.hiper.HiperVariante variante) {
        Map<String, String> m = new HashMap<>();
        Statement st = null; ResultSet rs = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery(
                "SELECT CAST(id_produto AS VARCHAR(30)) idp, CAST(id_variacao AS VARCHAR(30)) idv, " +
                "CAST(codigo_barras AS VARCHAR(45)) cb FROM dbo.produto_sinonimo " +
                "WHERE codigo_barras IS NOT NULL" + variante.filtroExcluido("AND", ""));
            while (rs.next()) {
                String cb = rs.getString("cb");
                if (cb == null) continue;
                cb = cb.trim();
                if (cb.isEmpty()) continue;
                String key = s(rs.getString("idp")) + "|" + s(rs.getString("idv"));
                // NAO e' "o primeiro vence". Nesta origem o mesmo produto tem varios
                // sinonimos: o codigo interno E o EAN. No produto 10310 vinham, nesta ordem,
                // "10310" (interno) e "7896557308187" (EAN) — e o primeiro ganhava. O produto
                // ia para o LC com o codigo interno no campo de barras, o corretor de GTIN
                // reprovava e limpava, e o operador via "faltou codigo de barras".
                // Na base medida: 6.971 codigos de 4 digitos convivendo com 11.115 EANs.
                String atual = m.get(key);
                if (atual == null || pontuarBarras(cb) > pontuarBarras(atual)) m.put(key, cb);
            }
        } catch (SQLException e) { LOG.warning("[HiperProdutoStep] carregarBarras: " + e.getMessage()); }
        finally { close(rs); close(st); }
        return m;
    }

    /** saldo_estoque: (id_produto|id_variacao) → SUM(quantidade) de todos os locais. */
    private Map<String, Double> carregarEstoque(Connection ms,
            br.com.lcsistemas.syspdv.hiper.HiperVariante variante) {
        Map<String, Double> m = new HashMap<>();
        Statement st = null; ResultSet rs = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery(
                "SELECT CAST(id_produto AS VARCHAR(30)) idp, CAST(id_variacao AS VARCHAR(30)) idv, " +
                "SUM(quantidade) q FROM dbo.saldo_estoque" +
                variante.filtroExcluido("WHERE", "") + " " +
                "GROUP BY id_produto, id_variacao");
            while (rs.next()) {
                String key = s(rs.getString("idp")) + "|" + s(rs.getString("idv"));
                m.put(key, rs.getDouble("q"));
            }
        } catch (SQLException e) { LOG.warning("[HiperProdutoStep] carregarEstoque: " + e.getMessage()); }
        finally { close(rs); close(st); }
        return m;
    }

    private static Map<String, Integer> mapa(MigracaoContext ctx, String chave) {
        Map<String, Integer> m = (Map<String, Integer>) ctx.get(chave);
        return m != null ? m : new HashMap<>();
    }
    private static void setIntOrNull(PreparedStatement pst, int idx, Integer v) throws SQLException {
        if (v != null) pst.setInt(idx, v); else pst.setNull(idx, Types.INTEGER);
    }
    private static Timestamp safeTs(ResultSet rs, String col) {
        try { return rs.getTimestamp(col); } catch (SQLException e) { return null; }
    }
    private static double clamp(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return 0;
        if (v > 99999999.9999 || v < -99999999.9999) return 0;
        return v;
    }
    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto", "rollback HiperProdutoStep");
    }
}

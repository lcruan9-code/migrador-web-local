package br.com.lcsistemas.syspdv.moderniza.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * MODERNIZA (SQL Server dbo.produto) → lc_sistemas.produto
 *
 * <p>SCRIPT MODERNIZA (linhas 220-239 do .txt): NÃO define id_cst/id_cfop — a origem
 * MODERNIZA não tem nenhuma coluna de CST/CSOSN em dbo.produto (diferente de RM/ESYSTEM,
 * que resolvem por REGIME a partir de um campo de origem). Os dois ficam NULL aqui e são
 * preenchidos pelos defaults do {@code AjusteGeralStep} compartilhado (id_cst=15,
 * id_cfop=289 — ver AjusteGeralStep.java linhas 1029-1030), exatamente como o .txt original
 * também dependia (a 2ª etapa de GRUPOTRIBUTACAO, linhas 316-328, já lê p.id_cst/p.id_cfop
 * do produto SEM tê-los definido na 1ª etapa). Isso é uma decisão CONFERIDA, não uma
 * omissão — ver relatório da migração para detalhes.
 *
 * <p>estoque = SOMA de {@code saldo_estoque.quantidade} por id_produto (o .txt faz um
 * UPDATE direto sem agregação, o que é ambíguo/não-determinístico se houver mais de uma
 * linha de saldo por produto — SUM é a interpretação correta para múltiplos depósitos,
 * mesmo padrão usado em outros sistemas com estoque por grade/depósito).
 *
 * <p>codigo_barras/referencia vêm de {@code produto_sinonimo} (linhas 186-206 do .txt):
 * o primeiro código de barras válido (≤20 chars, sem vírgula, excluindo o auto-referencial
 * onde codigo_barras=id_produto) vira codigo_barras (IF length&gt;13 → ''); um segundo
 * valor distinto (se existir) vira referencia; sem sinônimo, referencia cai para
 * {@code referencia_interna_produto}. CORRECAO final (linhas 232-239): se
 * referencia.length()==13 e codigo_barras vazio, troca os dois (a referência de 13
 * dígitos era na verdade o código de barras).
 *
 * <p>NOTA: o filtro "estoque > 0" da linha 230 do .txt NÃO foi replicado — no arquivo
 * original o {@code where length(nome)>=1;} já termina a instrução com ";" antes do
 * {@code and estoque >0}, tornando essa segunda condição uma cláusula órfã que o MySQL
 * nunca executou de fato. Mantido apenas o filtro por nome, igual aos demais sistemas.
 */
@SuppressWarnings("unchecked")
public class ModernizaProdutoStep extends StepBase {

    @Override public String getNome() { return "ProdutoStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = 100000", "reset AI produto");

        Map<Integer, Integer> mapaUnidade    = mapa(ctx, "mapaUnidadeModerniza");
        Map<Integer, Integer> mapaFornecedor = mapa(ctx, "mapaFornecedorModernizaCodigo");
        Map<Integer, Integer> mapaFabricante = mapa(ctx, "mapaFabricanteModerniza");
        Map<Integer, Integer> mapaCategoria  = mapa(ctx, "mapaCategoriaModerniza");
        Map<Integer, Integer> mapaSubcat     = mapa(ctx, "mapaSubcategoriaModerniza");
        Map<String, Integer>  mapaNcm        = (Map<String, Integer>) ctx.get("mapaNcmModerniza");
        Map<String, Integer>  mapaCest       = (Map<String, Integer>) ctx.get("mapaCestModerniza");
        if (mapaNcm == null) mapaNcm = new HashMap<>();
        if (mapaCest == null) mapaCest = new HashMap<>();

        Map<Integer, Double> estoquePorProduto = carregarEstoque(ms);
        Map<Integer, List<String>> sinonimosPorProduto = carregarSinonimos(ms);

        SimpleDateFormat tsFmt = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

        int ins = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery(
                "SELECT id_produto, nome, enviar_balanca, controlar_lote_validade, " +
                "data_hora_cadastro, referencia_interna_produto, " +
                "CAST(preco_custo AS VARCHAR(30)) AS preco_custo, " +
                "CAST(preco_aquisicao AS VARCHAR(30)) AS preco_aquisicao, " +
                "CAST(preco_venda AS VARCHAR(30)) AS preco_venda, " +
                "CAST(preco_venda_atacado AS VARCHAR(30)) AS preco_venda_atacado, " +
                "CAST(id_ncm AS VARCHAR(20)) AS id_ncm, CAST(cest AS VARCHAR(20)) AS cest, " +
                "CAST(id_situacao_tributaria_pis AS VARCHAR(10)) AS id_situacao_tributaria_pis, " +
                "CAST(aliquota_pis AS VARCHAR(30)) AS aliquota_pis, " +
                "CAST(id_situacao_tributaria_cofins AS VARCHAR(10)) AS id_situacao_tributaria_cofins, " +
                "CAST(aliquota_cofins AS VARCHAR(30)) AS aliquota_cofins, " +
                "CAST(origem_produto AS VARCHAR(5)) AS origem_produto, " +
                "id_unidade_medida, id_entidade_fornecedor, id_marca_produto, id_hierarquia_produto " +
                "FROM dbo.produto WHERE LEN(LTRIM(RTRIM(ISNULL(nome,'')))) >= 1");

            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.produto(" +
                "pode_balanca, pode_fracionado, pode_lote, estoque, codigo, nome, datahora_cadastro, " +
                "referencia, preco_custo, preco_compra, preco_venda, preco_venda2, trib_genero, " +
                "trib_pissaida, trib_pisaliqsaida, trib_cofinssaida, trib_cofinsaliqsaida, origem_produto, " +
                "id_unidade, id_fornecedor, id_fabricante, id_categoria, id_ncm, id_cest, " +
                "codigo_barras, id_empresa, id_subcategoria) " +
                "VALUES (?,?,?,?,?,?,?, ?,?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?,?, ?,1,?)");

            while (rs.next()) {
                int idProduto = rs.getInt("id_produto");
                String nome = s(rs.getString("nome"));
                if (nome.isEmpty()) { contarIgnorados(ctx, 1); continue; }

                Integer enviarBalancaFlag = getIntObj(rs, "enviar_balanca");
                Integer controlarLoteFlag = getIntObj(rs, "controlar_lote_validade");
                boolean enviarBalanca = enviarBalancaFlag != null && enviarBalancaFlag == 1;
                boolean controlarLote = controlarLoteFlag != null && controlarLoteFlag == 1;

                Timestamp dtCad = safeGetTimestamp(rs, "data_hora_cadastro");
                String dataCad = dtCad != null ? tsFmt.format(dtCad) : tsFmt.format(new java.util.Date());

                String refInterna = s(rs.getString("referencia_interna_produto"));

                double precoCusto = clamp(numBR(rs, "preco_custo"));
                double precoCompra = clamp(numBR(rs, "preco_aquisicao"));
                double precoVenda = clamp(numBR(rs, "preco_venda"));
                double precoVenda2 = clamp(numBR(rs, "preco_venda_atacado"));

                String ncmRaw = ModernizaNcmStep.norm(rs.getString("id_ncm"));
                String cestRaw = ModernizaCestStep.norm(rs.getString("cest"));
                String genero = ncmRaw.length() >= 2 ? ncmRaw.substring(0, 2) : "";

                String pis = s(rs.getString("id_situacao_tributaria_pis"));
                double pisAliq = clamp(numBR(rs, "aliquota_pis"));
                String cofins = s(rs.getString("id_situacao_tributaria_cofins"));
                double cofinsAliq = clamp(numBR(rs, "aliquota_cofins"));
                String origemProduto = s(rs.getString("origem_produto"));

                Integer idUnidadeMedida = getIntObj(rs, "id_unidade_medida");
                Integer idEntidadeForn  = getIntObj(rs, "id_entidade_fornecedor");
                Integer idMarca         = getIntObj(rs, "id_marca_produto");
                Integer idHierarquia    = getIntObj(rs, "id_hierarquia_produto");

                Integer idUnidade    = idUnidadeMedida != null ? mapaUnidade.get(idUnidadeMedida) : null;
                Integer idFornecedor = idEntidadeForn  != null ? mapaFornecedor.get(idEntidadeForn) : null;
                Integer idFabricante = idMarca         != null ? mapaFabricante.get(idMarca) : null;
                Integer idCategoria  = idHierarquia    != null ? mapaCategoria.get(idHierarquia) : null;
                Integer idSubcat     = idHierarquia    != null ? mapaSubcat.get(idHierarquia) : null;
                Integer idNcm        = mapaNcm.get(ncmRaw);
                Integer idCest       = cestRaw.isEmpty() ? null : mapaCest.get(cestRaw);

                double estoque = estoquePorProduto.getOrDefault(idProduto, 0.0);

                // codigo_barras/referencia via produto_sinonimo (ver javadoc da classe)
                List<String> sinonimos = sinonimosPorProduto.getOrDefault(idProduto, new ArrayList<>());
                String codigoBarras = "";
                String referencia = refInterna;
                if (!sinonimos.isEmpty()) {
                    String primeiro = sinonimos.get(0);
                    codigoBarras = primeiro.length() > 20 ? "" : primeiro;
                    if (sinonimos.size() > 1) {
                        String segundo = sinonimos.get(1);
                        if (!segundo.equals(codigoBarras)) referencia = segundo;
                    }
                }
                // limite do destino: codigo_barras > 13 chars vira '' (.txt linha 227)
                String codigoBarrasFinal = codigoBarras.length() > 13 ? "" : codigoBarras;

                // CORRECAO (.txt linhas 232-239): referencia de 13 dígitos sem codigo_barras -> troca
                if (codigoBarrasFinal.isEmpty() && referencia != null && referencia.trim().length() == 13) {
                    codigoBarrasFinal = referencia.trim();
                    referencia = "";
                }

                try {
                    pst.setString(1, enviarBalanca ? "S" : "N");
                    pst.setString(2, enviarBalanca ? "S" : "N");
                    pst.setString(3, controlarLote ? "S" : "N");
                    pst.setDouble(4, estoque);
                    pst.setString(5, fit(String.valueOf(idProduto), 50));
                    pst.setString(6, fit(nome, 250));
                    pst.setString(7, dataCad);
                    pst.setString(8, fit(referencia, 50));
                    pst.setDouble(9, precoCusto);
                    pst.setDouble(10, precoCompra);
                    pst.setDouble(11, precoVenda);
                    pst.setDouble(12, precoVenda2);
                    pst.setString(13, fit(genero, 3));
                    pst.setString(14, fit(pis, 2));
                    pst.setDouble(15, pisAliq);
                    pst.setString(16, fit(cofins, 2));
                    pst.setDouble(17, cofinsAliq);
                    pst.setString(18, fit(origemProduto, 1));
                    setIntOrNull(pst, 19, idUnidade);
                    setIntOrNull(pst, 20, idFornecedor);
                    setIntOrNull(pst, 21, idFabricante);
                    setIntOrNull(pst, 22, idCategoria);
                    setIntOrNull(pst, 23, idNcm);
                    setIntOrNull(pst, 24, idCest);
                    pst.setString(25, fit(codigoBarrasFinal, 15));
                    setIntOrNull(pst, 26, idSubcat);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[ModernizaProdutoStep] id_produto=" + idProduto + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto id_produto=" + idProduto + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo dbo.produto: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    /** SUM(quantidade) por id_produto — ver javadoc da classe sobre a decisão de agregar. */
    private Map<Integer, Double> carregarEstoque(Connection ms) {
        Map<Integer, Double> mapa = new HashMap<>();
        Statement st = null; ResultSet rs = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery(
                "SELECT id_produto, CAST(SUM(quantidade) AS VARCHAR(40)) AS total " +
                "FROM dbo.saldo_estoque GROUP BY id_produto");
            while (rs.next()) mapa.put(rs.getInt(1), numBR(rs, "total"));
        } catch (SQLException e) {
            LOG.warning("[ModernizaProdutoStep] saldo_estoque: " + e.getMessage());
        } finally { close(rs); close(st); }
        return mapa;
    }

    /**
     * id_produto → lista de codigo_barras distintos (sem vírgula, excluindo o
     * auto-referencial onde codigo_barras=id_produto — .txt linhas 189-192).
     */
    private Map<Integer, List<String>> carregarSinonimos(Connection ms) {
        Map<Integer, List<String>> mapa = new LinkedHashMap<>();
        Statement st = null; ResultSet rs = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery("SELECT id_produto, CAST(codigo_barras AS VARCHAR(40)) AS codigo_barras FROM dbo.produto_sinonimo");
            while (rs.next()) {
                int idProduto = rs.getInt("id_produto");
                String cb = rs.getString("codigo_barras");
                if (cb == null) continue;
                cb = cb.replace(",", "").trim();
                if (cb.isEmpty() || cb.equals(String.valueOf(idProduto))) continue;
                List<String> lista = mapa.computeIfAbsent(idProduto, k -> new ArrayList<>());
                if (!lista.contains(cb)) lista.add(cb);
            }
        } catch (SQLException e) {
            LOG.warning("[ModernizaProdutoStep] produto_sinonimo: " + e.getMessage());
        } finally { close(rs); close(st); }
        return mapa;
    }

    private static Timestamp safeGetTimestamp(ResultSet rs, String col) {
        try { return rs.getTimestamp(col); } catch (SQLException e) { return null; }
    }
    private static Map<Integer, Integer> mapa(MigracaoContext ctx, String chave) {
        Map<Integer, Integer> m = (Map<Integer, Integer>) ctx.get(chave);
        return m != null ? m : new HashMap<>();
    }
    private static void setIntOrNull(PreparedStatement pst, int idx, Integer v) throws SQLException {
        if (v != null) pst.setInt(idx, v); else pst.setNull(idx, Types.INTEGER);
    }
    private static double clamp(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return 0;
        if (v > 99999999.9999 || v < -99999999.9999) return 0;
        return v;
    }
    private static Integer getIntObj(ResultSet rs, String col) {
        try { int v = rs.getInt(col); return rs.wasNull() ? null : v; } catch (SQLException e) { return null; }
    }
    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto", "rollback ModernizaProdutoStep");
    }
}

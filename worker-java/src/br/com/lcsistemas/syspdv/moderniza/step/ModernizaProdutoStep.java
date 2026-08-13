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
 * <p><b>GRADE POR CÓDIGO DE BARRAS:</b> {@code produto_sinonimo} é 1-para-N por produto e a
 * coluna {@code codigo_barras} empacota até 3 EAN-13 concatenados em janelas fixas de 13
 * (posições 1-13 / 14-26 / 27-39 — o SUBSTRING do cliente). Unimos os pedaços de TODAS as
 * linhas do produto, mantendo só os de 13 dígitos, e cada EAN-13 distinto vira UM produto no
 * LC: MESMO codigo (=id_produto), mesmo nome/preços/tributação/estoque — muda só o
 * codigo_barras (espelha o LEFT JOIN produto x produto_sinonimo). Produto sem barcode válido
 * migra como 1 produto com codigo_barras vazio. referencia = referencia_interna_produto.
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
        // categoria/subcategoria: chave = id_hierarquia_produto (VARCHAR hierarquico, ex "1.102.1")
        Map<String, Integer>  mapaCategoria  = (Map<String, Integer>) ctx.get("mapaCategoriaModerniza");
        Map<String, Integer>  mapaSubcat     = (Map<String, Integer>) ctx.get("mapaSubcategoriaModerniza");
        Map<String, Integer>  mapaNcm        = (Map<String, Integer>) ctx.get("mapaNcmModerniza");
        Map<String, Integer>  mapaCest       = (Map<String, Integer>) ctx.get("mapaCestModerniza");
        if (mapaCategoria == null) mapaCategoria = new HashMap<>();
        if (mapaSubcat == null) mapaSubcat = new HashMap<>();
        if (mapaNcm == null) mapaNcm = new HashMap<>();
        if (mapaCest == null) mapaCest = new HashMap<>();

        Map<Integer, Double> estoquePorProduto = carregarEstoque(ms);
        Map<Integer, List<String>> barcodesPorProduto = carregarBarcodesPorProduto(ms);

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
                String  idHierarquia    = s(rs.getString("id_hierarquia_produto")); // VARCHAR ("1.102.1")

                Integer idUnidade    = idUnidadeMedida != null ? mapaUnidade.get(idUnidadeMedida) : null;
                Integer idFornecedor = idEntidadeForn  != null ? mapaFornecedor.get(idEntidadeForn) : null;
                Integer idFabricante = idMarca         != null ? mapaFabricante.get(idMarca) : null;
                Integer idCategoria  = !idHierarquia.isEmpty() ? mapaCategoria.get(idHierarquia) : null;
                Integer idSubcat     = !idHierarquia.isEmpty() ? mapaSubcat.get(idHierarquia) : null;
                Integer idNcm        = mapaNcm.get(ncmRaw);
                Integer idCest       = cestRaw.isEmpty() ? null : mapaCest.get(cestRaw);

                double estoque = estoquePorProduto.getOrDefault(idProduto, 0.0);
                String referencia = refInterna;

                // GRADE: 1 produto por EAN-13 distinto (ver javadoc). Mesmo codigo/nome/preços/
                // estoque; muda só o codigo_barras. Sem barcode válido -> 1 produto sem código.
                List<String> barcodes = barcodesPorProduto.get(idProduto);
                if (barcodes == null || barcodes.isEmpty()) barcodes = java.util.Collections.singletonList("");

                try {
                    // Params comuns: setados uma vez e reaproveitados (o JDBC mantém os valores
                    // entre executeUpdate); só o codigo_barras (param 25) muda a cada barcode.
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
                    setIntOrNull(pst, 26, idSubcat);
                    for (String bc : barcodes) {
                        pst.setString(25, fit(bc, 15));
                        pst.executeUpdate();
                        ins++;
                        if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ex) {} }
                    }
                } catch (SQLException e) {
                    LOG.warning("[ModernizaProdutoStep] id_produto=" + idProduto + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto id_produto=" + idProduto + " → " + e.getMessage());
                    err++;
                }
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
     * id_produto → lista de EAN-13 DISTINTOS. {@code produto_sinonimo} é 1-para-N por produto e
     * cada linha empacota até 3 códigos concatenados em janelas fixas de 13 (posições
     * 1-13 / 14-26 / 27-39, conforme o SUBSTRING do cliente). Une os pedaços de TODAS as linhas
     * do produto, mantendo só os que têm exatamente 13 dígitos (janelas parciais/vazias do 2º/3º
     * código caem fora). Preserva a ordem de descoberta (LinkedHashMap + lista).
     */
    private Map<Integer, List<String>> carregarBarcodesPorProduto(Connection ms) {
        Map<Integer, List<String>> mapa = new LinkedHashMap<>();
        Statement st = null; ResultSet rs = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery(
                "SELECT id_produto, CAST(codigo_barras AS VARCHAR(60)) AS codigo_barras " +
                "FROM dbo.produto_sinonimo WHERE codigo_barras IS NOT NULL");
            while (rs.next()) {
                int idProduto = rs.getInt("id_produto");
                String cb = rs.getString("codigo_barras");
                if (cb == null) continue;
                cb = cb.trim(); // SUBSTRING sobre o valor cru; NÃO remover separadores internos
                                // (evita fundir dois códigos curtos separados num EAN-13 bogus).
                List<String> lista = mapa.computeIfAbsent(idProduto, k -> new ArrayList<>());
                for (String ean : split13(cb)) {
                    if (!lista.contains(ean)) lista.add(ean);
                }
            }
        } catch (SQLException e) {
            LOG.warning("[ModernizaProdutoStep] produto_sinonimo: " + e.getMessage());
        } finally { close(rs); close(st); }
        return mapa;
    }

    /**
     * Quebra o codigo_barras em até 3 slots posicionais de 13 (posições 1-13 / 14-26 / 27-39 —
     * a semântica do SUBSTRING do cliente) e devolve os blocos numéricos NÃO-vazios (distintos).
     * <p>IMPORTANTE: um código com MENOS de 13 dígitos (ex.: EAN-8, PLU de cigarro) ocupa só o
     * slot 1 e é MANTIDO — não exige 13 dígitos exatos (o SUBSTRING também não exige; um valor
     * curto simplesmente preenche o 1º slot e os demais ficam vazios). Foi por exigir 13 dígitos
     * que códigos curtos sumiam do LC.
     */
    private static List<String> split13(String s) {
        List<String> out = new ArrayList<>();
        if (s == null) return out;
        s = s.trim();
        int len = s.length();
        for (int i = 0; i < 39 && i < len; i += 13) {
            String bloco = s.substring(i, Math.min(i + 13, len));
            if (bloco.isEmpty()) continue;
            boolean soDigitos = true;
            for (int j = 0; j < bloco.length(); j++)
                if (!Character.isDigit(bloco.charAt(j))) { soDigitos = false; break; }
            if (soDigitos && !out.contains(bloco)) out.add(bloco);
        }
        return out;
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

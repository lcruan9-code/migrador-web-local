package br.com.lcsistemas.syspdv.sti3.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * STI3 (MySQL sti3database.estoque enriquecida) → lc_sistemas.produto
 *
 * <p>SCRIPT.txt (linhas 95-188). Cada linha da {@code estoque} é uma variação (cor/tamanho)
 * de um produto e vira um registro em lc_sistemas.produto (codigo = codProd, compartilhado
 * entre variações — modelo grade do STI3).
 *
 * <p><b>Staging na ORIGEM</b> (single-DB, permitido — o container é gravável):
 * <ol>
 *   <li>{@code gradetamanho.tamanho} = grade.descricao + ' - ' + tamanhos.descricao;</li>
 *   <li>{@code estoque.descricao} = upper(cores.descricao) + ' - ' + gradetamanho.tamanho.</li>
 * </ol>
 * Os demais campos do produto (nome/referencia/pesos/comissao/PIS/COFINS/genero + códigos
 * crus p/ FK: codGrupo/codMarca/unidade/clasFiscal/codigoCEST) vêm de um JOIN 1:1
 * {@code estoque INNER JOIN produtos ON produtos.codPro = estoque.codProd} — evita a
 * multiplicação de linhas dos JOINs de grade/tamanho, por isso a descricao fica no staging.
 *
 * <p>Os JOINs cross-DB do .txt (produtos × lc_sistemas.categoria/fabricante/unidade/ncm/cest)
 * viram mapas em memória montados pelos steps anteriores.
 *
 * <p><b>CST/CFOP por REGIME</b> (padrão do projeto): o .txt fixa id_cst=1/id_cfop=289
 * (NORMAL); como não há CST por produto na origem, resolvemos pelo regime do portal —
 * SIMPLES→tabela B (csosn '102'), NORMAL→tabela A ('00'); CFOP = 355 se id_cst destino
 * for 9|22, senão 289.
 */
@SuppressWarnings("unchecked")
public class Sti3ProdutoStep extends StepBase {

    @Override public String getNome() { return "ProdutoStep"; }

    private static final int CFOP_VENDA = 289;
    private static final int CFOP_ST    = 355;

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my     = ctx.getDestinoConn();

        // ── Staging na origem (gradetamanho.tamanho + estoque.descricao) ──
        montarStaging(origem);

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = 100000", "reset AI produto");

        boolean simples = "SIMPLES".equalsIgnoreCase(ctx.getConfig().getRegimeTributario());

        Map<String, Integer>  mapaNcm  = ctx.getMapaNcm();
        Map<String, Integer>  mapaCest = ctx.getMapaCest();
        Map<String, Integer>  mapaUnid = ctx.getMapaUnidade();
        Map<Integer, Integer> mapaCat  = (Map<Integer, Integer>) ctx.get("mapaCategoriaSti3");
        Map<Integer, Integer> mapaFab  = (Map<Integer, Integer>) ctx.get("mapaFabricanteSti3");
        Map<String, Integer>  mapaCstA = (Map<String, Integer>) ctx.get("mapaCstA");
        Map<String, Integer>  mapaCstB = (Map<String, Integer>) ctx.get("mapaCstB");

        if (mapaNcm  == null) mapaNcm  = new HashMap<>();
        if (mapaCest == null) mapaCest = new HashMap<>();
        if (mapaUnid == null) mapaUnid = new HashMap<>();
        if (mapaCat  == null) mapaCat  = new HashMap<>();
        if (mapaFab  == null) mapaFab  = new HashMap<>();
        if (mapaCstA == null) mapaCstA = new HashMap<>();
        if (mapaCstB == null) mapaCstB = new HashMap<>();

        // CST/CFOP iguais para todos (resolvido pelo regime)
        Integer idCst = simples ? mapaCstB.get("102") : mapaCstA.get("00");
        int idCfop = (idCst != null && (idCst == 9 || idCst == 22)) ? CFOP_ST : CFOP_VENDA;

        int ins = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT e.codProd, e.quantidade, e.precoAPrazo, e.precoAVista, e.estMinimo, " +
                "e.precoAtacado, e.ultimoPrecoCompra, e.precoPromocao, e.precoCusto, " +
                "e.codigoBarrasFornecedor, e.descricao AS descgrade, " +
                "p.descricao AS nome, p.referencia, p.pesoLiq, p.pesoBruto, p.dataCadastro, " +
                "p.comissao, p.aliquotaPIS, p.aliquotaCofins, p.clasFiscal, p.codGrupo, " +
                "p.codMarca, p.unidade, p.codigoCEST " +
                "FROM sti3database.estoque e " +
                "INNER JOIN sti3database.produtos p ON p.codPro = e.codProd " +
                "WHERE p.descricao IS NOT NULL AND TRIM(p.descricao) <> ''");

            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.produto(" +
                "id_cst, id_cfop, codigo, estoque, preco_venda2, preco_venda, estoque_minimo, " +
                "preco_venda3, preco_compra, preco_promocao, preco_custo, codigo_barras, nome, " +
                "descricao, referencia, peso_liquido, peso_bruto, datahora_cadastro, comissao, " +
                "trib_pisaliqsaida, trib_cofinsaliqsaida, id_categoria, id_fabricante, id_unidade, " +
                "id_ncm, id_cest, trib_genero, id_empresa) " +
                "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,1)");

            String horaAgora = new Time(System.currentTimeMillis()).toString();

            while (rs.next()) {
                String codProd    = s(rs.getString("codProd"));
                double quantidade = clamp(rs.getDouble("quantidade"));
                double precoPrazo = clamp(rs.getDouble("precoAPrazo"));
                double precoVista = clamp(rs.getDouble("precoAVista"));
                double estMin     = clamp(rs.getDouble("estMinimo"));
                double precoAtac  = clamp(rs.getDouble("precoAtacado"));
                double precoCompra= clamp(rs.getDouble("ultimoPrecoCompra"));
                double precoPromo = clamp(rs.getDouble("precoPromocao"));
                double precoCusto = clamp(rs.getDouble("precoCusto"));
                String cb         = s(rs.getString("codigoBarrasFornecedor"));
                String descGrade  = s(rs.getString("descgrade"));
                String nome       = s(rs.getString("nome"));
                if (nome.isEmpty()) { contarIgnorados(ctx, 1); continue; }
                String referencia = s(rs.getString("referencia"));
                double pesoLiq    = clamp(rs.getDouble("pesoLiq"));
                double pesoBruto  = clamp(rs.getDouble("pesoBruto"));
                Date   dataCad    = safeGetDate(rs, "dataCadastro");
                double comissao   = clamp(rs.getDouble("comissao"));
                double aliqPis    = clamp(rs.getDouble("aliquotaPIS"));
                double aliqCofins = clamp(rs.getDouble("aliquotaCofins"));
                String clasRaw    = s(rs.getString("clasFiscal"));
                int    codGrupo   = rs.getInt("codGrupo");
                int    codMarca   = rs.getInt("codMarca");
                String unidade    = s(rs.getString("unidade"));
                String cestRaw    = s(rs.getString("codigoCEST"));

                // codigo_barras: 'SEM GTIN' → ''
                String codigoBarras = "SEM GTIN".equalsIgnoreCase(cb) ? "" : cb;

                // FKs por códigos crus
                String clasClean = Sti3NcmStep.limpar(clasRaw);
                String cestClean = Sti3NcmStep.limpar(cestRaw);
                String genero    = clasClean.length() >= 2 ? clasClean.substring(0, 2) : "";
                Integer idNcm  = clasClean.length() == 8 ? mapaNcm.get(clasClean) : null;
                Integer idCest = cestClean.length() == 7 ? mapaCest.get(cestClean) : null;
                Integer idUnid = mapaUnid.get(unidade.toUpperCase());
                Integer idCat  = mapaCat.get(codGrupo);
                Integer idFab  = mapaFab.get(codMarca);

                String datahoraCad = dataCad != null ? (dataCad.toString() + " " + horaAgora) : null;

                try {
                    setIntOrNull(pst, 1, idCst);
                    pst.setInt(2, idCfop);
                    pst.setString(3, fit(codProd, 50));
                    pst.setDouble(4, quantidade);
                    pst.setDouble(5, precoPrazo);       // preco_venda2
                    pst.setDouble(6, precoVista);       // preco_venda
                    pst.setDouble(7, estMin);           // estoque_minimo
                    pst.setDouble(8, precoAtac);        // preco_venda3
                    pst.setDouble(9, precoCompra);      // preco_compra
                    pst.setDouble(10, precoPromo);      // preco_promocao
                    pst.setDouble(11, precoCusto);      // preco_custo
                    pst.setString(12, fit(codigoBarras, 15));
                    pst.setString(13, fit(nome.toUpperCase(), 250));
                    pst.setString(14, fit(descGrade, 250));
                    pst.setString(15, fit(referencia, 50));
                    pst.setDouble(16, pesoLiq);
                    pst.setDouble(17, pesoBruto);
                    if (datahoraCad != null) pst.setString(18, datahoraCad); else pst.setNull(18, Types.TIMESTAMP);
                    pst.setDouble(19, comissao);
                    pst.setDouble(20, aliqPis);         // trib_pisaliqsaida
                    pst.setDouble(21, aliqCofins);      // trib_cofinsaliqsaida
                    setIntOrNull(pst, 22, idCat);
                    setIntOrNull(pst, 23, idFab);
                    setIntOrNull(pst, 24, idUnid);
                    setIntOrNull(pst, 25, idNcm);
                    setIntOrNull(pst, 26, idCest);
                    pst.setString(27, fit(genero, 3));
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[Sti3ProdutoStep] codProd=" + codProd + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto codProd=" + codProd + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo estoque/produtos: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    /** Staging na ORIGEM (single-DB): monta gradetamanho.tamanho e estoque.descricao. */
    private void montarStaging(Connection origem) {
        // gradetamanho.tamanho = grade.descricao + ' - ' + tamanhos.descricao
        execIgnore(origem, "ALTER TABLE sti3database.gradetamanho ADD COLUMN tamanho VARCHAR(100)", "add gradetamanho.tamanho");
        execIgnore(origem, "UPDATE sti3database.gradetamanho SET tamanho = ''", "reset gradetamanho.tamanho");
        execIgnore(origem,
            "UPDATE sti3database.gradetamanho g " +
            "INNER JOIN sti3database.grade gg ON gg.codigo = g.codGrade " +
            "SET g.tamanho = gg.descricao", "gradetamanho.tamanho <- grade");
        execIgnore(origem,
            "UPDATE sti3database.gradetamanho g " +
            "INNER JOIN sti3database.tamanhos t ON t.codTamanho = g.codTam " +
            "SET g.tamanho = CONCAT(g.tamanho, ' - ', t.descricao)", "gradetamanho.tamanho <- tamanhos");

        // estoque.descricao = upper(cores.descricao) + ' - ' + gradetamanho.tamanho
        execIgnore(origem, "ALTER TABLE sti3database.estoque ADD COLUMN descricao VARCHAR(100)", "add estoque.descricao");
        execIgnore(origem, "UPDATE sti3database.estoque SET descricao = NULL", "reset estoque.descricao");
        execIgnore(origem,
            "UPDATE sti3database.estoque e " +
            "INNER JOIN sti3database.cores c ON c.codigo = e.Cor_idCor " +
            "SET e.descricao = UPPER(c.descricao)", "estoque.descricao <- cores");
        execIgnore(origem,
            "UPDATE sti3database.estoque e " +
            "INNER JOIN sti3database.gradetamanho g ON g.codTam = e.codTam " +
            "SET e.descricao = CONCAT(e.descricao, ' - ', g.tamanho)", "estoque.descricao <- gradetamanho");
    }

    private static void setIntOrNull(PreparedStatement pst, int idx, Integer v) throws SQLException {
        if (v != null) pst.setInt(idx, v); else pst.setNull(idx, Types.INTEGER);
    }
    private static double clamp(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return 0;
        if (v > 99999999.9999 || v < -99999999.9999) return 0;
        return v;
    }
    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto", "rollback Sti3ProdutoStep");
    }
}

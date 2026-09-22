package br.com.lcsistemas.syspdv.sga.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * SGA SISTEMAS (Firebird PRODUTOS + PROREFERENCIA + RESUMOESTOQUEMES) → lc_sistemas.produto
 *
 * <p>SCRIPT: source onde {@code length(nomeproduto)>=1}. codigo=CODIGOPRODUTO;
 * nome=trim(NOMEPRODUTO); descricao=APRESENTA; trib_genero=substr(CFNCM,1,2);
 * estoque = SUM(RESUMOESTOQUEMES.SALDO) por produto (default 0); estoque_minimo=
 * ESTOQUE_MINIMO; preco_venda=PR_AVISTA; preco_venda2=PR_APRAZO; preco_compra=
 * preco_custo=VALORCOMPRA; peso_bruto/peso_liquido zerados se &gt;1000000;
 * <b>ativo = INVERTIDO</b> (ATIVO=0 → destino 1; caso contrário → 0 — literal do
 * SCRIPT, confere com a origem tratando ATIVO como flag de baixa/exclusão, não de
 * "ativo"); pode_balanca=IF(BALANCA=0,'N','S'); trib_icmsaliqsaida=ALIQUOTAPRO;
 * trib_pisaliqsaida=PISPRO; trib_cofinsaliqsaida=COFINSPRO; trib_pissaida=
 * trib_cofinssaida=CSTPRO_PIS/CSTPRO_COFINS (colunas próprias, não a mesma —
 * diferente do CMM); comissao=COMISSAOPRO; local=LOCALIZACAO.
 *
 * <p>codigo_barras/referencia: IF(len(CODIGOBARRA)&gt;14, '', CODIGOBARRA) → codigo_barras;
 * referencia = CODIGOBARRA quando &gt;14 dígitos, senão vem de PROREFERENCIA.REFERENCIAPRODUTO
 * (join por IDPRODUTO — quando há mais de uma linha em PROREFERENCIA para o mesmo
 * produto, o SCRIPT original também não desempata; aqui fica a última lida).
 * id_fornecedor também vem desse mesmo join (PROREFERENCIA.IDFORNECEDOR casa com
 * {@code lc_sistemas.fornecedor.codigo}, ou seja, com CODIGOFORNECEDOR — ver
 * {@link SgaFornecedorStep}).
 */
@SuppressWarnings("unchecked")
public class SgaProdutoStep extends StepBase {

    @Override public String getNome() { return "ProdutoStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = 100000", "reset AI produto");

        boolean simples = "SIMPLES".equalsIgnoreCase(ctx.getConfig().getRegimeTributario());

        Map<String, Integer> mapaCat   = mapaStr(ctx, "mapaCategoriaSga");
        Map<String, Integer> mapaSub   = mapaStr(ctx, "mapaSubcategoriaSga");
        Map<String, Integer> mapaFab   = mapaStr(ctx, "mapaFabricanteSga");
        Map<String, Integer> mapaUni   = ctx.getMapaUnidade();
        Map<String, Integer> mapaNcm   = ctx.getMapaNcm();
        Map<String, Integer> mapaCest  = ctx.getMapaCest();
        Map<String, Integer> mapaFornCodigo = mapaStr(ctx, "mapaFornecedorSgaCodigo");
        Map<String, Integer> mapaCstA  = mapaStr(ctx, "mapaCstASga");
        Map<String, Integer> mapaCstB  = mapaStr(ctx, "mapaCstBSga");

        Map<String, String[]> mapaProRef = carregarProReferencia(fb);
        Map<String, Double> mapaEstoque = carregarEstoque(fb);

        int ins = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT IDPRODUTO, CODIGOPRODUTO, NOMEPRODUTO, APRESENTA, CFNCM, CEST, CODIGOBARRA, " +
                "DATALANC, ESTOQUE_MINIMO, PR_AVISTA, PR_APRAZO, PESOBRUTO, PESOLIQUIDO, ATIVO, BALANCA, " +
                "ALIQUOTAPRO, PISPRO, COFINSPRO, COMISSAOPRO, CSTPRO_PIS, CSTPRO_COFINS, LOCALIZACAO, " +
                "VALORCOMPRA, CSTPRO, UNIDADE, IDGRUPO, IDSUBGRUPO, IDMARCA " +
                "FROM PRODUTOS WHERE NOMEPRODUTO IS NOT NULL AND CHAR_LENGTH(TRIM(NOMEPRODUTO)) >= 1");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.produto(" +
                "codigo_barras, referencia, datahora_cadastro, trib_genero, codigo, nome, descricao, " +
                "estoque, estoque_minimo, preco_venda, preco_venda2, peso_bruto, peso_liquido, ativo, " +
                "pode_balanca, trib_icmsaliqsaida, trib_pisaliqsaida, trib_cofinsaliqsaida, comissao, " +
                "trib_pissaida, trib_cofinssaida, local, preco_compra, preco_custo, " +
                "id_ncm, id_cest, id_categoria, id_subcategoria, id_fabricante, id_unidade, " +
                "id_cst, id_cfop, id_fornecedor, id_empresa) " +
                "VALUES (?,?,?,?,?,?,?, ?,?,?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?,?, ?,?,?,1)");

            String horaAtual = new java.text.SimpleDateFormat("HH:mm:ss").format(new java.util.Date());

            while (rs.next()) {
                String nome = s(rs.getString("NOMEPRODUTO"));
                if (nome.isEmpty()) { contarIgnorados(ctx, 1); continue; }

                String idProduto = s(rs.getString("IDPRODUTO"));
                String codigo = s(rs.getString("CODIGOPRODUTO"));
                String apresenta = s(rs.getString("APRESENTA"));
                String cfncm = s(rs.getString("CFNCM"));
                String cest = s(rs.getString("CEST"));
                String codigoBarra = s(rs.getString("CODIGOBARRA"));
                Date datalanc = safeGetDate(rs, "DATALANC");
                double estoqueMin = numBR(rs, "ESTOQUE_MINIMO");
                double prAvista = numBR(rs, "PR_AVISTA");
                double prAprazo = numBR(rs, "PR_APRAZO");
                double pesoBruto = numBR(rs, "PESOBRUTO");
                double pesoLiquido = numBR(rs, "PESOLIQUIDO");
                int ativoOrigem = rs.getInt("ATIVO");
                int balancaOrigem = rs.getInt("BALANCA");
                double aliquotaIcms = numBR(rs, "ALIQUOTAPRO");
                double pisPro = numBR(rs, "PISPRO");
                double cofinsPro = numBR(rs, "COFINSPRO");
                double comissaoPro = numBR(rs, "COMISSAOPRO");
                String cstproPis = s(rs.getString("CSTPRO_PIS"));
                String cstproCofins = s(rs.getString("CSTPRO_COFINS"));
                String localizacao = s(rs.getString("LOCALIZACAO"));
                double valorCompra = numBR(rs, "VALORCOMPRA");
                String cstpro = s(rs.getString("CSTPRO"));
                String unidade = s(rs.getString("UNIDADE")).toUpperCase();
                String idGrupo = s(rs.getString("IDGRUPO"));
                String idSubgrupo = s(rs.getString("IDSUBGRUPO"));
                String idMarca = s(rs.getString("IDMARCA"));

                pesoBruto = (pesoBruto > 1000000.0) ? 0.0 : pesoBruto;
                pesoLiquido = (pesoLiquido > 1000000.0) ? 0.0 : pesoLiquido;
                int ativo = (ativoOrigem == 0) ? 1 : 0;
                String podeBalanca = (balancaOrigem == 0) ? "N" : "S";
                String genero = cfncm.length() >= 2 ? cfncm.substring(0, 2) : "";

                String[] proRef = mapaProRef.get(idProduto);
                String referenciaBase = (proRef != null) ? proRef[1] : "";
                Integer idFornecedor = (proRef != null && !proRef[0].isEmpty()) ? mapaFornCodigo.get(proRef[0]) : null;

                String codigoBarras = codigoBarra.length() > 14 ? "" : codigoBarra;
                String referencia = codigoBarra.length() > 14 ? codigoBarra : referenciaBase;

                String cfncmNorm = SgaNcmStep.norm(cfncm);
                Integer idNcm = (cfncmNorm.length() == 8) ? mapaNcm.get(cfncmNorm) : null;
                String cestNorm = SgaCestStep.norm(cest);
                Integer idCest = (cestNorm.length() == 7) ? mapaCest.get(cestNorm) : null;
                Integer idCategoria = idGrupo.isEmpty() ? null : mapaCat.get(idGrupo);
                Integer idSubcategoria = idSubgrupo.isEmpty() ? null : mapaSub.get(idSubgrupo);
                Integer idFabricante = idMarca.isEmpty() ? null : mapaFab.get(idMarca);
                Integer idUnidade = unidade.isEmpty() ? null : mapaUni.get(unidade);

                int[] cstCfop = SgaCstCfopStep.resolver(cstpro, simples, mapaCstA, mapaCstB);

                double estoque = mapaEstoque.getOrDefault(idProduto, 0.0);

                String dataCadStr = (datalanc != null ? datalanc.toString()
                    : new Date(System.currentTimeMillis()).toString()) + " " + horaAtual;

                try {
                    int i = 1;
                    pst.setString(i++, fit(codigoBarras, 15));
                    pst.setString(i++, fit(referencia, 50));
                    pst.setString(i++, dataCadStr);
                    pst.setString(i++, fit(genero, 3));
                    pst.setString(i++, fit(codigo, 50));
                    pst.setString(i++, fit(nome, 250));
                    pst.setString(i++, fit(apresenta, 250));
                    pst.setDouble(i++, estoque);
                    pst.setDouble(i++, estoqueMin);
                    pst.setDouble(i++, prAvista);
                    pst.setDouble(i++, prAprazo);
                    pst.setDouble(i++, pesoBruto);
                    pst.setDouble(i++, pesoLiquido);
                    pst.setInt(i++, ativo);
                    pst.setString(i++, podeBalanca);
                    pst.setDouble(i++, aliquotaIcms);
                    pst.setDouble(i++, pisPro);
                    pst.setDouble(i++, cofinsPro);
                    pst.setDouble(i++, comissaoPro);
                    pst.setString(i++, fit(cstproPis, 2));
                    pst.setString(i++, fit(cstproCofins, 2));
                    pst.setString(i++, fit(localizacao, 40));
                    pst.setDouble(i++, valorCompra);
                    pst.setDouble(i++, valorCompra);
                    setIntOrNull(pst, i++, idNcm);
                    setIntOrNull(pst, i++, idCest);
                    setIntOrNull(pst, i++, idCategoria);
                    setIntOrNull(pst, i++, idSubcategoria);
                    setIntOrNull(pst, i++, idFabricante);
                    setIntOrNull(pst, i++, idUnidade);
                    pst.setInt(i++, cstCfop[0]);
                    pst.setInt(i++, cstCfop[1]);
                    setIntOrNull(pst, i++, idFornecedor);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[SgaProdutoStep] codigo=" + codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto=" + fit(nome, 40) + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo PRODUTOS: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    /** PROREFERENCIA.IDPRODUTO → {IDFORNECEDOR, REFERENCIAPRODUTO}. Último match vence. */
    private static Map<String, String[]> carregarProReferencia(Connection fb) {
        Map<String, String[]> mapa = new HashMap<>();
        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT IDPRODUTO, IDFORNECEDOR, REFERENCIAPRODUTO FROM PROREFERENCIA");
            while (rs.next()) {
                String idProduto = s(rs.getString(1));
                if (idProduto.isEmpty()) continue;
                mapa.put(idProduto, new String[]{ s(rs.getString(2)), s(rs.getString(3)) });
            }
        } catch (SQLException e) { LOG.warning("[SgaProdutoStep] carregarProReferencia: " + e.getMessage()); }
        finally { close(rs); close(st); }
        return mapa;
    }

    /** SUM(RESUMOESTOQUEMES.SALDO) agrupado por IDPRODUTO. */
    private static Map<String, Double> carregarEstoque(Connection fb) {
        Map<String, Double> mapa = new HashMap<>();
        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT IDPRODUTO, SUM(SALDO) FROM RESUMOESTOQUEMES GROUP BY IDPRODUTO");
            while (rs.next()) {
                String idProduto = s(rs.getString(1));
                if (idProduto.isEmpty()) continue;
                mapa.put(idProduto, numBR(rs.getString(2)));
            }
        } catch (SQLException e) { LOG.warning("[SgaProdutoStep] carregarEstoque: " + e.getMessage()); }
        finally { close(rs); close(st); }
        return mapa;
    }

    private static Map<String, Integer> mapaStr(MigracaoContext ctx, String chave) {
        Map<String, Integer> m = (Map<String, Integer>) ctx.get(chave);
        return m != null ? m : new HashMap<>();
    }
    private static void setIntOrNull(PreparedStatement pst, int idx, Integer v) throws SQLException {
        if (v != null) pst.setInt(idx, v); else pst.setNull(idx, Types.INTEGER);
    }
    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto", "rollback SgaProdutoStep");
    }
}

package br.com.lcsistemas.syspdv.cmm.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * CMM SISTEMAS (SQL Server dbo.Produtos + EstFil) → lc_sistemas.produto
 *
 * <p>SCRIPT: source onde {@code length(trim(Produto))>=1}. codigo=CodPro;
 * codigo_barras=IF(len(CodBar)&gt;14,'',CodBar); referencia=IF(len(CodBar)&gt;14,CodBar,Referencia);
 * (correção pós-insert do SCRIPT: codigo_barras='' quando igual a codigo — aplicada aqui inline);
 * trib_genero=substr(NCM,1,2); pode_balanca=IF(ExportarBalanca=0,'N','S');
 * med_usoprolongado=IF(UsoProlongado='N','NAO','SIM'); trib_pisaliqsaida=PisSaida;
 * trib_cofinsaliqsaida=CofinsSaida; trib_pissaida=trib_cofinssaida=CSTPCSai (mesmo valor,
 * conforme SCRIPT); trib_icmsaliqsaida=IcmsVenda; med_precovendafpop=PrecoFPopular;
 * rms_med=RegistroMS; estoque=EstFil.Estoque do CodFil=1 (LEFT JOIN); id_empresa=1.
 *
 * <p>pode_fracionado: 'N' por padrão, 'S' quando {@code Unidades.decfracao > 0} para a
 * unidade do produto (ver {@link CmmUnidadeStep#execute}, mapa "mapaDecfracaoCmm").
 *
 * <p>CST/CFOP por REGIME (SCRIPT, ids fixos — os mesmos ids da tabela lc_sistemas.cst
 * seedada em banco_novo.sql: 1='00'/A, 5='40'/A, 10='61'/A, 15='102'/B, 19='203'/B,
 * 20='300'/B, 22='500'/B):
 * SIMPLES: SUBSTITUICAO TRIBUTARIA→22, ISENTO→19, NAO INCIDENCIA→20, senão→15.
 * NORMAL:  SUBSTITUICAO TRIBUTARIA→10, ISENTO→5,  NAO INCIDENCIA→5,  senão→1.
 * id_cfop = (id_cst IN (9,22)) ? 355 : 289. Tributo não resolvido (CodTri sem match em
 * Tributos) → id_cst/id_cfop ficam NULL (o SCRIPT usa INNER JOIN; sem casar, a linha não é
 * atualizada) — o AjusteGeralStep compartilhado aplica o default (289/15) depois.
 */
@SuppressWarnings("unchecked")
public class CmmProdutoStep extends StepBase {

    @Override public String getNome() { return "ProdutoStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = 100000", "reset AI produto");

        boolean simples = "SIMPLES".equalsIgnoreCase(ctx.getConfig().getRegimeTributario());

        Map<String, Integer> mapaCat    = mapa(ctx, "mapaCategoriaCmm");
        Map<String, Integer> mapaFab    = mapa(ctx, "mapaFabricanteCmm");
        Map<String, Integer> mapaUni    = mapa(ctx, "mapaUnidadeCmm");
        Map<String, Integer> mapaDecFr  = mapa(ctx, "mapaDecfracaoCmm");
        Map<String, Integer> mapaNcm    = mapa(ctx, "mapaNcmCmm");
        Map<String, Integer> mapaCest   = mapa(ctx, "mapaCestCmm");
        Map<String, String>  mapaTributo = carregarTributos(ms);

        int ins = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery(
                "SELECT p.CodPro, p.Produto, p.CodBar, p.Referencia, p.DescontoMax, p.Comissao, " +
                "p.PrecoCompra, p.PrecoCusto, p.PrecoVenda, p.PrecoAtacado, p.NCM, p.DataCadastro, " +
                "p.Ativo, p.EstoqueMin, p.QtdeAtacado, p.PesoBruto, p.CustoMedio, p.PesoLiquido, " +
                "p.ExportarBalanca, p.PrecoFPopular, p.IcmsVenda, p.Cor, p.EstoqueMax, p.RegistroMS, " +
                "p.PrecoVdaCx, p.UsoProlongado, p.PisSaida, p.CofinsSaida, p.CSTPCSai, p.CEST, " +
                "p.CodGru, p.CodMar, p.CodUni, p.CodTri, e.Estoque " +
                "FROM dbo.Produtos p LEFT JOIN dbo.EstFil e ON e.CodPro = p.CodPro AND e.CodFil = 1 " +
                "WHERE LEN(LTRIM(RTRIM(ISNULL(p.Produto,'')))) >= 1");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.produto(" +
                "codigo, nome, codigo_barras, referencia, desconto_max, comissao, preco_compra, preco_custo, " +
                "preco_venda, preco_venda2, trib_genero, datahora_cadastro, ativo, estoque_minimo, estoque, " +
                "qtd_minimapv2, peso_bruto, custo_medio, peso_liquido, pode_balanca, med_precovendafpop, " +
                "trib_icmsaliqsaida, descricao, estoque_max, rms_med, preco_venda3, med_usoprolongado, " +
                "trib_pisaliqsaida, trib_cofinsaliqsaida, trib_pissaida, trib_cofinssaida, " +
                "id_categoria, id_fabricante, id_unidade, pode_fracionado, id_cst, id_cfop, id_ncm, id_cest, " +
                "id_empresa) " +
                "VALUES (?,?,?,?,?,?,?,?, ?,?,?,?,?,?,?, ?,?,?,?,?,?, ?,?,?,?,?,?, ?,?,?,?, " +
                "?,?,?,?,?,?,?,?, 1)");

            while (rs.next()) {
                String nome = s(rs.getString("Produto"));
                if (nome.isEmpty()) { contarIgnorados(ctx, 1); continue; }

                String codigo = s(rs.getString("CodPro"));
                String codBar = s(rs.getString("CodBar"));
                String codigoBarras = codBar.length() > 14 ? "" : codBar;
                String referencia   = codBar.length() > 14 ? codBar : s(rs.getString("Referencia"));
                if (codigoBarras.equals(codigo)) codigoBarras = ""; // correção pós-insert do SCRIPT

                String ncmRaw = s(rs.getString("NCM"));
                String genero = ncmRaw.length() >= 2 ? ncmRaw.substring(0, 2) : "";

                double descontoMax = clamp(numBR(rs, "DescontoMax"));
                double comissao    = clamp(numBR(rs, "Comissao"));
                double precoCompra = clamp(numBR(rs, "PrecoCompra"));
                double precoCusto  = clamp(numBR(rs, "PrecoCusto"));
                double precoVenda  = clamp(numBR(rs, "PrecoVenda"));
                double precoAtacado = clamp(numBR(rs, "PrecoAtacado"));
                Date   dataCad     = safeGetDate(rs, "DataCadastro");
                boolean ativo      = rs.getBoolean("Ativo");
                double estoqueMin  = clamp(numBR(rs, "EstoqueMin"));
                double qtdeAtacado = clamp(numBR(rs, "QtdeAtacado"));
                double pesoBruto   = clamp(numBR(rs, "PesoBruto"));
                double custoMedio  = clamp(numBR(rs, "CustoMedio"));
                double pesoLiquido = clamp(numBR(rs, "PesoLiquido"));
                boolean exportarBalanca = rs.getBoolean("ExportarBalanca");
                double precoFPopular = clamp(numBR(rs, "PrecoFPopular"));
                double icmsVenda   = clamp(numBR(rs, "IcmsVenda"));
                String cor         = s(rs.getString("Cor"));
                double estoqueMax  = clamp(numBR(rs, "EstoqueMax"));
                long registroMs = rs.getLong("RegistroMS");
                String rmsMed = rs.wasNull() ? "" : String.valueOf(registroMs);
                double precoVdaCx  = clamp(numBR(rs, "PrecoVdaCx"));
                String usoProlongado = s(rs.getString("UsoProlongado"));
                double pisSaida    = clamp(numBR(rs, "PisSaida"));
                double cofinsSaida = clamp(numBR(rs, "CofinsSaida"));
                String cstpcSai    = s(rs.getString("CSTPCSai"));
                double estoque     = clamp(numBR(rs, "Estoque"));

                String codGru = rs.getString("CodGru"); Integer idCategoria = codGru == null ? null : mapaCat.get(codGru.trim());
                String codMar = rs.getString("CodMar"); Integer idFabricante = codMar == null ? null : mapaFab.get(codMar.trim());
                String codUni = rs.getString("CodUni");
                Integer idUnidade = codUni == null ? null : mapaUni.get(codUni.trim());
                String podeFracionado = "N";
                if (codUni != null) {
                    Integer decFr = mapaDecFr.get(codUni.trim());
                    if (decFr != null && decFr > 0) podeFracionado = "S";
                }

                String ncmNorm = CmmNcmStep.norm(ncmRaw);
                Integer idNcm = (ncmNorm.length() == 8) ? mapaNcm.get(ncmNorm) : null;
                String cestNorm = CmmCestStep.corrigir(s(rs.getString("CEST")));
                Integer idCest = (cestNorm.length() == 7) ? mapaCest.get(cestNorm) : null;

                String medUsoProlongado = "N".equalsIgnoreCase(usoProlongado) ? "NAO" : "SIM";
                String podeBalanca = exportarBalanca ? "S" : "N";

                String codTri = rs.getString("CodTri");
                String tributo = codTri == null ? null : mapaTributo.get(codTri.trim());
                int[] cstCfop = resolverCstCfop(tributo, simples);
                Integer idCst = cstCfop[0] < 0 ? null : cstCfop[0];
                Integer idCfop = cstCfop[1] < 0 ? null : cstCfop[1];

                try {
                    int i = 1;
                    pst.setString(i++, fit(codigo, 50));
                    pst.setString(i++, fit(nome, 250));
                    pst.setString(i++, fit(codigoBarras, 15));
                    pst.setString(i++, fit(referencia, 50));
                    pst.setDouble(i++, descontoMax);
                    pst.setDouble(i++, comissao);
                    pst.setDouble(i++, precoCompra);
                    pst.setDouble(i++, precoCusto);
                    pst.setDouble(i++, precoVenda);
                    pst.setDouble(i++, precoAtacado);
                    pst.setString(i++, fit(genero, 3));
                    if (dataCad != null) pst.setDate(i++, dataCad); else pst.setNull(i++, Types.DATE);
                    pst.setString(i++, ativo ? "1" : "0");
                    pst.setDouble(i++, estoqueMin);
                    pst.setDouble(i++, estoque);
                    pst.setDouble(i++, qtdeAtacado);
                    pst.setDouble(i++, pesoBruto);
                    pst.setDouble(i++, custoMedio);
                    pst.setDouble(i++, pesoLiquido);
                    pst.setString(i++, podeBalanca);
                    pst.setDouble(i++, precoFPopular);
                    pst.setDouble(i++, icmsVenda);
                    pst.setString(i++, fit(cor, 30));
                    pst.setDouble(i++, estoqueMax);
                    pst.setString(i++, fit(rmsMed, 30));
                    pst.setDouble(i++, precoVdaCx);
                    pst.setString(i++, medUsoProlongado);
                    pst.setDouble(i++, pisSaida);
                    pst.setDouble(i++, cofinsSaida);
                    pst.setString(i++, fit(cstpcSai, 2));
                    pst.setString(i++, fit(cstpcSai, 2));
                    setIntOrNull(pst, i++, idCategoria);
                    setIntOrNull(pst, i++, idFabricante);
                    setIntOrNull(pst, i++, idUnidade);
                    pst.setString(i++, podeFracionado);
                    setIntOrNull(pst, i++, idCst);
                    setIntOrNull(pst, i++, idCfop);
                    setIntOrNull(pst, i++, idNcm);
                    setIntOrNull(pst, i++, idCest);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[CmmProdutoStep] codigo=" + codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto=" + fit(nome, 40) + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo Produtos: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    // ── CST/CFOP por regime (espelha o SCRIPT, ids fixos — ver Javadoc da classe) ──

    private static int[] resolverCstCfop(String tributo, boolean simples) {
        if (tributo == null) return new int[]{ -1, -1 };
        String t = tributo.trim().toUpperCase();
        int idCst;
        if (simples) {
            if ("SUBSTITUICAO TRIBUTARIA".equals(t))      idCst = 22;
            else if ("ISENTO".equals(t))                  idCst = 19;
            else if ("NAO INCIDENCIA".equals(t))           idCst = 20;
            else                                           idCst = 15;
        } else {
            if ("SUBSTITUICAO TRIBUTARIA".equals(t))      idCst = 10;
            else if ("ISENTO".equals(t))                  idCst = 5;
            else if ("NAO INCIDENCIA".equals(t))           idCst = 5;
            else                                           idCst = 1;
        }
        int idCfop = (idCst == 9 || idCst == 22) ? 355 : 289;
        return new int[]{ idCst, idCfop };
    }

    private static Map<String, String> carregarTributos(Connection ms) {
        Map<String, String> mapa = new HashMap<>();
        Statement st = null; ResultSet rs = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery("SELECT CodTri, Tributo FROM dbo.Tributos");
            while (rs.next()) {
                String cod = rs.getString(1);
                String trib = rs.getString(2);
                if (cod != null && trib != null) mapa.put(cod.trim(), trib.trim());
            }
        } catch (SQLException e) { LOG.warning("[CmmProdutoStep] carregarTributos: " + e.getMessage()); }
        finally { close(rs); close(st); }
        return mapa;
    }

    private static Map<String, Integer> mapa(MigracaoContext ctx, String chave) {
        Map<String, Integer> m = (Map<String, Integer>) ctx.get(chave);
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
    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto", "rollback CmmProdutoStep");
    }
}

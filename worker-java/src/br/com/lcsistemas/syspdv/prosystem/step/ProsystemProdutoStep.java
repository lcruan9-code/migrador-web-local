package br.com.lcsistemas.syspdv.prosystem.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * PROSYSTEM (MySQL prosystem.produto + generico + estoque + estoque_lote +
 * produto_cod_barra + tributacao) → lc_sistemas.produto
 *
 * <p>1 - SCRIPT.txt (linhas 119-153, 157-234, 297-309): a linha final de INSERT (307-309)
 * é a fonte de verdade das colunas de destino. Em vez de replicar a dança de
 * {@code ALTER TABLE ... ADD COLUMN} + múltiplos {@code UPDATE} de staging feita no .txt
 * (a origem lá é gravável, um único banco), este step resolve as mesmas ligações via mapas
 * em memória pré-carregados (mesmo padrão de STI3/GALAGO/RM):
 * <ul>
 *   <li>categoria/subcategoria/unidade/fabricante/fornecedor/ncm/cest/cst — mapas dos steps
 *       anteriores;</li>
 *   <li>generico (portaria_med, med_classeterapeutica, principio_ativo→descricao) — mapa
 *       {@code codigo → dados}, só {@code filial=1}, com as correções de
 *       lista_controlado/classe terapêutica do .txt (linhas 129-145);</li>
 *   <li>tributacao (aliquota) — mapa {@code codigo → aliquota};</li>
 *   <li>estoque (estoque/minimo/maximo) — mapa {@code produto → dados}, só {@code filial=1};</li>
 *   <li>estoque_lote (rms_med, formatado X.XXXX.XXXX.XXX-X) — mapa {@code produto → registro_ms
 *       de 13 dígitos}, só {@code filial=1};</li>
 *   <li>produto_cod_barra (codigo_barras) — mapa {@code produto → primeiro cod_barra válido},
 *       excluindo 'SEM GTIN' e produto='0'.</li>
 * </ul>
 *
 * <p><b>Pendência:</b> o .txt original faz várias passadas de deduplicação/prioridade sobre
 * {@code produto_cod_barra} (comprimento &lt;10, &gt;14, dedup por "deletar='S'") antes de
 * decidir {@code referencia} e {@code codigo_barras} finais. Aqui simplificamos para "primeiro
 * código de barras válido do produto" — reconferir contra uma amostra real quando o banco
 * de origem chegar.
 *
 * <p>CST/CFOP: ver {@link ProsystemCstCfopStep}. CFOP final = 355 se id_cst resolvido for
 * 9 ou 22 (ambos "cobrado anteriormente por ST", seed fixo do schema), senão 289 — regra
 * literal do .txt (linha 180), independente do regime.
 *
 * <p>Monta {@code ctx["mapaProdutoProsystem"]}: produto.codigo(String) → produto.id,
 * consumido pelo {@link ProsystemLoteStep}.
 */
@SuppressWarnings("unchecked")
public class ProsystemProdutoStep extends StepBase {

    @Override public String getNome() { return "ProdutoStep"; }

    private static final int CFOP_ST    = 355;
    private static final int CFOP_VENDA = 289;

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my     = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = 100000", "reset AI produto");

        boolean simples = "SIMPLES".equalsIgnoreCase(ctx.getConfig().getRegimeTributario());

        Map<String, Integer>  mapaNcm    = ctx.getMapaNcm();
        Map<String, Integer>  mapaCest   = ctx.getMapaCest();
        Map<String, Integer>  mapaUnid   = ctx.getMapaUnidade();
        Map<Integer, Integer> mapaCat    = (Map<Integer, Integer>) ctx.get("mapaCategoriaProsystem");
        Map<Integer, Integer> mapaSub    = (Map<Integer, Integer>) ctx.get("mapaSubcategoriaProsystem");
        Map<Integer, Integer> mapaFab    = (Map<Integer, Integer>) ctx.get("mapaFabricanteProsystem");
        Map<Integer, Integer> mapaForn   = (Map<Integer, Integer>) ctx.get("mapaFornecedorProsystem");
        Map<String, Integer>  mapaCstA   = (Map<String, Integer>) ctx.get("mapaCstA");
        Map<String, Integer>  mapaCstB   = (Map<String, Integer>) ctx.get("mapaCstB");
        if (mapaNcm  == null) mapaNcm  = new HashMap<>();
        if (mapaCest == null) mapaCest = new HashMap<>();
        if (mapaUnid == null) mapaUnid = new HashMap<>();
        if (mapaCat  == null) mapaCat  = new HashMap<>();
        if (mapaSub  == null) mapaSub  = new HashMap<>();
        if (mapaFab  == null) mapaFab  = new HashMap<>();
        if (mapaForn == null) mapaForn = new HashMap<>();
        if (mapaCstA == null) mapaCstA = new HashMap<>();
        if (mapaCstB == null) mapaCstB = new HashMap<>();

        Map<Integer, String[]> mapaGenerico   = carregarGenerico(origem);
        Map<Integer, Double>   mapaTributacao = carregarTributacao(origem);
        Map<String, double[]>  mapaEstoque    = carregarEstoque(origem);
        Map<String, String>    mapaRms        = carregarRms(origem);
        Map<String, String>    mapaBarras     = carregarBarras(origem);

        int ins = 0, err = 0;
        Map<String, Integer> mapaProduto = new HashMap<>();
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT codigo, nome, referencia, localizacao, ipi, venda, desconto, promocao, " +
                "promocao_inicio, promocao_fim, venda2, venda3, peso_bruto, peso_liquido, " +
                "percentual_reducao_icms, item_balanca, ncm, cest, codigo_anp, fcp, comissao1, " +
                "custo, embalagem, cadastro, grupo, sub_grupo, unidade, fabricante, fornecedor, " +
                "generico, csosn, codigo_tributacao, lista " +
                "FROM prosystem.produto WHERE nome IS NOT NULL AND TRIM(nome) <> ''");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.produto(" +
                "codigo, codigo_barras, nome, descricao, comissao, preco_custo, qtd_embalagem, " +
                "datahora_cadastro, referencia, local, trib_ipialiqsaida, preco_venda, " +
                "desconto_max, preco_promocao, data_promocaoinicial, data_promocaofinal, " +
                "preco_venda2, preco_venda3, peso_bruto, peso_liquido, " +
                "trib_icmsaliqredbasecalcsaida, pode_balanca, trib_genero, comb_cprodanp, " +
                "trib_icmsfcpaliq, id_categoria, id_subcategoria, id_unidade, id_fabricante, " +
                "id_fornecedor, portaria_med, med_classeterapeutica, id_cst, id_cfop, id_ncm, " +
                "id_cest, trib_icmsaliqsaida, estoque, estoque_minimo, estoque_max, rms_med, " +
                "tipo_med, id_empresa) " +
                "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String codigo   = s(rs.getString("codigo"));
                String nome     = s(rs.getString("nome"));
                if (nome.isEmpty()) { contarIgnorados(ctx, 1); continue; }
                String referencia = s(rs.getString("referencia"));
                String local      = s(rs.getString("localizacao"));
                double ipi        = numBR(rs, "ipi");
                double venda      = numBR(rs, "venda");
                double desconto   = numBR(rs, "desconto");
                double promocao   = numBR(rs, "promocao");
                Date   promoIni   = safeGetDate(rs, "promocao_inicio");
                Date   promoFim   = safeGetDate(rs, "promocao_fim");
                double venda2     = numBR(rs, "venda2");
                double venda3     = numBR(rs, "venda3");
                double pesoBruto  = numBR(rs, "peso_bruto");
                double pesoLiq    = numBR(rs, "peso_liquido");
                double reducaoIcms= numBR(rs, "percentual_reducao_icms");
                Integer itemBalanca = toIntOrNull(rs.getString("item_balanca"));
                String ncmRaw     = s(rs.getString("ncm"));
                String cestRaw    = s(rs.getString("cest"));
                String codigoAnp  = s(rs.getString("codigo_anp"));
                double fcp        = numBR(rs, "fcp");
                double comissao1  = numBR(rs, "comissao1");
                double custo      = numBR(rs, "custo");
                double embalagem  = numBR(rs, "embalagem");
                Date   cadastro   = safeGetDate(rs, "cadastro");
                int    grupo      = intOr0(rs.getString("grupo"));
                int    subGrupo   = intOr0(rs.getString("sub_grupo"));
                String unidade    = s(rs.getString("unidade")).toUpperCase();
                int    fabricante = intOr0(rs.getString("fabricante"));
                int    fornecedor = intOr0(rs.getString("fornecedor"));
                int    generico   = intOr0(rs.getString("generico"));
                String csosn      = s(rs.getString("csosn"));
                int    codTrib    = intOr0(rs.getString("codigo_tributacao"));
                String lista      = s(rs.getString("lista"));

                String ncmClean  = ProsystemNcmStep.limpar(ncmRaw);
                String cestClean = ProsystemNcmStep.limpar(cestRaw);
                String genero    = ncmClean.length() >= 2 ? ncmClean.substring(0, 2) : "";
                Integer idNcm     = ncmClean.length() == 8 ? mapaNcm.get(ncmClean) : null;
                Integer idCest    = cestClean.length() == 7 ? mapaCest.get(cestClean) : null;
                Integer idCategoria    = mapaCat.get(grupo);
                Integer idSubcategoria = mapaSub.get(subGrupo);
                Integer idUnidade      = mapaUnid.get(ProsystemUnidadeStep.corrigir(unidade));
                Integer idFabricante   = mapaFab.get(fabricante);
                Integer idFornecedor   = mapaForn.get(fornecedor);

                String[] gen = mapaGenerico.get(generico);
                String portariaMed  = gen != null ? gen[0] : "";
                String classeTerap  = gen != null ? gen[1] : null;
                String descricao    = gen != null ? gen[2] : "";

                Integer idCst;
                if (simples) {
                    String cod = ProsystemCstCfopStep.resolverCodigoSimples(csosn, mapaCstB);
                    idCst = mapaCstB.get(cod);
                } else {
                    String cod = csosn.isEmpty() ? "00" : csosn;
                    idCst = mapaCstA.get(cod);
                    if (idCst == null) idCst = mapaCstA.get("00");
                }
                int idCfop = (idCst != null && (idCst == 9 || idCst == 22)) ? CFOP_ST : CFOP_VENDA;

                Double aliquotaTrib = mapaTributacao.get(codTrib);
                double icmsAliqSaida = aliquotaTrib != null ? aliquotaTrib : 0;

                double[] estoqueInfo = mapaEstoque.get(codigo);
                double estoque       = estoqueInfo != null ? estoqueInfo[0] : 0;
                double estoqueMin    = estoqueInfo != null ? estoqueInfo[1] : 0;
                double estoqueMax    = estoqueInfo != null ? estoqueInfo[2] : 0;

                String rmsRaw = mapaRms.get(codigo);
                String rms    = formatarRms(rmsRaw);

                String tipoMed = resolverTipoMed(lista);

                String codigoBarras = mapaBarras.getOrDefault(codigo, "");
                if (referencia.isEmpty() && codigoBarras.length() >= 10 && codigoBarras.length() <= 14) {
                    referencia = codigoBarras;
                }

                try {
                    int i = 1;
                    pst.setString(i++, fit(codigo, 50));
                    pst.setString(i++, fit(codigoBarras, 15));
                    pst.setString(i++, fit(nome, 250));
                    pst.setString(i++, fit(descricao, 250));
                    pst.setDouble(i++, comissao1);
                    pst.setDouble(i++, custo);
                    pst.setDouble(i++, embalagem);
                    if (cadastro != null) pst.setDate(i++, cadastro); else pst.setNull(i++, Types.TIMESTAMP);
                    pst.setString(i++, fit(referencia, 50));
                    pst.setString(i++, fit(local, 80));
                    pst.setDouble(i++, ipi);
                    pst.setDouble(i++, venda);
                    pst.setDouble(i++, desconto);
                    pst.setDouble(i++, promocao);
                    if (promoIni != null) pst.setDate(i++, promoIni); else pst.setNull(i++, Types.DATE);
                    if (promoFim != null) pst.setDate(i++, promoFim); else pst.setNull(i++, Types.DATE);
                    pst.setDouble(i++, venda2);
                    pst.setDouble(i++, venda3);
                    pst.setDouble(i++, pesoBruto);
                    pst.setDouble(i++, pesoLiq);
                    pst.setDouble(i++, reducaoIcms);
                    pst.setString(i++, (itemBalanca != null && itemBalanca == 1) ? "S" : "N");
                    pst.setString(i++, fit(genero, 3));
                    pst.setString(i++, fit(codigoAnp, 10));
                    pst.setDouble(i++, fcp);
                    setIntOrNull(pst, i++, idCategoria);
                    setIntOrNull(pst, i++, idSubcategoria);
                    setIntOrNull(pst, i++, idUnidade);
                    setIntOrNull(pst, i++, idFabricante);
                    setIntOrNull(pst, i++, idFornecedor);
                    pst.setString(i++, fit(portariaMed, 15));
                    if (classeTerap != null) pst.setString(i++, fit(classeTerap, 18)); else pst.setNull(i++, Types.VARCHAR);
                    setIntOrNull(pst, i++, idCst);
                    pst.setInt(i++, idCfop);
                    setIntOrNull(pst, i++, idNcm);
                    setIntOrNull(pst, i++, idCest);
                    pst.setDouble(i++, icmsAliqSaida);
                    pst.setDouble(i++, estoque);
                    pst.setDouble(i++, estoqueMin);
                    pst.setDouble(i++, estoqueMax);
                    pst.setString(i++, fit(rms, 20));
                    if (tipoMed != null) pst.setString(i, fit(tipoMed, 12)); else pst.setNull(i, Types.VARCHAR);
                    pst.executeUpdate();

                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next() && !codigo.isEmpty()) mapaProduto.put(codigo, gk.getInt(1));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[ProsystemProdutoStep] codigo=" + codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto codigo=" + codigo + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo produto: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put("mapaProdutoProsystem", mapaProduto);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    /** generico.codigo → [portaria_med(lista_controlado corrigida), classe_terapeutica(corrigida), descricao(principio_ativo)]. */
    private Map<Integer, String[]> carregarGenerico(Connection origem) {
        Map<Integer, String[]> mapa = new HashMap<>();
        Statement st = null; ResultSet rs = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT codigo, lista_controlado, tipo_classe_terapeutica, descricao " +
                "FROM prosystem.generico WHERE filial = 1");
            while (rs.next()) {
                int codigo = rs.getInt(1);
                String listaControlado = corrigirListaControlada(s(rs.getString(2)));
                String classeTerap     = corrigirClasseTerapeutica(s(rs.getString(3)));
                String descricao       = s(rs.getString(4));
                mapa.put(codigo, new String[]{ listaControlado, classeTerap, descricao });
            }
        } catch (SQLException e) {
            LOG.warning("[ProsystemProdutoStep] generico: " + e.getMessage());
        } finally { close(rs); close(st); }
        return mapa;
    }

    /** CORRECAO LISTA PADRAO LC (1 - SCRIPT.txt linhas 129-140). */
    private static String corrigirListaControlada(String v) {
        switch (v) {
            case "A1": return "R. AMARELA: A1";
            case "A2": return "R. AMARELA: A2";
            case "A3": return "R. AMARELA: A3";
            case "B1": return "R. AZUL: B1";
            case "B2": return "R. AZUL: B2";
            case "C1": return "R. BRANCA: C1";
            case "C2": return "R. BRANCA: C2";
            case "C3": return "R. BRANCA: C3";
            case "C4": return "R. BRANCA: C4";
            case "C5": return "R. BRANCA: C5";
            default:   return v;
        }
    }

    /** CORRECAO CLASSE TERAPEUTICA PADRAO LC (1 - SCRIPT.txt linhas 142-145). */
    private static String corrigirClasseTerapeutica(String v) {
        if (v.isEmpty()) return null;
        String upper = v.toUpperCase();
        if (upper.contains("ANTIMICROBIANO")) return "ANTIMICROBIANO";
        if (upper.contains("CONTROLE ESPECIAL")) return "CONTROLE ESPECIAL";
        return v;
    }

    private Map<Integer, Double> carregarTributacao(Connection origem) {
        Map<Integer, Double> mapa = new HashMap<>();
        Statement st = null; ResultSet rs = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery("SELECT codigo, aliquota FROM prosystem.tributacao");
            while (rs.next()) mapa.put(rs.getInt("codigo"), numBR(rs, "aliquota"));
        } catch (SQLException e) {
            LOG.warning("[ProsystemProdutoStep] tributacao: " + e.getMessage());
        } finally { close(rs); close(st); }
        return mapa;
    }

    /** produto(codigo) → [estoque, minimo, maximo] — só filial=1. */
    private Map<String, double[]> carregarEstoque(Connection origem) {
        Map<String, double[]> mapa = new HashMap<>();
        Statement st = null; ResultSet rs = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT produto, estoque, minimo, maximo FROM prosystem.estoque WHERE filial = 1");
            while (rs.next()) {
                String cod = s(rs.getString("produto"));
                mapa.put(cod, new double[]{ numBR(rs, "estoque"), numBR(rs, "minimo"), numBR(rs, "maximo") });
            }
        } catch (SQLException e) {
            LOG.warning("[ProsystemProdutoStep] estoque: " + e.getMessage());
        } finally { close(rs); close(st); }
        return mapa;
    }

    /** produto(codigo) → registro_ms (13 dígitos), primeiro achado — só filial=1. */
    private Map<String, String> carregarRms(Connection origem) {
        Map<String, String> mapa = new HashMap<>();
        Statement st = null; ResultSet rs = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT produto, registro_ms FROM prosystem.estoque_lote " +
                "WHERE filial = 1 AND LENGTH(TRIM(registro_ms)) = 13");
            while (rs.next()) {
                String cod = s(rs.getString(1));
                mapa.putIfAbsent(cod, s(rs.getString(2)));
            }
        } catch (SQLException e) {
            LOG.warning("[ProsystemProdutoStep] estoque_lote (rms): " + e.getMessage());
        } finally { close(rs); close(st); }
        return mapa;
    }

    /** produto(codigo) → primeiro cod_barra válido (exclui 'SEM GTIN' e produto='0'). */
    private Map<String, String> carregarBarras(Connection origem) {
        Map<String, String> mapa = new HashMap<>();
        Statement st = null; ResultSet rs = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT produto, cod_barra FROM prosystem.produto_cod_barra " +
                "WHERE produto <> '0' AND cod_barra IS NOT NULL AND UPPER(TRIM(cod_barra)) <> 'SEM GTIN'");
            while (rs.next()) {
                String cod = s(rs.getString(1));
                String barra = s(rs.getString(2));
                if (!barra.isEmpty()) mapa.putIfAbsent(cod, barra);
            }
        } catch (SQLException e) {
            LOG.warning("[ProsystemProdutoStep] produto_cod_barra: " + e.getMessage());
        } finally { close(rs); close(st); }
        return mapa;
    }

    /** PADRAO LC: 13 dígitos → X.XXXX.XXXX.XXX-X (1 - SCRIPT.txt linhas 248-251). */
    private static String formatarRms(String raw) {
        if (raw == null) return null;
        String v = raw.trim();
        if (v.length() != 13) return null;
        return v.substring(0, 1) + "." + v.substring(1, 5) + "." + v.substring(5, 9)
            + "." + v.substring(9, 12) + "-" + v.substring(12, 13);
    }

    /** produto.lista → tipo_med (1 - SCRIPT.txt linhas 259-263). */
    private static String resolverTipoMed(String lista) {
        if (lista == null) return null;
        String v = lista.trim();
        if (v.equalsIgnoreCase("Negativa")) return "NEGATIVA";
        if (v.equalsIgnoreCase("N")) return "NEUTRA";
        if (v.toUpperCase().startsWith("POSI")) return "POSITIVA";
        return null;
    }

    private static void setIntOrNull(PreparedStatement pst, int idx, Integer v) throws SQLException {
        if (v != null) pst.setInt(idx, v); else pst.setNull(idx, Types.INTEGER);
    }

    private static String s(String v) { return v != null ? v.trim() : ""; }

    private static int intOr0(String v) {
        Integer n = toIntOrNull(v);
        return n != null ? n : 0;
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto", "rollback ProsystemProdutoStep");
    }
}

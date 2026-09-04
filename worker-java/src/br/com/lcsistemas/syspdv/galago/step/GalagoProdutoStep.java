package br.com.lcsistemas.syspdv.galago.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * GALAGO PRODUTOS → lc_sistemas.produto. Step central: resolve UNIDADE/CATEGORIA/SUBCATEGORIA/
 * NCM/CEST/FABRICANTE/FORNECEDOR, tributação (CST/CFOP por REGIME) e estoque da loja 1.
 * Espelha o bloco PRODUTO do .txt "2 - SCRIPT NOVO.txt" (fonte de verdade).
 *
 * <p><b>Desvio de schema confirmado (SIACO.FDB)</b>: a tabela {@code PRINCIPIO_ATIVO} citada no
 * .txt NÃO existe nesta origem (conferido via RDB$RELATIONS). Os dados de medicamento já vêm
 * embutidos em colunas próprias de PRODUTOS: {@code MED_NEGPOS} (POSITIVA/NEGATIVA → tipo_med),
 * {@code TIPOMEDICACAO} (→ linha_med), {@code ANVISA} (registro de 13 dígitos → rms_med, mesmo
 * formato {@code X.XXXX.XXXX.XXX-X} do .txt) e {@code PRINCIPIOATIVO} (→ descricao). Se um banco
 * de outro cliente GALAGO tiver a tabela PRINCIPIO_ATIVO, o step detecta via
 * {@link #probeColumns} e usa o join original do .txt (BARRAS=codigo_barra) automaticamente.
 *
 * <p><b>codigo_barra usado no join de FORNECEDOR é o ORIGINAL</b> (antes das correções de
 * códigos que o .txt aplica só depois, no bloco PRODUTO) — mesma ordem do .txt.
 *
 * <p><b>CODIGOBALANCA é INTEGER na origem real</b> (não VARCHAR como o .txt staging sugere):
 * tratado como "sem balança" quando NULL ou 0, igual ao {@code codigobalanca='0'} do .txt.
 *
 * <p><b>CST/CFOP por REGIME</b> ({@code ctx.getConfig().getRegimeTributario()}):
 * SIMPLES (tabela B) → codigotributario = situacao_tributaria (default '102' se vazio/nulo).
 * NORMAL (tabela A) → codigotributario = situacao_tributaria, com de-para
 * vazio/nulo/'000'→'00', '040'→'41', '500'→'60'. id_cfop = 355 quando o código resolvido é
 * '60' ou '500' (== id 9/22 da tabela cst do .txt), senão 289.
 *
 * <p><b>estoque</b> = ESTOQUE.ESTOQUE onde CODLOJA=1, casado por ESTOQUE.CODIGO (INTEGER) com
 * PRODUTOS.CODIGO convertido para int (PRODUTOS.CODIGO é VARCHAR(15) na origem real).
 */
public class GalagoProdutoStep extends GalagoStepBase {

    // Lookups destino
    private final Map<String, Integer> ncmToId = new HashMap<>();
    private final Map<String, Integer> unidToId = new HashMap<>();
    private final Map<String, Integer> fabToId = new HashMap<>();
    private final Map<String, Integer> cestToId = new HashMap<>();
    private final Map<String, Integer> catToId = new HashMap<>();
    private final Map<String, Integer> subcatToId = new HashMap<>();
    private final Map<String, Integer> cstA = new HashMap<>();
    private final Map<String, Integer> cstB = new HashMap<>();

    // Lookups origem
    private final Map<String, String> grupoToNomeCategoria = new HashMap<>();   // GRUPOS.GRUPO → NOME_GRUPO (upper)
    private final Map<String, String> subgrupoToNomeSub = new HashMap<>();      // SUBGRUPO.CODIGO → NOMESUBGRUPO (upper)
    private final Map<Integer, Double> estoqueLoja1 = new HashMap<>();          // ESTOQUE.CODIGO (loja 1) → estoque
    private final Map<String, Integer> prodforCodBarraToFornCodigo = new HashMap<>(); // PRODFOR.CODPRODUTOFORNECEDOR → FORNECEDOR
    private final Map<Integer, String> fornecedorCodigoToNome = new HashMap<>(); // FORNECED.CODIGO → NOME (upper)
    private final Map<String, PrincipioAtivo> principioAtivoPorBarras = new HashMap<>();
    private boolean temTabelaPrincipioAtivo;
    private Map<String, Integer> mapaFornecedorPorNome = new HashMap<>();

    private static final Set<String> UNIDADE_LIXO = new LinkedHashSet<>();
    static { UNIDADE_LIXO.add(""); UNIDADE_LIXO.add(","); UNIDADE_LIXO.add("0"); UNIDADE_LIXO.add("1"); UNIDADE_LIXO.add("96"); }

    @Override public String getNome() { return "ProdutoStep"; }

    @Override
    public void prepare(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();
        try {
            loadStrInt(my, "SELECT codigo, id FROM lc_sistemas.ncm", ncmToId, false);
            loadStrInt(my, "SELECT descricao, id FROM lc_sistemas.unidade", unidToId, true);
            loadStrInt(my, "SELECT nome, id FROM lc_sistemas.fabricante", fabToId, true);
            loadStrInt(my, "SELECT cest, id FROM lc_sistemas.cest", cestToId, false);
            loadStrInt(my, "SELECT nome, id FROM lc_sistemas.categoria", catToId, true);
            loadStrInt(my, "SELECT nome, id FROM lc_sistemas.subcategoria", subcatToId, true);

            try (Statement st = my.createStatement();
                 ResultSet rs = st.executeQuery("SELECT id, codigotributario, tabela FROM lc_sistemas.cst")) {
                while (rs.next()) {
                    String cod = s(rs.getString("codigotributario"));
                    String tab = s(rs.getString("tabela"));
                    if ("A".equalsIgnoreCase(tab)) cstA.put(cod, rs.getInt("id"));
                    else if ("B".equalsIgnoreCase(tab)) cstB.put(cod, rs.getInt("id"));
                }
            }

            try (Statement st = fb.createStatement();
                 ResultSet rs = st.executeQuery("SELECT GRUPO, NOME_GRUPO FROM GRUPOS")) {
                while (rs.next()) {
                    String grupo = sCol(rs, "GRUPO");
                    String nome = sCol(rs, "NOME_GRUPO");
                    if (!grupo.isEmpty() && !nome.isEmpty()) grupoToNomeCategoria.put(grupo, nome.toUpperCase());
                }
            }

            try (Statement st = fb.createStatement();
                 ResultSet rs = st.executeQuery("SELECT CODIGO, NOMESUBGRUPO FROM SUBGRUPO")) {
                while (rs.next()) {
                    String cod = sCol(rs, "CODIGO");
                    String nome = sCol(rs, "NOMESUBGRUPO");
                    if (!cod.isEmpty() && !nome.isEmpty()) subgrupoToNomeSub.put(cod, nome.toUpperCase());
                }
            }

            try (Statement st = fb.createStatement();
                 ResultSet rs = st.executeQuery("SELECT CODIGO, ESTOQUE FROM ESTOQUE WHERE CODLOJA = 1")) {
                while (rs.next()) {
                    int codigo = rs.getInt("CODIGO");
                    if (!rs.wasNull()) estoqueLoja1.put(codigo, clampD(rs.getDouble("ESTOQUE")));
                }
            }

            try (Statement st = fb.createStatement();
                 ResultSet rs = st.executeQuery("SELECT CODPRODUTOFORNECEDOR, FORNECEDOR FROM PRODFOR")) {
                while (rs.next()) {
                    String cb = sCol(rs, "CODPRODUTOFORNECEDOR");
                    int fornCod = rs.getInt("FORNECEDOR");
                    if (!cb.isEmpty() && !rs.wasNull() && !prodforCodBarraToFornCodigo.containsKey(cb)) {
                        prodforCodBarraToFornCodigo.put(cb, fornCod); // primeira ocorrência vence
                    }
                }
            }

            try (Statement st = fb.createStatement();
                 ResultSet rs = st.executeQuery("SELECT CODIGO, NOME FROM FORNECED")) {
                while (rs.next()) {
                    int codigo = rs.getInt("CODIGO");
                    if (!rs.wasNull()) fornecedorCodigoToNome.put(codigo, sCol(rs, "NOME").toUpperCase());
                }
            }

            // PRINCIPIO_ATIVO: existe em alguns bancos GALAGO, ausente no SIACO.FDB (confirmado).
            // SELECT adaptativo — se a tabela não existir, probeColumns retorna vazio e o
            // fallback (colunas próprias de PRODUTOS) é usado no execute().
            Set<String> paCols = probeColumns(fb, "PRINCIPIO_ATIVO");
            temTabelaPrincipioAtivo = !paCols.isEmpty();
            if (temTabelaPrincipioAtivo) {
                try (Statement st = fb.createStatement();
                     ResultSet rs = st.executeQuery(
                         "SELECT BARRAS, TIPO_LISTA, TIPO, MS, DESCRICAO FROM PRINCIPIO_ATIVO WHERE BARRAS IS NOT NULL")) {
                    while (rs.next()) {
                        String barras = sCol(rs, "BARRAS");
                        if (barras.isEmpty()) continue;
                        PrincipioAtivo pa = new PrincipioAtivo();
                        pa.tipoLista = sCol(rs, "TIPO_LISTA").toUpperCase();
                        String tipo = sCol(rs, "TIPO");
                        pa.tipo = tipo.isEmpty() ? "" : tipo.toUpperCase();
                        String ms = sCol(rs, "MS");
                        pa.ms = (ms.length() == 12) ? ("0" + ms) : ms; // correção do .txt
                        pa.descricao = sCol(rs, "DESCRICAO").toUpperCase();
                        principioAtivoPorBarras.put(barras, pa);
                    }
                }
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro carregando lookups: " + e.getMessage(), e);
        }

        Object m = ctx.get("mapaFornecedorGalagoPorNome");
        if (m instanceof Map) {
            @SuppressWarnings("unchecked") Map<String, Integer> mm = (Map<String, Integer>) m;
            mapaFornecedorPorNome = mm;
        }

        LOG.info("[GalagoProdutoStep] lookups: ncm=" + ncmToId.size() + " unid=" + unidToId.size()
            + " fab=" + fabToId.size() + " cest=" + cestToId.size() + " cat=" + catToId.size()
            + " subcat=" + subcatToId.size() + " estoqueLoja1=" + estoqueLoja1.size()
            + " prodfor=" + prodforCodBarraToFornCodigo.size() + " temPrincipioAtivo=" + temTabelaPrincipioAtivo);
    }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto ALTER COLUMN id RESTART WITH 100000", "reset produto AI");

        boolean simples = "SIMPLES".equalsIgnoreCase(ctx.getConfig().getRegimeTributario());

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT CODIGO, DESCRICAO, DESCRICAONF, MARCA, UNIDADE, REFERENCIA, CUSTO_NOTAFISCAL, PRCUSTO, " +
                "PRVENDA, PESOBRUTO, PESOLIQUIDO, GRUPO, SUBGRUPO, ESTOQUE_MINIMO, ESTOQUEMAXIMO, CODIGO_BARRA, " +
                "SITUACAO_TRIBUTARIA, CODIGONCM, CEST, CODIGOBALANCA, VRPROMOCAO, DT_CADASTRO, PRVENDAPDV, PERPIS, " +
                "PIS, PERCOFINS, COFINS, TIPOMEDICACAO, PRINCIPIOATIVO, ANVISA, MED_NEGPOS FROM PRODUTOS");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.produto(preco_promocao, tipo_med, linha_med, rms_med, descricao, " +
                "trib_genero, datahora_cadastro, pode_balanca, pode_fracionado, codigo, nome, referencia, " +
                "preco_compra, preco_custo, preco_venda, peso_bruto, peso_liquido, estoque_minimo, estoque_max, " +
                "codigo_barras, preco_venda2, trib_pisaliqsaida, trib_pissaida, trib_cofinsaliqsaida, " +
                "trib_cofinssaida, id_unidade, id_categoria, id_subcategoria, id_cst, id_cfop, id_fornecedor, " +
                "id_ncm, id_cest, estoque, id_fabricante, id_empresa) " +
                "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,1)");

            while (rs.next()) {
                String codigoOrig = sCol(rs, "CODIGO");
                String descricao = sCol(rs, "DESCRICAO");
                String descricaoNf = sCol(rs, "DESCRICAONF");
                String nome = !descricao.isEmpty() ? descricao : descricaoNf;
                if (nome.isEmpty()) { ign++; continue; }

                // ── FORNECEDOR: join usa o codigo_barra ORIGINAL (antes das correções abaixo) ──
                String codigoBarraOriginal = sCol(rs, "CODIGO_BARRA");
                Integer idFornecedor = null;
                Integer fornCodigo = prodforCodBarraToFornCodigo.get(codigoBarraOriginal);
                if (fornCodigo != null) {
                    String fornNome = fornecedorCodigoToNome.get(fornCodigo);
                    if (fornNome != null) idFornecedor = mapaFornecedorPorNome.get(fornNome);
                }

                // ── Correções de código do .txt (ordem exata) ──
                String codigoBarra = codigoBarraOriginal;
                String referencia = sCol(rs, "REFERENCIA");
                if (codigoBarra.contains("SEM G")) codigoBarra = "";
                if (referencia.equals(codigoOrig)) referencia = "";
                if (codigoBarra.length() > 14) referencia = codigoBarra;
                if (codigoBarra.equals(referencia) && !codigoBarra.isEmpty()) codigoBarra = "";

                Integer codigoBalanca = intOrNullCol(rs, "CODIGOBALANCA");
                boolean isBalanca = codigoBalanca != null && codigoBalanca != 0;
                String podeBalanca = isBalanca ? "S" : "N";
                String codigoFinal = isBalanca ? lpad6(codigoBalanca) : codigoOrig;

                // ── Dimensões ──
                String catNome = grupoToNomeCategoria.get(sCol(rs, "GRUPO"));
                Integer idCategoria = catNome != null ? catToId.get(catNome) : null;
                if (catNome != null && referencia.trim().toUpperCase().equals(catNome)) referencia = "";

                String subNome = subgrupoToNomeSub.get(sCol(rs, "SUBGRUPO"));
                Integer idSubcategoria = subNome != null ? subcatToId.get(subNome) : null;

                String ncmPadr = padronizarNcm(sCol(rs, "CODIGONCM"));
                Integer idNcm = ncmPadr.length() == 8 ? ncmToId.get(ncmPadr) : null;

                String cestDigits = digits(sCol(rs, "CEST"));
                Integer idCest = cestDigits.length() == 7 ? cestToId.get(cestDigits) : null;

                String unidadeRaw = sCol(rs, "UNIDADE");
                String unidadeCorrigida = UNIDADE_LIXO.contains(unidadeRaw) ? "UN" : unidadeRaw;
                Integer idUnidade = unidToId.get(unidadeCorrigida.toUpperCase());

                String marca = sCol(rs, "MARCA").trim();
                Integer idFabricante = marca.isEmpty() ? null : fabToId.get(marca.toUpperCase());

                // ── Tributação (CST/CFOP por regime) ──
                String situacao = sCol(rs, "SITUACAO_TRIBUTARIA");
                int[] cstCfop = resolverCstCfop(situacao, simples, cstA, cstB);
                Integer idCst = cstCfop[0] < 0 ? null : cstCfop[0];
                int idCfop = cstCfop[1];

                // ── Estoque (loja 1) ──
                Integer codigoInt = toIntOrNull(codigoOrig);
                double estoque = (codigoInt != null && estoqueLoja1.containsKey(codigoInt))
                    ? estoqueLoja1.get(codigoInt) : 0.0;

                // ── Medicamento (PRINCIPIO_ATIVO se existir; senão colunas próprias de PRODUTOS) ──
                String tipoMed, linhaMed, rmsMed, descricaoMed;
                if (temTabelaPrincipioAtivo && !codigoBarraOriginal.isEmpty()
                        && principioAtivoPorBarras.containsKey(codigoBarraOriginal)) {
                    PrincipioAtivo pa = principioAtivoPorBarras.get(codigoBarraOriginal);
                    tipoMed = pa.tipoLista;
                    linhaMed = pa.tipo;
                    rmsMed = formatarRms(pa.ms);
                    descricaoMed = pa.descricao;
                } else {
                    tipoMed = sCol(rs, "MED_NEGPOS").toUpperCase();
                    linhaMed = sCol(rs, "TIPOMEDICACAO").toUpperCase();
                    rmsMed = formatarRms(sCol(rs, "ANVISA"));
                    descricaoMed = sCol(rs, "PRINCIPIOATIVO").toUpperCase();
                }

                String dataCadastro = (safeGetDate(rs, "DT_CADASTRO") != null
                    ? safeGetDate(rs, "DT_CADASTRO").toString() : new Date(System.currentTimeMillis()).toString())
                    + " " + new java.sql.Time(System.currentTimeMillis());

                String genero = ncmPadr.length() >= 2 ? ncmPadr.substring(0, 2) : "";

                try {
                    pst.setDouble(1, clampD(rs.getDouble("VRPROMOCAO")));   // preco_promocao
                    pst.setString(2, fit(tipoMed, 12));                    // tipo_med
                    pst.setString(3, fit(linhaMed, 30));                   // linha_med
                    pst.setString(4, fit(rmsMed, 20));                     // rms_med
                    pst.setString(5, fit(descricaoMed, 250));              // descricao
                    pst.setString(6, fit(genero, 3));                      // trib_genero
                    pst.setString(7, dataCadastro);                        // datahora_cadastro
                    pst.setString(8, podeBalanca);                         // pode_balanca
                    pst.setString(9, podeBalanca);                         // pode_fracionado (mesma regra do .txt)
                    pst.setString(10, fit(codigoFinal, 50));               // codigo
                    pst.setString(11, fit(nome, 250));                     // nome
                    pst.setString(12, fit(referencia, 50));                // referencia
                    pst.setDouble(13, clampD(rs.getDouble("CUSTO_NOTAFISCAL"))); // preco_compra
                    pst.setDouble(14, clampD(rs.getDouble("PRCUSTO")));    // preco_custo
                    pst.setDouble(15, clampD(rs.getDouble("PRVENDA")));    // preco_venda
                    pst.setDouble(16, clampD(rs.getDouble("PESOBRUTO")));  // peso_bruto
                    pst.setDouble(17, clampD(rs.getDouble("PESOLIQUIDO"))); // peso_liquido
                    pst.setDouble(18, clampD(rs.getDouble("ESTOQUE_MINIMO"))); // estoque_minimo
                    pst.setDouble(19, clampD(rs.getDouble("ESTOQUEMAXIMO"))); // estoque_max
                    pst.setString(20, fit(codigoBarra, 15));               // codigo_barras
                    pst.setDouble(21, clampD(rs.getDouble("PRVENDAPDV"))); // preco_venda2
                    pst.setDouble(22, clampD(rs.getDouble("PERPIS")));     // trib_pisaliqsaida
                    pst.setString(23, fit(sCol(rs, "PIS"), 2));            // trib_pissaida
                    pst.setDouble(24, clampD(rs.getDouble("PERCOFINS")));  // trib_cofinsaliqsaida
                    pst.setString(25, fit(sCol(rs, "COFINS"), 2));         // trib_cofinssaida
                    setIntOrNull(pst, 26, idUnidade);
                    setIntOrNull(pst, 27, idCategoria);
                    setIntOrNull(pst, 28, idSubcategoria);
                    setIntOrNull(pst, 29, idCst);
                    pst.setInt(30, idCfop);
                    setIntOrNull(pst, 31, idFornecedor);
                    setIntOrNull(pst, 32, idNcm);
                    setIntOrNull(pst, 33, idCest);
                    pst.setDouble(34, estoque);
                    setIntOrNull(pst, 35, idFabricante);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    err++;
                    guardarAmostraErro(ctx, "produto codigo=" + codigoOrig + " → " + e.getMessage());
                }
                if ((ins + err + ign) % 500 == 0) { try { my.commit(); } catch (SQLException ex2) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo PRODUTOS: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins); contarIgnorados(ctx, ign); contarErros(ctx, err);
    }

    // ── CST/CFOP por regime (espelha o bloco CST/CFOP do .txt) ──

    /** Retorna [idCst(ou -1 se não resolvido), idCfop]. */
    private static int[] resolverCstCfop(String situacaoRaw, boolean simples,
                                          Map<String, Integer> cstA, Map<String, Integer> cstB) {
        String situacao = situacaoRaw == null ? "" : situacaoRaw.trim();
        String alvo;
        Integer id;
        if (simples) {
            alvo = situacao.isEmpty() ? "102" : situacao;
            id = cstB.get(alvo);
        } else {
            if (situacao.isEmpty() || "000".equals(situacao) || "0".equals(situacao)) alvo = "00";
            else if ("040".equals(situacao) || "40".equals(situacao)) alvo = "41";
            else if ("500".equals(situacao)) alvo = "60";
            else alvo = situacao;
            id = cstA.get(alvo);
        }
        // .txt: id_cfop = CASE id_cst WHEN 9 THEN 355 WHEN 22 THEN 355 ELSE 289 END.
        // id 9 = CST '60' (tabela A) e id 22 = CST '500' (tabela B) no banco_novo.sql —
        // comparação pelo código resolvido é equivalente e não depende da ordem física da tabela.
        int cfop = ("60".equals(alvo) || "500".equals(alvo)) ? 355 : 289;
        return new int[]{ id != null ? id : -1, cfop };
    }

    // ── Helpers locais ──

    private static String padronizarNcm(String raw) {
        if (raw == null) return "";
        return raw.trim()
            .replace(" ", "").replace(",", "").replace(".", "")
            .replace("C", "").replace("R", "").replace("G", "");
    }

    /** Formata RMS no padrão LC (X.XXXX.XXXX.XXX-X) a partir de um registro de 13 dígitos.
     *  Se não tiver exatamente 13 dígitos, não há como aplicar o corte fixo do .txt com
     *  segurança — devolve o valor bruto truncado (nunca inventa dígitos). */
    private static String formatarRms(String raw) {
        String d = digits(raw);
        if (d.length() != 13) return fit(raw, 20);
        return d.substring(0, 1) + "." + d.substring(1, 5) + "." + d.substring(5, 9)
            + "." + d.substring(9, 12) + "-" + d.substring(12, 13);
    }

    private static String lpad6(int v) {
        String s = String.valueOf(v);
        StringBuilder sb = new StringBuilder();
        for (int i = s.length(); i < 6; i++) sb.append('0');
        return sb.append(s).toString();
    }

    private static Integer intOrNullCol(ResultSet rs, String col) throws SQLException {
        int v = rs.getInt(col);
        return rs.wasNull() ? null : v;
    }

    private static class PrincipioAtivo {
        String tipoLista = "", tipo = "", ms = "", descricao = "";
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto", "rollback ProdutoStep");
    }
}

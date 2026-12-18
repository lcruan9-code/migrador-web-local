package br.com.lcsistemas.syspdv.rm.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.text.SimpleDateFormat;
import java.util.HashMap;
import java.util.Map;

/**
 * RM SISTEMAS (SQL Server dbo.tab_estoque) → lc_sistemas.produto
 *
 * <p>SCRIPT RM: source onde len(produtoestoque) &gt;= 1.
 * codigo_barras=IF(len(codigobarras)&gt;14,'',codigobarras); referencia=IF(len(codigobarras)&gt;13,codigobarras,'');
 * codigo=IF(codigoatacorigem=codigobarras,'',codigoatacorigem); nome=produtoestoque;
 * datahora_cadastro=date(datacadastroinf)+hora atual; peso_bruto=peso; preco_compra=precocomprainf;
 * estoque_minimo=qtdminima; estoque=saldoqtd; preco_custo=prcusto; preco_venda(1..4)=prvendavarejo(1..4);
 * trib_icmsaliqsaida=aliquotaicms; trib_pissaida=situacaotrbpis; trib_cofinssaida=situacaotrbconfins;
 * trib_genero=substr(ncmsh,1,2); FKs via mapas; id_cst/id_cfop por REGIME; id_empresa=1; ativo=1.
 *
 * <p>CST/CFOP por REGIME (SCRIPT RM):
 * NORMAL (tabela 'A', base=st): alvo = IF(st not in cst,'00', IF(st=400,'41', IF(st=500,'60',
 *   IF(st=102,'00', st)))); id_cfop = CASE st WHEN 60 THEN 355 WHEN 500 THEN 355 ELSE 289 END.
 * SIMPLES (tabela 'B', base=situacaotrbestoque com limpeza '0.000'→'00'/'60.000'→'60'/'500.000'→'500'):
 *   alvo = IF(v not in cst,'102', IF(v in(0,10),'102', IF(v=20,'102', IF(v in(40,50,51),'300',
 *   IF(v=60,'500', IF(v=90,'900', v)))))); id_cfop = CASE situacaotrbestoque WHEN 60 THEN 355
 *   WHEN 500 THEN 355 ELSE 289 END.
 */
@SuppressWarnings("unchecked")
public class RmProdutoStep extends StepBase {

    @Override public String getNome() { return "ProdutoStep"; }

    // ── Locação (local do produto na loja) ────────────────────────────────────────
    //
    // A tela "Cadastro de Estoque / Serviço" mostra o campo Locação com um cadastro
    // próprio (os prints da RSV trazem "0016" e "SALÃO"). No .mdf a mesma informação
    // aparece em três formas, e qual delas está preenchida muda com a versão do RM:
    //
    //   1. tab_estoque.ID_LOCACAO  → FK para TAB_LOCACAO(ID_LOCACAO, DESCRICAO)
    //   2. tab_estoque.LocacaoEstoque      → texto direto
    //   3. tab_estoque.LocalizacaoEstoque  → texto direto (nome mais antigo)
    //
    // Por isso a coluna é sondada em vez de fixada: numa base que não tenha nenhuma
    // delas o SELECT continua de pé e o campo sai vazio, em vez de derrubar o step
    // inteiro e com ele o cadastro de produtos.
    //
    // MEDIDO 18/12/2026 (_DadosRSV.mdf, R M Sistemas): os três nomes existem no
    // dicionário do arquivo. Qual tem valor NÃO foi verificado — o .ldf não veio
    // junto e o banco não abre sem ele (o .mdf foi copiado com transação aberta).

    /** Expressão que devolve o nome da locação, conforme o que esta base tem. */
    static String exprLocal(Connection ms) {
        if (RmColunas.tem(ms, "tab_estoque", "ID_LOCACAO") && RmColunas.tem(ms, "TAB_LOCACAO", "DESCRICAO")) {
            return "CAST(loc.DESCRICAO AS VARCHAR(80))";
        }
        if (RmColunas.tem(ms, "tab_estoque", "LocacaoEstoque")) {
            return "CAST(e.LocacaoEstoque AS VARCHAR(80))";
        }
        if (RmColunas.tem(ms, "tab_estoque", "LocalizacaoEstoque")) {
            return "CAST(e.LocalizacaoEstoque AS VARCHAR(80))";
        }
        return "CAST('' AS VARCHAR(80))";
    }

    /** O JOIN só entra quando a locação vem da tabela de cadastro. */
    static String joinLocal(Connection ms) {
        if (RmColunas.tem(ms, "tab_estoque", "ID_LOCACAO") && RmColunas.tem(ms, "TAB_LOCACAO", "DESCRICAO")) {
            return "LEFT JOIN dbo.TAB_LOCACAO loc ON loc.ID_LOCACAO = e.ID_LOCACAO ";
        }
        return "";
    }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = 100000", "reset AI produto");

        boolean simples = "SIMPLES".equalsIgnoreCase(ctx.getConfig().getRegimeTributario());

        Map<String, Integer> mapaForn = mapa(ctx, "mapaFornecedorRmNome");
        Map<String, Integer> mapaUni  = mapa(ctx, "mapaUnidadeRm");
        Map<String, Integer> mapaNcm  = mapa(ctx, "mapaNcmRm");
        Map<String, Integer> mapaCest = mapa(ctx, "mapaCestRm");
        Map<String, Integer> mapaCstA = mapa(ctx, "mapaCstA");
        Map<String, Integer> mapaCstB = mapa(ctx, "mapaCstB");
        // 18/12/2026: ate' hoje o RM nao gravava nenhum dos tres — todo produto do cliente
        // chegava ao LC na categoria PADRAO, sem subcategoria e sem fabricante.
        Map<String, Integer> mapaCat  = mapa(ctx, RmCategoriaStep.MAPA);
        Map<String, Integer> mapaSub  = mapa(ctx, RmSubcategoriaStep.MAPA);
        Map<String, Integer> mapaFab  = mapa(ctx, RmFabricanteStep.MAPA);

        SimpleDateFormat horaFmt = new SimpleDateFormat("HH:mm:ss");
        String horaAtual = horaFmt.format(new java.util.Date());

        int ins = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery(
                "SELECT CAST(codigobarrasestoque AS VARCHAR(50)) AS codigobarrasestoque, " +
                "CAST(codigoatacorigemestoque AS VARCHAR(50)) AS codigoatacorigemestoque, " +
                "produtoestoque, datacadastroinfestoque, pesoestoque, precocomprainfestoque, " +
                "qtdminimaestoque, saldoqtdestoque, prcustoestoque, " +
                "prvendavarejo1estoque, prvendavarejo2estoque, prvendavarejo3estoque, prvendavarejo4estoque, " +
                "aliquotaicmsestoque, situacaotrbpisestoque, situacaotrbconfinsestoque, " +
                "CAST(ncmshestoque AS VARCHAR(30)) AS ncmshestoque, CAST(cestestoque AS VARCHAR(20)) AS cestestoque, " +
                "CAST(unidadeestoque AS VARCHAR(30)) AS unidadeestoque, fornecedorestoque, " +
                // CST NORMAL: no SQL Server real a coluna é CSTICMSEstoque (o ".st" do script era
                // alias da staging MySQL). SIMPLES usa SituacaoTrbEstoque. Ambas existem — o ramo
                // por regime (resolverSimples/resolverNormal) escolhe qual usar.
                "CAST(CSTICMSEstoque AS VARCHAR(10)) AS st, CAST(situacaotrbestoque AS VARCHAR(20)) AS situacaotrbestoque, " +
                exprLocal(ms) + " AS LOCAL, " +
                RmColunas.texto(RmColunas.colunaEstoque(ms, "GrupoEstoque", "GrupoProd"), 45) + " AS GRUPO, " +
                RmColunas.texto(RmColunas.colunaEstoque(ms, "SubGrupoEstoque"), 45) + " AS SUBGRUPO, " +
                RmColunas.texto(RmColunas.colunaEstoque(ms, "MarcaEstoque", "MarcaProd"), 150) + " AS MARCA " +
                "FROM dbo.tab_estoque e " + joinLocal(ms)
                + " WHERE LEN(LTRIM(RTRIM(ISNULL(e.produtoestoque,'')))) >= 1");

            pst = prepararInsert(my, 
                "INSERT INTO lc_sistemas.produto(" +
                "codigo_barras, referencia, codigo, nome, datahora_cadastro, peso_bruto, preco_compra, " +
                "estoque_minimo, estoque, preco_custo, preco_venda, preco_venda2, preco_venda3, preco_venda4, " +
                "trib_icmsaliqsaida, trib_pissaida, trib_cofinssaida, trib_genero, " +
                "id_ncm, id_cest, id_unidade, id_fornecedor, id_cst, id_cfop, local, " +
                "id_categoria, id_subcategoria, id_fabricante, id_empresa, ativo) " +
                "VALUES (?,?,?,?,?,?,?, ?,?,?,?,?,?,?, ?,?,?,?, ?,?,?,?,?,?,?, ?,?,?,1,'1')");

            while (rs.next()) {
                String nome = s(rs.getString("produtoestoque"));
                if (nome.isEmpty()) { contarIgnorados(ctx, 1); continue; }

                String barras = s(rs.getString("codigobarrasestoque"));
                String ataco  = s(rs.getString("codigoatacorigemestoque"));
                String codigoBarras = barras.length() > 14 ? "" : barras;
                String referencia   = barras.length() > 13 ? barras : "";
                String codigo       = ataco.equals(barras) ? "" : ataco;

                Date dtCad = safeGetDate(rs, "datacadastroinfestoque");
                String dataCad = (dtCad != null ? dtCad.toString()
                    : new Date(System.currentTimeMillis()).toString()) + " " + horaAtual;

                // Colunas numéricas do RM são nvarchar com vírgula decimal ("1,000"=1.0) → numBR
                double peso        = clamp(numBR(rs, "pesoestoque"));
                double precoCompra = clamp(numBR(rs, "precocomprainfestoque"));
                double estMin      = clamp(numBR(rs, "qtdminimaestoque"));
                double estoque     = clamp(numBR(rs, "saldoqtdestoque"));
                double prCusto     = clamp(numBR(rs, "prcustoestoque"));
                double pv1 = clamp(numBR(rs, "prvendavarejo1estoque"));
                double pv2 = clamp(numBR(rs, "prvendavarejo2estoque"));
                double pv3 = clamp(numBR(rs, "prvendavarejo3estoque"));
                double pv4 = clamp(numBR(rs, "prvendavarejo4estoque"));
                double icms = clamp(numBR(rs, "aliquotaicmsestoque"));
                String pis    = s(rs.getString("situacaotrbpisestoque"));
                String cofins = s(rs.getString("situacaotrbconfinsestoque"));

                String ncm  = RmNcmStep.norm(rs.getString("ncmshestoque"));
                String cest = RmCestStep.norm(rs.getString("cestestoque"));
                String unidOrig = s(rs.getString("unidadeestoque"));
                String fornNome = s(rs.getString("fornecedorestoque")).toUpperCase();
                String stRaw    = s(rs.getString("st"));
                String sitTrb   = s(rs.getString("situacaotrbestoque"));

                String genero = ncm.length() >= 2 ? ncm.substring(0, 2) : "";

                Integer idNcm  = mapaNcm.get(ncm);
                Integer idCest = cest.isEmpty() ? null : mapaCest.get(cest);
                Integer idUni  = mapaUni.get(unidOrig);
                Integer idForn = mapaForn.get(fornNome);

                int[] cstCfop = simples
                    ? resolverSimples(sitTrb, mapaCstB)
                    : resolverNormal(stRaw, mapaCstA);
                Integer idCst = cstCfop[0] < 0 ? null : cstCfop[0];
                int idCfop = cstCfop[1];

                try {
                    pst.setString(1, fit(codigoBarras, 15));
                    pst.setString(2, fit(referencia, 50));
                    pst.setString(3, fit(codigo, 50));
                    pst.setString(4, fit(nome, 250));
                    pst.setString(5, dataCad);
                    pst.setDouble(6, peso);
                    pst.setDouble(7, precoCompra);
                    pst.setDouble(8, estMin);
                    pst.setDouble(9, estoque);
                    pst.setDouble(10, prCusto);
                    pst.setDouble(11, pv1);
                    pst.setDouble(12, pv2);
                    pst.setDouble(13, pv3);
                    pst.setDouble(14, pv4);
                    pst.setDouble(15, icms);
                    pst.setString(16, fit(pis, 2));
                    pst.setString(17, fit(cofins, 2));
                    pst.setString(18, fit(genero, 3));
                    setIntOrNull(pst, 19, idNcm);
                    setIntOrNull(pst, 20, idCest);
                    setIntOrNull(pst, 21, idUni);
                    setIntOrNull(pst, 22, idForn);
                    setIntOrNull(pst, 23, idCst);
                    pst.setInt(24, idCfop);
                    pst.setString(25, fit(s(rs.getString("LOCAL")), 80));
                    String grupo = s(rs.getString("GRUPO"));
                    setIntOrNull(pst, 26, mapaCat.get(RmColunas.chave(grupo)));
                    setIntOrNull(pst, 27, mapaSub.get(
                        RmSubcategoriaStep.chavePar(grupo, s(rs.getString("SUBGRUPO")))));
                    setIntOrNull(pst, 28, mapaFab.get(RmColunas.chave(s(rs.getString("MARCA")))));
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[RmProdutoStep] produto=" + nome + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto=" + fit(nome, 40) + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo tab_estoque: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    // ── CST/CFOP por regime (espelha o SCRIPT RM) ──

    /** NORMAL (tabela 'A'). base = st. Retorna [idCst(ou -1), idCfop]. */
    private static int[] resolverNormal(String stRaw, Map<String, Integer> mapaCstA) {
        String st = normalizarNum(stRaw);      // "500.000"→"500", "0"→"0"
        String alvo;
        if (!mapaCstA.containsKey(st))       alvo = "00";
        else if (eq(st, 400))                alvo = "41";
        else if (eq(st, 500))                alvo = "60";
        else if (eq(st, 102))                alvo = "00";
        else                                 alvo = st;
        Integer id = mapaCstA.get(alvo);
        int cfop = (eq(st, 60) || eq(st, 500)) ? 355 : 289;
        return new int[]{ id != null ? id : -1, cfop };
    }

    /** SIMPLES (tabela 'B'). base = situacaotrbestoque (com limpeza). Retorna [idCst(ou -1), idCfop]. */
    private static int[] resolverSimples(String raw, Map<String, Integer> mapaCstB) {
        String v = limparSimples(raw);       // '0.000'→'00','60.000'→'60','500.000'→'500'
        String alvo;
        if (!mapaCstB.containsKey(v))                     alvo = "102";
        else if (eq(v, 0) || eq(v, 10))                   alvo = "102";
        else if (eq(v, 20))                               alvo = "102";
        else if (eq(v, 40) || eq(v, 50) || eq(v, 51))     alvo = "300";
        else if (eq(v, 60))                               alvo = "500";
        else if (eq(v, 90))                               alvo = "900";
        else                                              alvo = v;
        Integer id = mapaCstB.get(alvo);
        int cfop = (eq(v, 60) || eq(v, 500)) ? 355 : 289;
        return new int[]{ id != null ? id : -1, cfop };
    }

    /** Limpeza do SCRIPT p/ SIMPLES: '0.000'→'00', '60.000'→'60', '500.000'→'500'; genérico p/ resto. */
    private static String limparSimples(String raw) {
        String v = normalizarNum(raw);
        return "0".equals(v) ? "00" : v;     // '0.000'→'0'→'00'
    }

    /** Remove sufixo decimal (".000") e espaços; mantém dígitos. */
    private static String normalizarNum(String raw) {
        if (raw == null) return "";
        String v = raw.trim();
        if (v.isEmpty()) return "";
        int dot = v.indexOf('.');
        if (dot >= 0) v = v.substring(0, dot);
        return v.replaceAll("[^0-9]", "");
    }

    /** Compara o valor-string (numérico) ao inteiro esperado, ignorando zeros à esquerda. */
    private static boolean eq(String v, int n) {
        if (v == null || v.isEmpty()) return false;
        try { return Integer.parseInt(v) == n; } catch (NumberFormatException e) { return false; }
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
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto", "rollback RmProdutoStep");
    }
}

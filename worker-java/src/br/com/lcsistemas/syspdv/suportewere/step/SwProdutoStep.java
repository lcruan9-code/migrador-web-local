package br.com.lcsistemas.syspdv.suportewere.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.GtinValidator;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * SUPORTEWERE → {@code lc_sistemas.produto}.
 *
 * <p>É o step que decide mais coisa deste sistema, por três motivos medidos na base do
 * cliente (33.581 produtos, backup de 24/10/2026):
 *
 * <p><b>1. O produto mora em três bancos.</b> O cadastro está em {@code sg01cadastro}, o
 * <b>preço</b> em {@code sg01estoque} ({@code estpcopro00} custo, {@code estpcopro01}
 * venda) e o <b>saldo</b> também em {@code sg01estoque}. Todas as colunas de preço do
 * próprio {@code cadpro00} estão mortas — zero ou NULL nas 33.581 linhas.
 *
 * <p><b>2. A tributação não está no produto.</b> {@code pro00_codcst}, {@code pro00_codfis}
 * e {@code pro00_icms_01} são NULL nas 33.581. O CST vem do <b>grupo tributário</b>
 * ({@code pro00_codtrb}) cruzado com a UF, em {@code cadgrptrb02}. Pegamos a linha da
 * <b>operação interna</b> ({@code estori = estdes}) na categoria 1 — que é o
 * {@code pro00_codcat} de todos os produtos desta base.
 *
 * <p>Existe uma segunda fonte, {@code impProSE}, que traria CST e CSOSN prontos por
 * produto. <b>Não se usa, e a razão está medida:</b> ela foi criada em 04/09/2026 e
 * nenhum dos 603 produtos cadastrados depois disso entrou nela; nenhum objeto do banco a
 * lê; e desde então 8.446 produtos mudaram de grupo tributário. É sobra de carga. Quem a
 * usasse migraria a tributação de setembro e erraria milhares de produtos em silêncio.
 *
 * <p><b>3. Cada código de barras vira um produto</b> (decisão do operador, 01/11/2026).
 * A origem guarda barras alternativas em {@code cadproemb00} — 102.996 linhas para 33.580
 * produtos. <b>Não são embalagens:</b> o fator de conversão é 1,00000 em 102.996 de
 * 102.996, e não há preço por embalagem. São códigos diferentes da mesma mercadoria. Como
 * o LC guarda um código de barras por produto, cada barra extra vira um produto próprio —
 * com <b>estoque zero</b>, para o saldo não ser contado duas vezes.
 */
public class SwProdutoStep extends StepBase {

    /** Sentinela de "somar todos os locais", igual ao resto do worker. */
    private static final int LOCAL_TODOS = -1;

    /** CFOP de venda e de mercadoria com ST, como nos demais sistemas. */
    private static final int CFOP_VENDA = 289;
    private static final int CFOP_ST    = 355;

    @Override public String getNome() { return "ProdutoStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = 100000", "reset AI produto");

        Map<String, Integer> mUni  = SwUtil.mapa(ctx, SwUtil.MAPA_UNIDADE);
        Map<String, Integer> mCat  = SwUtil.mapa(ctx, SwUtil.MAPA_CATEGORIA);
        Map<String, Integer> mSub  = SwUtil.mapa(ctx, SwUtil.MAPA_SUBCATEGORIA);
        Map<String, Integer> mFab  = SwUtil.mapa(ctx, SwUtil.MAPA_FABRICANTE);
        Map<String, Integer> mNcm  = SwUtil.mapa(ctx, SwUtil.MAPA_NCM);
        Map<String, Integer> mCest = SwUtil.mapa(ctx, SwUtil.MAPA_CEST);
        Map<String, Integer> mForn = SwUtil.mapa(ctx, SwUtil.MAPA_FORNECEDOR);
        Map<String, Integer> mCstA = SwUtil.mapa(ctx, SwUtil.MAPA_CST_A);
        Map<String, Integer> mCstB = SwUtil.mapa(ctx, SwUtil.MAPA_CST_B);
        boolean simples = "SIMPLES".equalsIgnoreCase(ctx.getConfig().getRegimeTributario());

        Map<Integer, Double>       estoque = lerEstoque(ctx, ms);
        Map<Integer, List<String>> extras  = lerBarrasExtras(ms);

        // Uma barra só pode existir UMA vez no destino: na origem há 6 códigos repetidos
        // entre 12 produtos (e 35 em cadproemb00). O primeiro fica com ela; os seguintes
        // entram sem barra, em vez de criar dois produtos que o PDV não sabe distinguir.
        //
        // A chave é a barra NORMALIZADA, não a crua: o AjusteGeralStep, que roda depois,
        // tira os zeros de enchimento (0000000000505 → 505). Deduplicar antes disso deixava
        // a duplicata nascer DEPOIS — na primeira prova real foram 48 barras repetidas no
        // arquivo entregue, apesar deste controle.
        Set<String> barrasUsadas = new HashSet<String>();

        int ins = 0, err = 0, ign = 0, extrasCriados = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery(sqlProduto());
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.produto("
              + "codigo, codigo_barras, nome, "
              + "preco_custo, preco_venda, preco_venda2, estoque, "
              + "trib_icmsaliqsaida, pode_balanca, pode_fracionado, "
              + "id_unidade, id_categoria, id_subcategoria, id_fabricante, id_fornecedor, "
              + "id_ncm, id_cest, id_cst, id_cfop, id_empresa, ativo) "
              + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?," + ID_EMPRESA + ",'1')");

            while (rs.next()) {
                int codigo = rs.getInt("pro00_codigo");
                String nome = SwUtil.s(rs.getString("pro00_descri"));
                if (nome.isEmpty()) { ign++; continue; }   // 2 linhas sem descrição

                String unidTxt = String.valueOf(rs.getInt("pro00_codund"));
                String ncm  = SwUtil.soDigitos(rs.getString("pro00_codncm"));
                String cest = SwUtil.soDigitos(rs.getString("pro00_codces"));

                double custo   = SwUtil.clamp(rs.getDouble("custo"));
                double venda   = SwUtil.clamp(rs.getDouble("venda"));
                double atacado = SwUtil.clamp(rs.getDouble("atacado"));
                double aliq    = SwUtil.clamp(rs.getDouble("trb02_aliicm"));

                Double saldo = estoque.get(Integer.valueOf(codigo));
                double qtd = (saldo == null) ? 0 : SwUtil.clamp(saldo.doubleValue());

                // Balança: INFERÊNCIA, não medição. pro00_balanca é NULL nos 33.581, então
                // não há fonte. Vale o que é vendido por fração: a unidade KG (232 produtos)
                // ou o indicador de fracionamento (105). Se o cliente reclamar da balança,
                // é esta linha que se mexe — está registrada em docs/estado/suportewere.md.
                boolean fraciona = "t".equalsIgnoreCase(SwUtil.s(rs.getString("pro00_indfrac")))
                                || "KG".equalsIgnoreCase(SwUtil.s(rs.getString("und00_sigla")));
                String sn = fraciona ? "S" : "N";

                int[] cstCfop = cstECfop(rs, simples, mCstA, mCstB);
                Integer idCst = cstCfop[0] < 0 ? null : Integer.valueOf(cstCfop[0]);
                int idCfop = cstCfop[1];

                Integer idUni  = mUni.get(unidTxt);
                Integer idCat  = mCat.get(String.valueOf(rs.getInt("pro00_codgrp")));
                Integer idSub  = mSub.get(String.valueOf(rs.getInt("pro00_codsgr")));
                Integer idFab  = mFab.get(String.valueOf(rs.getInt("pro00_codmar")));
                Integer idForn = mForn.get(String.valueOf(rs.getInt("pro00_codfab")));
                Integer idNcm  = ncm.isEmpty()  ? null : mNcm.get(ncm);
                Integer idCest = cest.isEmpty() ? null : mCest.get(cest);

                // A barra do cadastro só vale se for GTIN de verdade. Nesta base 1.602 têm
                // dígito verificador errado e 1.876 são o próprio código interno (com ou sem
                // zeros na frente) — nenhum leitor acha esses no PDV.
                String barraPrincipal = SwUtil.s(rs.getString("pro00_codbar"));
                if (!SwUtil.ehGtin(barraPrincipal)
                        || SwUtil.ehEcoDoCodigo(barraPrincipal, codigo)) {
                    barraPrincipal = "";
                }

                List<String> barras = new ArrayList<String>();
                Set<String> vistas = new HashSet<String>();
                if (!barraPrincipal.isEmpty()) {
                    barras.add(barraPrincipal);
                    vistas.add(GtinValidator.normalizar(barraPrincipal));
                }
                List<String> alt = extras.get(Integer.valueOf(codigo));
                if (alt != null) {
                    for (String b : alt) {
                        // duas grafias da mesma barra (com e sem enchimento) são UMA barra
                        if (vistas.add(GtinValidator.normalizar(b))) barras.add(b);
                    }
                }
                if (barras.isEmpty()) barras.add("");   // produto sem barra entra assim mesmo

                boolean primeiro = true;
                for (String barra : barras) {
                    if (!barra.isEmpty() && !barrasUsadas.add(GtinValidator.normalizar(barra))) {
                        // barra já usada por outro produto: não cria um gêmeo sem barra
                        if (!primeiro) { ign++; continue; }
                        barra = "";
                    }
                    try {
                        // O código interno é do produto, não da barra: repeti-lo nos extras
                        // criaria códigos duplicados no LC. Só o primeiro leva.
                        pst.setString(1, primeiro ? fit(String.valueOf(codigo), 50) : "");
                        pst.setString(2, fit(barra, 15));
                        pst.setString(3, fit(nome, 250).toUpperCase());
                        pst.setDouble(4, custo);
                        pst.setDouble(5, venda);
                        pst.setDouble(6, atacado);
                        // Estoque só no primeiro: o saldo é da mercadoria, não da embalagem.
                        pst.setDouble(7, primeiro ? qtd : 0);
                        pst.setDouble(8, aliq);
                        pst.setString(9,  sn);
                        pst.setString(10, sn);
                        SwUtil.setIntOrNull(pst, 11, idUni);
                        SwUtil.setIntOrNull(pst, 12, idCat);
                        SwUtil.setIntOrNull(pst, 13, idSub);
                        SwUtil.setIntOrNull(pst, 14, idFab);
                        SwUtil.setIntOrNull(pst, 15, idForn);
                        SwUtil.setIntOrNull(pst, 16, idNcm);
                        SwUtil.setIntOrNull(pst, 17, idCest);
                        SwUtil.setIntOrNull(pst, 18, idCst);
                        pst.setInt(19, idCfop);
                        pst.executeUpdate();
                        ins++;
                        if (!primeiro) extrasCriados++;
                    } catch (SQLException e) {
                        guardarAmostraErro(ctx, "produto=" + fit(nome, 40) + " → " + e.getMessage());
                        err++;
                    }
                    primeiro = false;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ex) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo cadpro00: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[SwProdutoStep] " + ins + " produtos (" + extrasCriados
               + " vindos de código de barras extra).");
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto", "rollback SwProdutoStep");
    }

    /**
     * O produto com preço, tributação e unidade, cruzando os três bancos.
     *
     * <p>{@code pro00_tipo = 't'} é o campo ATIVO deste ERP — o nome engana, mas o próprio
     * código dele faz {@code active = CASE WHEN pro00_tipo='t'}. São 2 inativos.
     */
    private static String sqlProduto() {
        return "SELECT p.pro00_codigo, p.pro00_descri, p.pro00_codbar, p.pro00_codund, "
             + "       p.pro00_codgrp, p.pro00_codsgr, p.pro00_codmar, p.pro00_codfab, "
             + "       CAST(p.pro00_codncm AS VARCHAR(20)) AS pro00_codncm, "
             + "       CAST(p.pro00_codces AS VARCHAR(20)) AS pro00_codces, "
             + "       p.pro00_indfrac, u.und00_sigla, "
             + "       ISNULL(c.pro00_pcocus, 0) AS custo, "
             + "       ISNULL(v.pro01_pcoven, 0) AS venda, "
             + "       ISNULL(v.pro01_pcoata, 0) AS atacado, "
             + "       t.trb02_csticm, t.trb02_cstsub, ISNULL(t.trb02_aliicm, 0) AS trb02_aliicm "
             + "FROM " + SwUtil.DB_CADASTRO + "cadpro00 p "
             + "LEFT JOIN " + SwUtil.DB_CADASTRO + "cadund00 u "
             + "       ON u.und00_codigo = p.pro00_codund "
             + "LEFT JOIN " + SwUtil.DB_ESTOQUE + "estpcopro00 c "
             + "       ON c.pro00_procod = p.pro00_codigo AND c.pro00_clscod = 1 "
             + "LEFT JOIN " + SwUtil.DB_ESTOQUE + "estpcopro01 v "
             + "       ON v.pro01_procod = p.pro00_codigo AND v.pro01_clscod = 1 "
             + "      AND v.pro01_sclcod = 1 "
             // Operação INTERNA (origem = destino) na categoria 1, que é a de todo produto
             // desta base. Sem o filtro viriam 216 linhas por grupo (27 UFs × 8 categorias)
             // e o produto se multiplicaria.
             + "LEFT JOIN " + SwUtil.DB_CADASTRO + "cadgrptrb02 t "
             + "       ON t.trb02_codtrb = p.pro00_codtrb "
             + "      AND t.trb02_estori = t.trb02_estdes "
             + "      AND t.trb02_codcat = 1 "
             + "WHERE ISNULL(p.pro00_tipo, 't') = 't' "
             + "ORDER BY p.pro00_codigo";
    }

    /**
     * CST (ou CSOSN) e CFOP a partir do grupo tributário da origem.
     *
     * <p>A origem traz dois campos: {@code trb02_csticm}, a situação da operação própria, e
     * {@code trb02_cstsub}, a da substituição tributária. <b>Quando há ST, é ela que
     * manda</b> — é o que o PDV precisa saber para não cobrar de novo um ICMS já retido, e
     * é o que leva o CFOP para 355.
     *
     * <p>O que entra em {@code produto.id_cst} é o <b>id</b> da linha do LC, achado pelo
     * código na tabela do regime: 'A' (CST) para NORMAL, 'B' (CSOSN) para SIMPLES. A origem
     * fala o vocabulário do NORMAL, então no SIMPLES o código é convertido antes —
     * a mesma conversão usada nos outros sistemas.
     */
    private int[] cstECfop(ResultSet rs, boolean simples,
                           Map<String, Integer> cstA, Map<String, Integer> cstB)
            throws SQLException {
        int cstIcm = rs.getInt("trb02_csticm");
        boolean semIcm = rs.wasNull();
        int cstSub = rs.getInt("trb02_cstsub");
        if (rs.wasNull()) cstSub = 0;

        boolean temSt = cstSub > 0;
        int bruto = temSt ? cstSub : (semIcm ? -1 : cstIcm);
        int cfop = temSt ? CFOP_ST : CFOP_VENDA;

        Integer id;
        if (simples) {
            id = cstB.get(paraCsosn(bruto));
            if (id == null) id = cstB.get("102");
        } else {
            id = cstA.get(doisDigitos(bruto));
            if (id == null) id = cstA.get("00");
        }
        return new int[]{ id == null ? -1 : id.intValue(), cfop };
    }

    /** "0" → "00", "60" → "60"; sem CST na origem, cai no 00 (tributada). */
    static String doisDigitos(int cst) {
        if (cst < 0) return "00";
        String v = String.valueOf(cst);
        return v.length() == 1 ? "0" + v : v;
    }

    /** CST do NORMAL → CSOSN do SIMPLES, como nos demais sistemas. */
    static String paraCsosn(int cst) {
        switch (cst) {
            case 0: case 10: case 20: return "102";
            case 40: case 50: case 51: return "300";
            case 60:                   return "500";
            case 90:                   return "900";
            default:                   return "102";
        }
    }

    /**
     * Saldo por produto, no local que o operador escolheu na tela.
     *
     * <p>Faz diferença de sinal nesta base: o local 1 ("ESTOQUE LOJA") soma −186.071 e o 2
     * ("ESTOQUE DEPOSITO") soma +132.392. Sem escolha, soma os dois — o mesmo número que o
     * ERP mostra como saldo geral.
     */
    private Map<Integer, Double> lerEstoque(MigracaoContext ctx, Connection ms)
            throws MigracaoException {
        Integer local = ctx.getConfig().getLocalEstoque();
        String filtro = (local == null || local.intValue() == LOCAL_TODOS)
            ? "" : " WHERE pro01_codvar = " + local.intValue();
        LOG.info("[SwProdutoStep] Estoque: "
               + (filtro.isEmpty() ? "somando TODOS os locais." : "só o local " + local + "."));

        Map<Integer, Double> out = new HashMap<Integer, Double>();
        Statement st = null; ResultSet rs = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery("SELECT pro01_codpro, SUM(pro01_qtdest) AS qtd FROM "
                + SwUtil.DB_ESTOQUE + "estpro01" + filtro + " GROUP BY pro01_codpro");
            while (rs.next()) {
                out.put(Integer.valueOf(rs.getInt("pro01_codpro")),
                        Double.valueOf(rs.getDouble("qtd")));
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo estpro01: " + e.getMessage(), e);
        } finally { close(rs); close(st); }
        return out;
    }

    /**
     * As barras alternativas de cada produto, já peneiradas.
     *
     * <p>De 102.996 linhas sobram só os GTIN de verdade que não sejam eco do código
     * interno — o resto é o próprio código repetido com e sem zeros à frente.
     */
    private Map<Integer, List<String>> lerBarrasExtras(Connection ms) throws MigracaoException {
        Map<Integer, List<String>> out = new LinkedHashMap<Integer, List<String>>();
        Statement st = null; ResultSet rs = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery("SELECT emb00_codpro, CAST(emb00_codbar AS VARCHAR(20)) AS barra "
                + "FROM " + SwUtil.DB_CADASTRO + "cadproemb00 ORDER BY emb00_codpro, emb00_codemb");
            while (rs.next()) {
                int cod = rs.getInt("emb00_codpro");
                String barra = SwUtil.s(rs.getString("barra"));
                if (!SwUtil.ehGtin(barra) || SwUtil.ehEcoDoCodigo(barra, cod)) continue;
                List<String> lista = out.get(Integer.valueOf(cod));
                if (lista == null) {
                    lista = new ArrayList<String>();
                    out.put(Integer.valueOf(cod), lista);
                }
                if (!lista.contains(barra)) lista.add(barra);
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo cadproemb00: " + e.getMessage(), e);
        } finally { close(rs); close(st); }
        return out;
    }
}

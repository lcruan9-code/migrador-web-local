package br.com.lcsistemas.syspdv.hos.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * HOS ({@code PRODUTOS} + {@code ESTOQUES} + {@code COD_BARRAS}) &rarr;
 * {@code lc_sistemas.produto}.
 *
 * <h3>Números da base de referência (10/11/2026, BENDITA FARMA)</h3>
 * 65.817 produtos, 65.809 ATIVO e 7 INATIVO · 63.408 com código de barras ·
 * 4.469 com estoque, somando 480.792 unidades · 3.303 com desconto individual.
 *
 * <h3>Preço: o desconto individual entra no preço de venda</h3>
 * O {@code preco_venda} sai de {@code PRC_VENDA} já com o desconto individual aplicado, e o
 * preço cheio vai para {@code preco_venda2}. É o que o script do setor faz, e o que o
 * operador espera ver no PDV.
 *
 * <h3>Estoque vem de ESTOQUES, não de PRODUTOS</h3>
 * As duas fontes discordam: {@code ESTOQUES.EST_ATUAL} soma 480.792 em 4.469 produtos, e
 * {@code PRODUTOS.EST_ATUAL} soma 48.088 em 2.244 — dez vezes menos. Decisão do Ruan em
 * 10/11/2026: vale a tabela {@code ESTOQUES}, filtrada pela empresa, que é a fonte própria
 * de estoque e a que o script do setor usa. O <b>mínimo</b>, esse sim, continua vindo de
 * {@code PRODUTOS.EST_MINIMO}.
 *
 * <h3>Código de barras: o segundo vira referência</h3>
 * A origem tem o código principal em {@code PRODUTOS.COD_BARRA} e os demais na tabela
 * {@code COD_BARRAS}. Medido: 245 produtos têm um código extra, e 246 códigos de
 * {@code COD_BARRAS} não estão no produto. O segundo código vai para {@code referencia} e,
 * do terceiro em diante, cada um vira um <b>clone</b> do produto com aquele código — que é o
 * jeito do LC de ter mais de um código de barras bipável.
 *
 * <h3>Por que o código de barras não pode passar por String</h3>
 * {@code COD_BARRA} é DOUBLE. Lido com {@code getString}, o EAN {@code 7896026170635} volta
 * {@code "7.896026170635E12"} e o produto não bipa. Tudo passa por
 * {@link HosUtil#numeroInteiro}.
 */
public class HosProdutoStep extends StepBase {

    @Override public String getNome() { return "ProdutoStep"; }

    @Override
    @SuppressWarnings("unchecked")
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = 100000",
            "reset AI produto");

        boolean simples = "SIMPLES".equalsIgnoreCase(ctx.getConfig().getRegimeTributario());
        Map<String, Integer> mapaCstA = carregarCst(my, "A");
        Map<String, Integer> mapaCstB = carregarCst(my, "B");

        Map<String, Integer> mapaCategoria    = mapaDo(ctx, HosCategoriaStep.CHAVE_MAPA);
        Map<String, Integer> mapaSubcategoria = mapaDo(ctx, HosSubcategoriaStep.CHAVE_MAPA);
        Map<String, Integer> mapaFabricante   = mapaDo(ctx, HosFabricanteStep.CHAVE_MAPA);
        Map<String, Integer> mapaUnidade      = mapaDo(ctx, HosUnidadeStep.CHAVE_MAPA);
        Map<String, Integer> mapaNcm          = mapaDo(ctx, HosNcmStep.CHAVE_MAPA);
        Map<String, Integer> mapaCest         = mapaDo(ctx, HosCestStep.CHAVE_MAPA);

        Map<String, String>   cstPorAliquota = carregarTributacaoIcms(fb);
        Map<String, String[]> pisCofins      = carregarPisCofins(fb);
        Map<String, List<String>> barrasExtras = carregarBarrasExtras(fb);

        int ins = 0, err = 0, ign = 0, clones = 0, semCasarAliquota = 0, semEstoque = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT p.CODIGO, p.COD_BARRA, p.DESCRICAO, p.PRC_VENDA, p.DESC_INDIVIDUAL, "
                + "p.PRINCATIVO, p.APRESENTACAO, p.ACAOTERAPEUTICA, p.CUSTO, p.FRACAO, "
                + "p.DSC_MAX, p.PRC_PROMO, p.VIGENCIA, p.EST_MINIMO, p.EST_MAXIMO, "
                + "p.COMISSAO, p.CONTROLADO, p.DATACADASTRO, p.CUSTOMEDIO, p.STATUS, "
                + "p.NR_REG_MS, p.PMC, p.REDUCAO_BASE, p.PRC_FARMACIA_POPULAR, p.PROLONGADO, "
                + "p.CLASSIFICACAO, p.FABRICANTE, p.UNIDADE, p.GRUPO, p.LOCALIZACAO, "
                + "p.COD_NBM, p.CODIGO_CEST, p.ALIQUOTA, p.COD_PISCOFINS, p.ORIGEM_CST, "
                + "e.EST_ATUAL AS ESTOQUE_EMPRESA "
                + "FROM PRODUTOS p "
                + "LEFT JOIN ESTOQUES e ON e.CODIGO = p.CODIGO AND e.EMPRESA = " + ID_EMPRESA + " "
                + "WHERE p.DESCRICAO IS NOT NULL AND TRIM(p.DESCRICAO) <> '' "
                + "ORDER BY p.CODIGO");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.produto(codigo, codigo_barras, referencia, nome, "
                + "preco_venda, preco_venda2, descricao, observacoes, preco_custo, "
                + "qtd_embalagem, desconto_max, preco_promocao, data_vigencia_med, "
                + "estoque_minimo, estoque_max, comissao, med_classeterapeutica, "
                + "datahora_cadastro, custo_medio, ativo, rms_med, preco_venda4, "
                + "trib_icmsaliqredbasecalcsaida, med_precovendafpop, med_usoprolongado, "
                + "origem_produto, local, id_subcategoria, id_fabricante, id_unidade, "
                + "id_categoria, id_ncm, trib_pissaida, trib_cofinssaida, trib_pisaliqsaida, "
                + "trib_cofinsaliqsaida, id_cest, id_cst, id_cfop, estoque, "
                + "trib_icmsaliqsaida, id_empresa) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,"
                + "?,?,?,?,?,?,?,?,?, " + ID_EMPRESA + ")");

            while (rs.next()) {
                String codigo = HosUtil.numeroInteiro(rs, "CODIGO");
                String nome   = HosUtil.txt(rs.getString("DESCRICAO"));
                if (nome.isEmpty()) { ign++; continue; }

                String barraPrincipal = HosUtil.numeroInteiro(rs, "COD_BARRA");
                List<String> extras = extrasDo(barrasExtras, codigo, barraPrincipal);
                String referencia = extras.isEmpty() ? "" : extras.get(0);

                String aliquota = HosUtil.txt(rs.getString("ALIQUOTA"));
                String cstOrigem = cstPorAliquota.get(HosUtil.normalizar(aliquota));
                if (cstOrigem == null) { cstOrigem = ""; semCasarAliquota++; }

                double estoque = HosUtil.num(rs, "ESTOQUE_EMPRESA");
                if (rsNuloEstoque(rs)) semEstoque++;

                try {
                    gravar(pst, rs, codigo, nome, barraPrincipal, referencia,
                           simples, cstOrigem, aliquota,
                           HosUtil.estoqueDaLinha(estoque, true),
                           mapaCategoria, mapaSubcategoria, mapaFabricante, mapaUnidade,
                           mapaNcm, mapaCest, mapaCstA, mapaCstB, pisCofins);
                    ins++;

                    // Do terceiro código em diante, cada um vira um produto clone — é como
                    // o LC guarda mais de um código bipável para o mesmo item. O estoque
                    // fica só no principal (ver HosUtil.estoqueDaLinha).
                    for (int i = 1; i < extras.size(); i++) {
                        gravar(pst, rs, codigo, nome, extras.get(i), "",
                               simples, cstOrigem, aliquota,
                               HosUtil.estoqueDaLinha(estoque, false),
                               mapaCategoria, mapaSubcategoria, mapaFabricante, mapaUnidade,
                               mapaNcm, mapaCest, mapaCstA, mapaCstB, pisCofins);
                        clones++;
                        ins++;
                    }
                } catch (SQLException e) {
                    LOG.warning("[HosProdutoStep] codigo=" + codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto " + codigo + " (" + nome + ") -> "
                        + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) {
                    try { my.commit(); } catch (SQLException ignored) { /* segue */ }
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo PRODUTOS: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        // Trava do script do setor: preço absurdo vira zero em vez de ir para o PDV.
        int zerados = 0;
        try {
            zerados = execUpdate(my, "UPDATE lc_sistemas.produto SET preco_venda = 0.0000 "
                + "WHERE preco_venda > 10000000");
            my.commit();
        } catch (Exception e) {
            LOG.warning("[HosProdutoStep] trava de preco: " + e.getMessage());
        }

        LOG.info("[HosProdutoStep] regime=" + (simples ? "SIMPLES" : "NORMAL")
            + " | " + ins + " produto(s), sendo " + clones + " clone(s) por codigo de barras"
            + " | sem casar ALIQUOTA: " + semCasarAliquota
            + " | sem linha em ESTOQUES: " + semEstoque
            + " | preco absurdo zerado: " + zerados);

        if (semCasarAliquota > 0) {
            // ASCII puro: esta mensagem vai para o log do portal, e o projeto ja perdeu
            // caractere acentuado em log antes (ver SISCOMERCIO).
            guardarAmostraErro(ctx, "ATENCAO: " + semCasarAliquota + " produto(s) com "
                + "ALIQUOTA que nao existe em TRIBUTACAO_ICMS - ficaram no CST padrao do "
                + "regime.");
        }
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** Uma linha do destino. O clone usa tudo do produto, trocando só o código de barras. */
    private void gravar(PreparedStatement pst, ResultSet rs,
                        String codigo, String nome, String barras, String referencia,
                        boolean simples, String cstOrigem, String aliquota, double estoque,
                        Map<String, Integer> mapaCategoria,
                        Map<String, Integer> mapaSubcategoria,
                        Map<String, Integer> mapaFabricante,
                        Map<String, Integer> mapaUnidade,
                        Map<String, Integer> mapaNcm,
                        Map<String, Integer> mapaCest,
                        Map<String, Integer> mapaCstA,
                        Map<String, Integer> mapaCstB,
                        Map<String, String[]> pisCofins) throws SQLException {

        double precoCheio = HosUtil.num(rs, "PRC_VENDA");
        double desconto   = HosUtil.num(rs, "DESC_INDIVIDUAL");
        double precoVenda = arredondar(precoCheio * (1.0 - desconto / 100.0));

        String princAtivo = HosUtil.txt(rs.getString("PRINCATIVO"));
        if ("0".equals(princAtivo)) princAtivo = "";

        String observacoes = "APRESENTACAO: " + HosUtil.txt(rs.getString("APRESENTACAO"))
            + "\nTERAPEUTICA: " + HosUtil.txt(rs.getString("ACAOTERAPEUTICA"));

        // CONTROLADO vem 'SIM'/'NÃO' em caixa alta nesta base — a comparação é sem caixa
        // porque o script do setor escreve 'Sim' e o MySQL dele não diferencia.
        boolean controlado = "SIM".equalsIgnoreCase(HosUtil.txt(rs.getString("CONTROLADO")));
        boolean ativo = "ATIVO".equalsIgnoreCase(HosUtil.txt(rs.getString("STATUS")));

        String[] pc = pisCofins.get(HosUtil.numeroInteiro(rs, "COD_PISCOFINS"));

        pst.setString(1,  fit(codigo, 50));
        pst.setString(2,  fit(barras, 15));
        pst.setString(3,  fit(referencia, 50));
        pst.setString(4,  fit(nome, 250));
        pst.setDouble(5,  precoVenda);
        pst.setDouble(6,  precoCheio);
        pst.setString(7,  fit(princAtivo, 250));
        pst.setString(8,  observacoes);
        pst.setDouble(9,  HosUtil.num(rs, "CUSTO"));
        pst.setDouble(10, HosUtil.num(rs, "FRACAO"));
        pst.setDouble(11, HosUtil.num(rs, "DSC_MAX"));
        pst.setDouble(12, HosUtil.num(rs, "PRC_PROMO"));
        pst.setDate(13,   rs.getDate("VIGENCIA"));
        pst.setDouble(14, HosUtil.num(rs, "EST_MINIMO"));
        pst.setDouble(15, HosUtil.num(rs, "EST_MAXIMO"));
        pst.setDouble(16, HosUtil.num(rs, "COMISSAO"));
        pst.setString(17, controlado ? "CONTROLE ESPECIAL" : null);
        pst.setTimestamp(18, cadastro(rs));
        pst.setDouble(19, HosUtil.num(rs, "CUSTOMEDIO"));
        pst.setString(20, ativo ? "1" : "0");
        pst.setString(21, fit(HosUtil.txt(rs.getString("NR_REG_MS")), 20));
        pst.setDouble(22, HosUtil.num(rs, "PMC"));
        pst.setDouble(23, HosUtil.num(rs, "REDUCAO_BASE"));
        pst.setDouble(24, HosUtil.num(rs, "PRC_FARMACIA_POPULAR"));
        pst.setString(25, fit(HosUtil.txt(rs.getString("PROLONGADO")), 3));
        // Origem do produto: lida da base, não fixada — ver HosUtil.origemProduto.
        pst.setString(26, HosUtil.origemProduto((int) HosUtil.num(rs, "ORIGEM_CST")));
        pst.setString(27, fit(HosUtil.txt(rs.getString("LOCALIZACAO")), 80));
        setIdOuNulo(pst, 28, mapaSubcategoria, HosUtil.normalizar(rs.getString("CLASSIFICACAO")));
        setIdOuNulo(pst, 29, mapaFabricante,   HosUtil.normalizar(rs.getString("FABRICANTE")));
        setIdOuNulo(pst, 30, mapaUnidade,      HosUtil.normalizar(rs.getString("UNIDADE")));
        setIdOuNulo(pst, 31, mapaCategoria,    HosUtil.normalizar(rs.getString("GRUPO")));
        setIdOuNulo(pst, 32, mapaNcm,          HosUtil.numeroInteiro(rs, "COD_NBM"));
        pst.setString(33, pc == null ? null : pc[0]);
        pst.setString(34, pc == null ? null : pc[1]);
        pst.setDouble(35, pc == null ? 0.0 : Double.parseDouble(pc[2]));
        pst.setDouble(36, pc == null ? 0.0 : Double.parseDouble(pc[3]));
        setIdOuNulo(pst, 37, mapaCest, HosUtil.cest7(HosUtil.numeroInteiro(rs, "CODIGO_CEST")));

        Integer idCst = HosTributacao.resolverCst(simples, cstOrigem, mapaCstA, mapaCstB);
        if (idCst == null) pst.setNull(38, java.sql.Types.INTEGER);
        else pst.setInt(38, idCst.intValue());
        pst.setInt(39, HosTributacao.resolverCfop(cstOrigem));
        pst.setDouble(40, estoque);
        pst.setDouble(41, HosTributacao.aliquotaIcms(aliquota));
        pst.executeUpdate();
    }

    /** Duas casas, como o {@code round(...,2)} do script do setor. */
    private static double arredondar(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    /** A data de cadastro da origem é só DATE; a hora entra como a do momento da migração. */
    private static java.sql.Timestamp cadastro(ResultSet rs) throws SQLException {
        java.sql.Date d = rs.getDate("DATACADASTRO");
        if (d == null) return new java.sql.Timestamp(System.currentTimeMillis());
        java.util.Calendar agora = java.util.Calendar.getInstance();
        java.util.Calendar cal = java.util.Calendar.getInstance();
        cal.setTimeInMillis(d.getTime());
        cal.set(java.util.Calendar.HOUR_OF_DAY, agora.get(java.util.Calendar.HOUR_OF_DAY));
        cal.set(java.util.Calendar.MINUTE,      agora.get(java.util.Calendar.MINUTE));
        cal.set(java.util.Calendar.SECOND,      agora.get(java.util.Calendar.SECOND));
        return new java.sql.Timestamp(cal.getTimeInMillis());
    }

    private static boolean rsNuloEstoque(ResultSet rs) {
        try { rs.getDouble("ESTOQUE_EMPRESA"); return rs.wasNull(); }
        catch (SQLException e) { return false; }
    }

    /**
     * Os códigos de barras extras de um produto, fora o que já está no próprio produto.
     * A ordem é a da origem, então o "segundo código" é sempre o mesmo entre execuções.
     */
    private static List<String> extrasDo(Map<String, List<String>> todos,
                                         String codigo, String principal) {
        List<String> lista = todos.get(codigo);
        if (lista == null || lista.isEmpty()) return new ArrayList<String>();
        List<String> fora = new ArrayList<String>();
        for (String b : lista) {
            if (b.isEmpty() || b.equals(principal) || fora.contains(b)) continue;
            fora.add(b);
        }
        return fora;
    }

    /** {@code COD_BARRAS}: 63.720 linhas na base medida — cabe em memória sem problema. */
    private Map<String, List<String>> carregarBarrasExtras(Connection fb) {
        Map<String, List<String>> mapa = new HashMap<String, List<String>>();
        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT CODIGO, COD_BARRA FROM COD_BARRAS ORDER BY CODIGO");
            while (rs.next()) {
                String cod   = HosUtil.numeroInteiro(rs, 1);
                String barra = HosUtil.numeroInteiro(rs, 2);
                if (cod.isEmpty() || barra.isEmpty()) continue;
                List<String> lista = mapa.get(cod);
                if (lista == null) { lista = new ArrayList<String>(); mapa.put(cod, lista); }
                lista.add(barra);
            }
        } catch (SQLException e) {
            LOG.warning("[HosProdutoStep] COD_BARRAS: " + e.getMessage());
        } finally { close(rs); close(st); }
        LOG.info("[HosProdutoStep] " + mapa.size() + " produto(s) com codigo em COD_BARRAS.");
        return mapa;
    }

    /** {@code ALIQUOTA} (texto) → CST da origem. 272 linhas, 16 alíquotas distintas. */
    private Map<String, String> carregarTributacaoIcms(Connection fb) {
        Map<String, String> mapa = new HashMap<String, String>();
        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT ALIQUOTA, CST FROM TRIBUTACAO_ICMS");
            while (rs.next()) {
                String chave = HosUtil.normalizar(rs.getString("ALIQUOTA"));
                String cst   = HosUtil.txt(rs.getString("CST"));
                if (chave.isEmpty() || cst.isEmpty()) continue;
                String anterior = mapa.get(chave);
                if (anterior == null) { mapa.put(chave, cst); continue; }
                if (!anterior.equals(cst)) {
                    LOG.warning("[HosProdutoStep] ALIQUOTA '" + chave + "' aparece com CST "
                        + anterior + " e " + cst + " - fica o primeiro.");
                }
            }
        } catch (SQLException e) {
            LOG.warning("[HosProdutoStep] TRIBUTACAO_ICMS: " + e.getMessage());
        } finally { close(rs); close(st); }
        LOG.info("[HosProdutoStep] " + mapa.size() + " aliquota(s) distinta(s) com CST.");
        return mapa;
    }

    /**
     * {@code PISCOFINS} (5 linhas) → {CST do PIS, CST do COFINS, alíquota PIS, alíquota
     * COFINS}. O de-para por descrição é o do script do setor.
     */
    private Map<String, String[]> carregarPisCofins(Connection fb) {
        Map<String, String[]> mapa = new HashMap<String, String[]>();
        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT CODIGO, DESCRICAO, ALIQUOTAPIS, ALIQUOTACOFINS FROM PISCOFINS");
            while (rs.next()) {
                String cod = HosUtil.numeroInteiro(rs, 1);
                if (cod.isEmpty()) continue;
                String cst = cstPisCofins(HosUtil.normalizar(rs.getString("DESCRICAO")));
                mapa.put(cod, new String[]{
                    cst, cst,
                    String.valueOf(HosUtil.num(rs, "ALIQUOTAPIS")),
                    String.valueOf(HosUtil.num(rs, "ALIQUOTACOFINS"))});
            }
        } catch (SQLException e) {
            LOG.warning("[HosProdutoStep] PISCOFINS: " + e.getMessage());
        } finally { close(rs); close(st); }
        return mapa;
    }

    /** O de-para do script: ISENTO 07, NORMAL 01, RETIDO 04, ALIQUOTA ZERO 06, SUSPENSO 09. */
    private static String cstPisCofins(String descricaoNormalizada) {
        String d = descricaoNormalizada;
        if (d.equals("NORMAL"))        return "01";
        if (d.equals("RETIDO"))        return "04";
        if (d.equals("ALIQUOTA ZERO")) return "06";
        if (d.equals("SUSPENSO"))      return "09";
        return "07";                   // ISENTO e o que não tiver regra
    }

    /** O de-para da tabela de CST do LC, por código — nunca por id. */
    private Map<String, Integer> carregarCst(Connection my, String tabela) {
        Map<String, Integer> mapa = new HashMap<String, Integer>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, codigotributario, tabela FROM lc_sistemas.cst");
            while (rs.next()) {
                if (!tabela.equalsIgnoreCase(HosUtil.txt(rs.getString("tabela")))) continue;
                String codigo = HosUtil.txt(rs.getString("codigotributario"));
                if (!codigo.isEmpty() && !mapa.containsKey(codigo)) {
                    mapa.put(codigo, Integer.valueOf(rs.getInt("id")));
                }
            }
        } catch (SQLException e) {
            LOG.warning("[HosProdutoStep] lendo cst: " + e.getMessage());
        } finally { close(rs); close(st); }
        return mapa;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Integer> mapaDo(MigracaoContext ctx, String chave) {
        Object o = ctx.get(chave);
        return (o instanceof Map) ? (Map<String, Integer>) o : new HashMap<String, Integer>();
    }

    private static void setIdOuNulo(PreparedStatement pst, int pos,
                                    Map<String, Integer> mapa, String chave)
            throws SQLException {
        Integer id = (mapa == null || chave == null || chave.isEmpty()) ? null : mapa.get(chave);
        if (id == null) pst.setNull(pos, java.sql.Types.INTEGER);
        else pst.setInt(pos, id.intValue());
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto", "rollback produto");
    }
}

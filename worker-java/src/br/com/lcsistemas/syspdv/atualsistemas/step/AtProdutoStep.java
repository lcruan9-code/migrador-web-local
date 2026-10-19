package br.com.lcsistemas.syspdv.atualsistemas.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;

/**
 * ATUAL SISTEMAS ({@code cadpro} + {@code estsal} + {@code tabicm}) &rarr;
 * {@code lc_sistemas.produto}.
 *
 * <p><b>O cadastro é partido em dois.</b> A {@code cadpro} guarda o que é do item (nome,
 * barras, NCM, CEST, grupo, marca, unidade, fornecedor) e a {@code estsal} guarda o que é da
 * loja — preço, custo, comissão, estoque, promoção e tributação. A ligação é a
 * {@code matricula}, e a {@code estsal} é <b>por filial</b>: a migração lê a
 * {@link AtUtil#FILIAL}, como o script do setor.
 *
 * <p><b>O estoque é uma conta, não uma coluna</b>: {@code (anteriorv + entradav) − saidav}. Na
 * base de referência dá 365 itens positivos e 63 negativos — o {@code AjusteGeralStep} zera o
 * que fica abaixo de zero.
 *
 * <p><b>O código de barras longo não é barra.</b> A regra do script: quando o
 * {@code codigo_barra} passa de 14 caracteres ele não é GTIN, então vai para a referência e a
 * coluna de barras fica vazia. Na base de referência 729 dos 825 produtos têm barras.
 *
 * <p><b>A tributação vem da {@code tabicm}</b>, apontada pelo {@code estsal.decreto}. Ela
 * guarda CSOSN (102, 103 e 500 na base de referência); num cliente do regime NORMAL o código
 * passa pelo de-para de {@link AtUtil#cstNormalDoCsosn}.
 *
 * <p><b>PIS e COFINS dividem a mesma coluna de CST na origem</b> ({@code cst_pis_saida}): a
 * {@code estsal} não tem um {@code cst_cofins_saida}. As alíquotas, essas sim, são separadas.
 */
public class AtProdutoStep extends StepBase {

    private static final int AUTO_INCREMENT_INICIAL = 100000;
    /** CFOP de venda tributada normal. */
    private static final int CFOP_PADRAO = 289;
    /** CFOP de venda com substituição tributária. */
    private static final int CFOP_ST = 355;
    /** {@code codigo_barras} do LC é varchar(15); acima de 14 a origem não guarda GTIN. */
    private static final int BARRAS_MAX = 14;
    private static final String CSOSN_PADRAO = "102";
    private static final String CST_PADRAO = "00";
    private static final String CSOSN_ST = "500";
    private static final String CST_ST = "60";
    /** CST de PIS/COFINS que a origem usa como "sem tributação" quando vem zerado. */
    private static final String CST_PIS_SEM = "99";

    @Override public String getNome() { return "ProdutoStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = " + AUTO_INCREMENT_INICIAL,
                   "reset AI produto");

        Map<String, Integer> mapaUnidade    = mapa(ctx, AtUtil.MAPA_UNIDADE);
        Map<String, Integer> mapaCategoria  = mapa(ctx, AtUtil.MAPA_CATEGORIA);
        Map<String, Integer> mapaFabricante = mapa(ctx, AtUtil.MAPA_FABRICANTE);
        Map<String, Integer> mapaNcm        = mapa(ctx, AtUtil.MAPA_NCM);
        Map<String, Integer> mapaCest       = mapa(ctx, AtUtil.MAPA_CEST);
        Map<String, Integer> mapaFornecedor = mapa(ctx, AtUtil.MAPA_FORNECEDOR);

        boolean simples = ehSimples(ctx);
        Map<String, Integer> csts;
        try {
            csts = AtUtil.cstsDoRegime(my, simples);
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo cst: " + e.getMessage(), e);
        }
        Integer cstPadrao = csts.get(simples ? CSOSN_PADRAO : CST_PADRAO);
        LOG.info("[AtProdutoStep] regime=" + (simples ? "SIMPLES" : "NORMAL")
               + " | padrao id_cst=" + cstPadrao);

        int ins = 0, ign = 0, err = 0, negativos = 0, semEstsal = 0;
        PreparedStatement pst = null;
        Statement st = null; ResultSet rs = null;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.produto(observacoes, codigo, nome, descricao, referencia, "
                + "codigo_barras, trib_genero, peso_bruto, pode_balanca, pode_lerpeso, "
                + "datahora_cadastro, datahora_alteracao, comissao, preco_custo, preco_compra, "
                + "preco_venda, preco_venda2, qtd_minimapv2, estoque, estoque_minimo, "
                + "estoque_max, local, data_promocaoinicial, data_promocaofinal, preco_promocao, "
                + "trib_pissaida, trib_cofinssaida, trib_ipisaida, trib_pisaliqsaida, "
                + "trib_cofinsaliqsaida, trib_ipialiqsaida, id_fornecedor, id_fabricante, "
                + "id_categoria, id_unidade, id_ncm, id_cest, id_cst, id_cfop, ativo, id_empresa) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,NOW(),?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,"
                + ID_EMPRESA + ")");

            st = ctx.getOrigemConn().createStatement();
            rs = st.executeQuery(
                "SELECT p.matricula, p.descricao, p.desc_fabrica, p.codigo_barra, p.referencia, "
              + "p.codigo_fiscal, p.codigo_cest, p.peso, p.utiliza_balanca, p.data_inc, "
              + "p.fornecedor, p.marca, p.grupo, p.unidade, "
              + "e.comissao_vista, e.vrcustov, e.vrcomprav, e.vrvendav, e.vrvendaa, "
              + "e.atac_minimo, e.anteriorv, e.entradav, e.saidav, e.estoque_minimo, "
              + "e.estoque_maximo, e.local, e.promocao_inicio, e.promocao_fim, "
              + "e.promocao_preco, e.cst_pis_saida, e.cst_ipi_saida, e.aliq_pis, e.aliq_cofins, "
              + "e.aliq_ipi, e.enviacheckout, i.csosn "
              + "FROM " + AtUtil.SCHEMA + ".cadpro p "
              + "LEFT JOIN " + AtUtil.SCHEMA + ".estsal e "
              + "  ON e.matricula = p.matricula AND e.filial = " + AtUtil.FILIAL + " "
              + "LEFT JOIN " + AtUtil.SCHEMA + ".tabicm i ON i.id = e.decreto "
              + "ORDER BY p.matricula");

            while (rs.next()) {
                String nome = AtUtil.upper(rs, "descricao");
                if (nome.isEmpty()) { ign++; continue; }

                String ncm = AtUtil.normNcm(AtUtil.txt(rs, "codigo_fiscal"));
                String cest = AtUtil.normCest(AtUtil.txt(rs, "codigo_cest"));
                String barraBruta = AtUtil.txt(rs, "codigo_barra");
                boolean barraLonga = barraBruta.length() > BARRAS_MAX;
                String referencia = barraLonga ? barraBruta : AtUtil.txt(rs, "referencia");

                String csosn = AtUtil.txt(rs, "csosn");
                if (csosn.isEmpty()) semEstsal++;
                String codigoTributario = simples ? csosn : AtUtil.cstNormalDoCsosn(csosn);
                Integer idCst = csts.get(codigoTributario);
                if (idCst == null) idCst = cstPadrao;
                boolean st_ = simples ? CSOSN_ST.equals(codigoTributario)
                                      : CST_ST.equals(codigoTributario);

                double estoque = AtUtil.num(rs, "anteriorv") + AtUtil.num(rs, "entradav")
                               - AtUtil.num(rs, "saidav");
                if (estoque < 0) negativos++;
                boolean balanca = "S".equalsIgnoreCase(AtUtil.txt(rs, "utiliza_balanca"));

                try {
                    pst.setString(1, "MIGRADO DO SISTEMA ATUAL SISTEMAS");
                    pst.setString(2, fit(AtUtil.txt(rs, "matricula"), 50));
                    pst.setString(3, fit(nome, 250));
                    pst.setString(4, fit(AtUtil.upper(rs, "desc_fabrica"), 250));
                    pst.setString(5, fit(referencia, 50));
                    pst.setString(6, barraLonga ? "" : barraBruta);
                    pst.setString(7, ncm.length() >= 2 ? ncm.substring(0, 2) : "");
                    pst.setDouble(8, AtUtil.num(rs, "peso"));
                    pst.setString(9, balanca ? "S" : "N");
                    pst.setString(10, fit(AtUtil.txt(rs, "enviacheckout"), 2));
                    pst.setString(11, AtUtil.data(rs, "data_inc"));
                    pst.setDouble(12, AtUtil.num(rs, "comissao_vista"));
                    pst.setDouble(13, AtUtil.num(rs, "vrcustov"));
                    pst.setDouble(14, AtUtil.num(rs, "vrcomprav"));
                    pst.setDouble(15, AtUtil.num(rs, "vrvendav"));
                    pst.setDouble(16, AtUtil.num(rs, "vrvendaa"));
                    pst.setDouble(17, AtUtil.num(rs, "atac_minimo"));
                    pst.setDouble(18, estoque);
                    pst.setDouble(19, AtUtil.num(rs, "estoque_minimo"));
                    pst.setDouble(20, AtUtil.num(rs, "estoque_maximo"));
                    pst.setString(21, fit(AtUtil.txt(rs, "local"), 80));
                    pst.setString(22, AtUtil.data(rs, "promocao_inicio"));
                    pst.setString(23, AtUtil.data(rs, "promocao_fim"));
                    pst.setDouble(24, AtUtil.num(rs, "promocao_preco"));
                    String cstPis = cstPisCofins(rs);
                    pst.setString(25, cstPis);
                    pst.setString(26, cstPis);
                    pst.setString(27, cstIpi(rs));
                    pst.setDouble(28, AtUtil.num(rs, "aliq_pis"));
                    pst.setDouble(29, AtUtil.num(rs, "aliq_cofins"));
                    pst.setDouble(30, AtUtil.num(rs, "aliq_ipi"));
                    setIdOuNulo(pst, 31, mapaFornecedor.get(AtUtil.txt(rs, "fornecedor")));
                    setIdOuNulo(pst, 32, mapaFabricante.get(AtUtil.txt(rs, "marca")));
                    setIdOuNulo(pst, 33, mapaCategoria.get(AtUtil.txt(rs, "grupo")));
                    setIdOuNulo(pst, 34, mapaUnidade.get(chaveUnidade(AtUtil.txt(rs, "unidade"))));
                    setIdOuNulo(pst, 35, mapaNcm.get(ncm));
                    setIdOuNulo(pst, 36, mapaCest.get(cest));
                    setIdOuNulo(pst, 37, idCst);
                    pst.setInt(38, st_ ? CFOP_ST : CFOP_PADRAO);
                    pst.setInt(39, 1);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[AtProdutoStep] " + nome + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto " + nome + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ex) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro gravando produto: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        if (semEstsal > 0) {
            LOG.info("[AtProdutoStep] " + semEstsal + " produto(s) sem regra de tributacao na"
                + " filial " + AtUtil.FILIAL + " — ficaram com o CST padrao do regime.");
        }
        if (negativos > 0) {
            LOG.warning("[AtProdutoStep] " + negativos + " produto(s) com estoque NEGATIVO na"
                + " origem; o AjusteGeral zera o saldo abaixo de zero no fim da migracao.");
            guardarAmostraErro(ctx, negativos + " produto(s) com estoque negativo na origem"
                + " (zerados pelo AjusteGeral)");
        }
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** A unidade entra no cadastro em maiúscula e sem ponto; aqui a chave tem que bater. */
    static String chaveUnidade(String bruto) {
        return (bruto == null ? "" : bruto).trim().toUpperCase().replace(".", "");
    }

    /** CST de PIS/COFINS: zerado na origem significa "não tributado" (99). */
    static String cstPisCofins(ResultSet rs) {
        return normCstPisCofins(AtUtil.txt(rs, "cst_pis_saida"));
    }

    static String cstIpi(ResultSet rs) {
        return normCstPisCofins(AtUtil.txt(rs, "cst_ipi_saida"));
    }

    static String normCstPisCofins(String bruto) {
        String s = (bruto == null ? "" : bruto).replaceAll("[^0-9]", "");
        if (s.isEmpty()) return CST_PIS_SEM;
        // "0" e "00" sao o vazio deste sistema, nao o CST 00.
        if (Integer.parseInt(s.length() > 3 ? s.substring(0, 3) : s) == 0) return CST_PIS_SEM;
        return s.length() > 2 ? s.substring(s.length() - 2) : s;
    }

    private static void setIdOuNulo(PreparedStatement pst, int pos, Integer id) throws SQLException {
        if (id == null) pst.setNull(pos, java.sql.Types.INTEGER);
        else pst.setInt(pos, id.intValue());
    }

    private static boolean ehSimples(MigracaoContext ctx) {
        String regime = ctx.getConfig().getRegimeTributario();
        return regime == null || regime.trim().isEmpty()
            || regime.trim().toUpperCase().startsWith("SIMPLES");
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Integer> mapa(MigracaoContext ctx, String chave) {
        Object o = ctx.get(chave);
        return o instanceof Map ? (Map<String, Integer>) o : new HashMap<String, Integer>();
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto", "rollback produto");
    }
}

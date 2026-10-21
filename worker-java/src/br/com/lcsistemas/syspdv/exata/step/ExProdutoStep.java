package br.com.lcsistemas.syspdv.exata.step;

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
 * EXATA ({@code PRODUTO}) &rarr; {@code lc_sistemas.produto}.
 *
 * <p>Um cadastro só, com preço, tributação e estoque na mesma linha. 34 produtos na base de
 * referência — é uma fábrica de água de coco, catálogo curto e volume alto.
 *
 * <p><b>O campo de barras quase nunca tem barras.</b> Só 9 dos 34 trazem EAN de 13 dígitos; no
 * resto a origem grava o texto {@code "SEM GTIN"}. Por isso a regra do script é de tamanho
 * exato ({@code if(length(codbarra)=13, codbarra, '')}) e o que não tem 13 vai para a
 * referência — menos o próprio {@code "SEM GTIN"}, que é o "sem código" do sistema e não
 * referência nenhuma (ver {@link ExUtil#refDasBarras}).
 *
 * <p><b>Balança pelo tamanho do código</b>, regra literal do script:
 * {@code where length(codigo) in (4, 6)} liga {@code pode_balanca} e {@code pode_fracionado}.
 *
 * <p><b>Tributação.</b> A origem guarda CSOSN ({@code 101} em 15 produtos e {@code 102} em 19
 * na base de referência) e o script tem um de-para próprio, que {@link #csosnDoScript} repete.
 * Num cliente do regime NORMAL o código ainda passa pelo de-para de
 * {@link ExUtil#cstNormalDoCsosn}, senão não existiria na tabela A.
 */
public class ExProdutoStep extends StepBase {

    private static final int AUTO_INCREMENT_INICIAL = 100000;
    /** CFOP de venda tributada normal. */
    private static final int CFOP_PADRAO = 289;
    /** CFOP de venda com substituição tributária. */
    private static final int CFOP_ST = 355;
    private static final String CSOSN_PADRAO = "102";
    private static final String CST_PADRAO = "00";
    private static final String CSOSN_ST = "500";
    private static final String CST_ST = "60";

    @Override public String getNome() { return "ProdutoStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = " + AUTO_INCREMENT_INICIAL,
                   "reset AI produto");

        Map<String, Integer> mapaUnidade   = mapa(ctx, ExUtil.MAPA_UNIDADE);
        Map<String, Integer> mapaCategoria = mapa(ctx, ExUtil.MAPA_CATEGORIA);
        Map<String, Integer> mapaNcm       = mapa(ctx, ExUtil.MAPA_NCM);
        Map<String, Integer> mapaCest      = mapa(ctx, ExUtil.MAPA_CEST);

        boolean simples = ehSimples(ctx);
        Map<String, Integer> csts;
        try {
            csts = ExUtil.cstsDoRegime(my, simples);
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo cst: " + e.getMessage(), e);
        }
        Integer cstPadrao = csts.get(simples ? CSOSN_PADRAO : CST_PADRAO);
        LOG.info("[ExProdutoStep] regime=" + (simples ? "SIMPLES" : "NORMAL")
               + " | padrao id_cst=" + cstPadrao);

        int ins = 0, ign = 0, err = 0, balanca = 0;
        PreparedStatement pst = null;
        Statement st = null; ResultSet rs = null;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.produto(observacoes, codigo, nome, descricao, "
                + "referencia, codigo_barras, trib_genero, pode_balanca, pode_fracionado, "
                + "pode_lerpeso, datahora_cadastro, datahora_alteracao, preco_custo, "
                + "margem_lucro, preco_venda, preco_venda2, qtd_minimapv2, custo_medio, "
                + "estoque, estoque_minimo, local, trib_icmsaliqsaida, trib_pisaliqsaida, "
                + "trib_cofinsaliqsaida, trib_ipisaida, peso_bruto, id_categoria, id_unidade, "
                + "id_ncm, id_cest, id_cst, id_cfop, ativo, id_empresa) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,NOW(),?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,"
                + ID_EMPRESA + ")");

            st = ctx.getOrigemConn().createStatement();
            rs = st.executeQuery(
                "SELECT CODIGO, DESCRICAO, COMPLEMENTO, CODBARRA, REFERENCIA, LOCALIZACAO, "
              + "GRUPO, UNIDADE, NCM, CEST, CSOSN, CSTIPI, ALIQ_ICM, ALIQ_PIS, ALIQ_COF, "
              + "PR_CUSTO, MARGEM, PR_VENDA, PRECO_ATACADO, QTD_ATACADO, CUSTO_MEDIO, "
              + "QTD_ATUAL, QTD_MIN, PESO, ATIVO, DT_CADASTRO FROM PRODUTO ORDER BY CODIGO");

            while (rs.next()) {
                // Regra do script: where length(descricao) >= 1.
                String nome = ExUtil.upper(rs, "DESCRICAO");
                if (nome.isEmpty()) { ign++; continue; }

                String codigo = ExUtil.txt(rs, "CODIGO");
                String ncm = ExUtil.normNcm(ExUtil.txt(rs, "NCM"));
                String cest = ExUtil.normCest(ExUtil.txt(rs, "CEST"));
                String barras = ExUtil.normBarras(ExUtil.txt(rs, "CODBARRA"));
                String referencia = ExUtil.upper(rs, "REFERENCIA");
                if (referencia.isEmpty()) referencia = ExUtil.refDasBarras(ExUtil.txt(rs, "CODBARRA"));

                String codigoTributario = csosnDoScript(ExUtil.txt(rs, "CSOSN"), csts, simples);
                Integer idCst = csts.get(codigoTributario);
                if (idCst == null) idCst = cstPadrao;
                boolean comSt = simples ? CSOSN_ST.equals(codigoTributario)
                                        : CST_ST.equals(codigoTributario);

                boolean naBalanca = ehDaBalanca(codigo);
                if (naBalanca) balanca++;

                try {
                    pst.setString(1, "MIGRADO DO SISTEMA EXATA");
                    pst.setString(2, fit(codigo, 50));
                    pst.setString(3, fit(nome, 250));
                    pst.setString(4, fit(ExUtil.upper(rs, "COMPLEMENTO"), 250));
                    pst.setString(5, fit(referencia, 50));
                    pst.setString(6, fit(barras, 15));
                    pst.setString(7, ncm.length() >= 2 ? ncm.substring(0, 2) : "");
                    pst.setString(8, naBalanca ? "S" : "N");
                    pst.setString(9, naBalanca ? "S" : "N");
                    pst.setString(10, "N");
                    pst.setString(11, ExUtil.data(rs, "DT_CADASTRO"));
                    pst.setDouble(12, ExUtil.num(rs, "PR_CUSTO"));
                    pst.setDouble(13, ExUtil.num(rs, "MARGEM"));
                    pst.setDouble(14, ExUtil.num(rs, "PR_VENDA"));
                    pst.setDouble(15, ExUtil.num(rs, "PRECO_ATACADO"));
                    pst.setDouble(16, ExUtil.num(rs, "QTD_ATACADO"));
                    pst.setDouble(17, ExUtil.num(rs, "CUSTO_MEDIO"));
                    pst.setDouble(18, ExUtil.num(rs, "QTD_ATUAL"));
                    pst.setDouble(19, ExUtil.num(rs, "QTD_MIN"));
                    pst.setString(20, fit(ExUtil.upper(rs, "LOCALIZACAO"), 80));
                    pst.setDouble(21, ExUtil.num(rs, "ALIQ_ICM"));
                    pst.setDouble(22, ExUtil.num(rs, "ALIQ_PIS"));
                    pst.setDouble(23, ExUtil.num(rs, "ALIQ_COF"));
                    pst.setString(24, fit(ExUtil.txt(rs, "CSTIPI"), 2));
                    pst.setDouble(25, ExUtil.num(rs, "PESO"));
                    setIdOuNulo(pst, 26, mapaCategoria.get(ExUtil.txt(rs, "GRUPO")));
                    setIdOuNulo(pst, 27, mapaUnidade.get(chaveUnidade(ExUtil.txt(rs, "UNIDADE"))));
                    setIdOuNulo(pst, 28, mapaNcm.get(ncm));
                    setIdOuNulo(pst, 29, mapaCest.get(cest));
                    setIdOuNulo(pst, 30, idCst);
                    pst.setInt(31, comSt ? CFOP_ST : CFOP_PADRAO);
                    pst.setInt(32, ExUtil.ativo(ExUtil.txt(rs, "ATIVO")) ? 1 : 0);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[ExProdutoStep] " + nome + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto " + nome + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ex) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro gravando produto: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        if (balanca > 0) {
            LOG.info("[ExProdutoStep] " + balanca + " produto(s) marcados para balanca pelo"
                   + " tamanho do codigo (4 ou 6 digitos).");
        }
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /**
     * Produto de balança: o script decide pelo <b>tamanho do código</b>
     * ({@code where length(codigo) in (4, 6)}), que é como a loja numera o que vai na etiqueta.
     */
    static boolean ehDaBalanca(String codigo) {
        int n = (codigo == null ? "" : codigo.trim()).length();
        return n == 4 || n == 6;
    }

    /**
     * O CSOSN que vai para o LC, com o de-para do script do setor.
     *
     * <p>O {@code if} aninhado do script, em ordem: código que não existe na tabela do regime
     * vira {@code 102}; {@code 0}, {@code 10} e {@code 20} também; {@code 40}, {@code 50} e
     * {@code 51} viram {@code 300}; {@code 60} vira {@code 500}; {@code 90} vira {@code 900}.
     * No regime NORMAL o resultado ainda atravessa o de-para CSOSN&rarr;CST.
     */
    static String csosnDoScript(String bruto, Map<String, Integer> csts, boolean simples) {
        String c = (bruto == null ? "" : bruto).trim();
        String alvo;
        if (c.isEmpty()) alvo = CSOSN_PADRAO;
        else if ("0".equals(c) || "00".equals(c) || "10".equals(c) || "20".equals(c)) alvo = CSOSN_PADRAO;
        else if ("40".equals(c) || "50".equals(c) || "51".equals(c)) alvo = "300";
        else if ("60".equals(c)) alvo = CSOSN_ST;
        else if ("90".equals(c)) alvo = "900";
        else alvo = c;

        if (!simples) return ExUtil.cstNormalDoCsosn(alvo);
        return csts.containsKey(alvo) ? alvo : CSOSN_PADRAO;
    }

    /** A unidade entra no cadastro em maiúscula e sem ponto; aqui a chave tem que bater. */
    static String chaveUnidade(String bruto) {
        return (bruto == null ? "" : bruto).trim().toUpperCase().replace(".", "");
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

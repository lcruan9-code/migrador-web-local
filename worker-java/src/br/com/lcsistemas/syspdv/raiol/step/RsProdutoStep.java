package br.com.lcsistemas.syspdv.raiol.step;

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
 * RAIOL SISTEMAS ({@code PRODUTO}) &rarr; {@code lc_sistemas.produto}.
 *
 * <p>1.442 produtos na base de referência, com preço, tributação e estoque na mesma linha.
 *
 * <p><b>O código do produto não é o {@code CODIGO}.</b> O script do setor manda o
 * {@code PREFIXO_BALANCA}, e depois o lapida com três UPDATEs em sequência — é a parte mais
 * própria deste sistema e está toda em {@link #codigoDoProduto}.
 *
 * <p><b>A tributação tem dois caminhos.</b> O script escreve os dois UPDATEs, um por tabela de
 * CST: no SIMPLES (tabela B) lê o {@code CSOSN}; no NORMAL (tabela A) lê o
 * {@code SUBSTRING(CSTICMS, 2)}. O primeiro dígito do {@code CSTICMS} é a <b>origem da
 * mercadoria</b>, não o CST — na base de referência o campo vale {@code '000'} em 1.360
 * produtos, que é origem 0 + CST 00. Quem escolhe o caminho é o regime do portal.
 */
public class RsProdutoStep extends StepBase {

    private static final int AUTO_INCREMENT_INICIAL = 100000;
    /** CFOP de venda tributada normal. */
    private static final int CFOP_PADRAO = 289;
    /** CFOP de venda com substituição tributária. */
    private static final int CFOP_ST = 355;
    /** {@code codigo_barras} do LC é varchar(15). */
    private static final int BARRAS_MAX = 15;
    private static final String CSOSN_PADRAO = "102";
    private static final String CST_PADRAO = "00";
    private static final String CSOSN_ST = "500";
    private static final String CST_ST = "60";
    /** O tamanho do código de balança depois de lapidado — e o gatilho do pesável. */
    static final int CODIGO_BALANCA = 6;

    @Override public String getNome() { return "ProdutoStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = " + AUTO_INCREMENT_INICIAL,
                   "reset AI produto");

        Map<String, Integer> mapaUnidade    = mapa(ctx, RsUtil.MAPA_UNIDADE);
        Map<String, Integer> mapaCategoria  = mapa(ctx, RsUtil.MAPA_CATEGORIA);
        Map<String, Integer> mapaFabricante = mapa(ctx, RsUtil.MAPA_FABRICANTE);
        Map<String, Integer> mapaNcm        = mapa(ctx, RsUtil.MAPA_NCM);
        Map<String, Integer> mapaCest       = mapa(ctx, RsUtil.MAPA_CEST);

        boolean simples = ehSimples(ctx);
        Map<String, Integer> csts;
        try {
            csts = RsUtil.cstsDoRegime(my, simples);
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo cst: " + e.getMessage(), e);
        }
        Integer cstPadrao = csts.get(simples ? CSOSN_PADRAO : CST_PADRAO);
        LOG.info("[RsProdutoStep] regime=" + (simples ? "SIMPLES" : "NORMAL")
               + " | padrao id_cst=" + cstPadrao);

        int ins = 0, ign = 0, err = 0, balanca = 0, semCodigo = 0;
        PreparedStatement pst = null;
        Statement st = null; ResultSet rs = null;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.produto(observacoes, codigo, nome, descricao, "
                + "referencia, codigo_barras, trib_genero, pode_balanca, pode_fracionado, "
                + "pode_lerpeso, datahora_cadastro, datahora_alteracao, preco_custo, "
                + "margem_lucro, preco_venda, preco_venda2, qtd_minimapv2, custo_medio, "
                + "estoque, estoque_minimo, local, trib_icmsaliqsaida, trib_pisaliqsaida, "
                + "trib_cofinsaliqsaida, peso_bruto, id_categoria, id_unidade, id_fabricante, "
                + "id_ncm, id_cest, id_cst, id_cfop, ativo, id_empresa) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,NOW(),?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,"
                + ID_EMPRESA + ")");

            st = ctx.getOrigemConn().createStatement();
            rs = st.executeQuery(
                "SELECT CODIGO, PREFIXO_BALANCA, DESCRICAO, COMPLEMENTO, CODBARRA, REFERENCIA, "
              + "LOCALIZACAO, GRUPO, FK_MARCA, UNIDADE, NCM, CEST, CSOSN, CSTICMS, ALIQ_ICM, "
              + "ALIQ_PIS, ALIQ_COF, PR_CUSTO, MARGEM, PR_VENDA, PRECO_ATACADO, QTD_ATACADO, "
              + "CUSTO_MEDIO, QTD_ATUAL, QTD_MIN, PESO, ATIVO, DT_CADASTRO "
              + "FROM PRODUTO ORDER BY CODIGO");

            while (rs.next()) {
                // Regra do script: where length(descricao) >= 1.
                String nome = RsUtil.upper(rs, "DESCRICAO");
                if (nome.isEmpty()) { ign++; continue; }

                String codigo = codigoDoProduto(RsUtil.txt(rs, "PREFIXO_BALANCA"));
                if (codigo.isEmpty()) semCodigo++;
                boolean naBalanca = codigo.length() == CODIGO_BALANCA;
                if (naBalanca) balanca++;

                String ncm = RsUtil.normNcm(RsUtil.txt(rs, "NCM"));
                String cest = RsUtil.normCest(RsUtil.txt(rs, "CEST"));

                String codigoTributario = simples
                        ? csosnDoScript(RsUtil.txt(rs, "CSOSN"), csts)
                        : cstDoScript(RsUtil.txt(rs, "CSTICMS"), csts);
                Integer idCst = csts.get(codigoTributario);
                if (idCst == null) idCst = cstPadrao;
                boolean comSt = simples ? CSOSN_ST.equals(codigoTributario)
                                        : CST_ST.equals(codigoTributario);

                try {
                    pst.setString(1, "MIGRADO DO SISTEMA RAIOL SISTEMAS");
                    pst.setString(2, fit(codigo, 50));
                    pst.setString(3, fit(nome, 250));
                    pst.setString(4, fit(RsUtil.upper(rs, "COMPLEMENTO"), 250));
                    pst.setString(5, fit(RsUtil.upper(rs, "REFERENCIA"), 50));
                    pst.setString(6, fit(RsUtil.normBarras(RsUtil.txt(rs, "CODBARRA")), BARRAS_MAX));
                    pst.setString(7, ncm.length() >= 2 ? ncm.substring(0, 2) : "");
                    pst.setString(8, naBalanca ? "S" : "N");
                    pst.setString(9, naBalanca ? "S" : "N");
                    pst.setString(10, naBalanca ? "S" : "N");
                    pst.setString(11, RsUtil.data(rs, "DT_CADASTRO"));
                    pst.setDouble(12, RsUtil.num(rs, "PR_CUSTO"));
                    pst.setDouble(13, RsUtil.num(rs, "MARGEM"));
                    pst.setDouble(14, RsUtil.num(rs, "PR_VENDA"));
                    pst.setDouble(15, RsUtil.num(rs, "PRECO_ATACADO"));
                    pst.setDouble(16, RsUtil.num(rs, "QTD_ATACADO"));
                    pst.setDouble(17, RsUtil.num(rs, "CUSTO_MEDIO"));
                    pst.setDouble(18, RsUtil.num(rs, "QTD_ATUAL"));
                    pst.setDouble(19, RsUtil.num(rs, "QTD_MIN"));
                    pst.setString(20, fit(RsUtil.upper(rs, "LOCALIZACAO"), 80));
                    pst.setDouble(21, RsUtil.num(rs, "ALIQ_ICM"));
                    pst.setDouble(22, RsUtil.num(rs, "ALIQ_PIS"));
                    pst.setDouble(23, RsUtil.num(rs, "ALIQ_COF"));
                    pst.setDouble(24, RsUtil.num(rs, "PESO"));
                    setIdOuNulo(pst, 25, mapaCategoria.get(RsUtil.txt(rs, "GRUPO")));
                    setIdOuNulo(pst, 26, mapaUnidade.get(chaveUnidade(RsUtil.txt(rs, "UNIDADE"))));
                    setIdOuNulo(pst, 27, mapaFabricante.get(RsUtil.txt(rs, "FK_MARCA")));
                    setIdOuNulo(pst, 28, mapaNcm.get(ncm));
                    setIdOuNulo(pst, 29, mapaCest.get(cest));
                    setIdOuNulo(pst, 30, idCst);
                    pst.setInt(31, comSt ? CFOP_ST : CFOP_PADRAO);
                    pst.setInt(32, RsUtil.ativo(RsUtil.txt(rs, "ATIVO")) ? 1 : 0);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[RsProdutoStep] " + nome + ": " + e.getMessage());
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
            LOG.info("[RsProdutoStep] " + balanca + " produto(s) de balanca (codigo de "
                   + CODIGO_BALANCA + " digitos): pesavel, fracionado e le peso.");
        }
        if (semCodigo > 0) {
            LOG.info("[RsProdutoStep] " + semCodigo + " produto(s) sem PREFIXO_BALANCA ficaram"
                   + " sem codigo interno — a origem nao tem outro.");
        }
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /**
     * O código interno do produto, lapidado como os três UPDATEs do script fazem em sequência.
     *
     * <p>A origem é o {@code PREFIXO_BALANCA} (878 dos 1.442 produtos têm), e ele vem no
     * formato de etiqueta de balança — <b>todos começam com 2</b>, o prefixo que a balança usa
     * para dizer "este código é de peso". Esse 2 não é do produto, então sai:
     *
     * <pre>
     * 2000003  &rarr;  000003   (tira o 2 da balanca)
     * 20003    &rarr;  0003     &rarr;  000003  (e o lpad completa at&eacute; 6)
     * </pre>
     *
     * <p>O {@code lpad} do script só pega o que tem entre 2 e 5 caracteres; vazio continua
     * vazio e não vira produto de balança.
     *
     * <p>Quem termina com 6 dígitos é pesável — é o que liga {@code pode_balanca},
     * {@code pode_fracionado} e {@code pode_lerpeso} no step.
     */
    static String codigoDoProduto(String prefixoBalanca) {
        String c = (prefixoBalanca == null ? "" : prefixoBalanca).trim();
        if (c.isEmpty()) return "";
        if (c.charAt(0) == '2') c = c.substring(1);
        if (c.length() > 1 && c.length() < CODIGO_BALANCA) {
            StringBuilder sb = new StringBuilder();
            while (sb.length() + c.length() < CODIGO_BALANCA) sb.append('0');
            c = sb.append(c).toString();
        }
        return c;
    }

    /**
     * O CSOSN do SIMPLES, com o de-para do script (tabela B).
     *
     * <p>Código fora da tabela vira {@code 102}; {@code 0}, {@code 10} e {@code 20} também;
     * {@code 40}, {@code 50} e {@code 51} viram {@code 300}; {@code 60} vira {@code 500};
     * {@code 90} vira {@code 900}.
     */
    static String csosnDoScript(String bruto, Map<String, Integer> csts) {
        String c = (bruto == null ? "" : bruto).trim();
        String alvo;
        if (c.isEmpty()) alvo = CSOSN_PADRAO;
        else if ("0".equals(c) || "00".equals(c) || "10".equals(c) || "20".equals(c)) alvo = CSOSN_PADRAO;
        else if ("40".equals(c) || "50".equals(c) || "51".equals(c)) alvo = "300";
        else if ("60".equals(c)) alvo = CSOSN_ST;
        else if ("90".equals(c)) alvo = "900";
        else alvo = c;
        return csts.containsKey(alvo) ? alvo : CSOSN_PADRAO;
    }

    /**
     * O CST do regime NORMAL, com o de-para do script (tabela A).
     *
     * <p><b>O {@code CSTICMS} tem três dígitos e o primeiro é a origem da mercadoria</b>, por
     * isso o script usa {@code substring(csticms, 2)}: {@code '041'} é origem 0 + CST 41.
     * Depois, código fora da tabela vira {@code 00}; {@code 400} vira {@code 41};
     * {@code 500} vira {@code 60}; {@code 102} vira {@code 00}.
     */
    static String cstDoScript(String bruto, Map<String, Integer> csts) {
        String c = (bruto == null ? "" : bruto).trim();
        if (c.length() > 1) c = c.substring(1);
        String alvo;
        if (c.isEmpty()) alvo = CST_PADRAO;
        else if ("400".equals(c)) alvo = "41";
        else if ("500".equals(c)) alvo = CST_ST;
        else if ("102".equals(c)) alvo = CST_PADRAO;
        else alvo = c;
        return csts.containsKey(alvo) ? alvo : CST_PADRAO;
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

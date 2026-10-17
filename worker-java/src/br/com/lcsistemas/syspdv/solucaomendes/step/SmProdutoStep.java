package br.com.lcsistemas.syspdv.solucaomendes.step;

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
 * SOLUÇÃO MENDES ({@code PRODUTO}) &rarr; {@code lc_sistemas.produto}.
 *
 * <p>Tudo o que o produto precisa está na própria {@code PRODUTO} — é um cadastro plano, sem
 * grade e sem tabela de códigos. Na base de referência são 4.420 produtos, 4.419 ativos.
 *
 * <p><b>O código de barras não está no {@code PRO_EAN}.</b> Essa coluna existe e está vazia nos
 * 4.420; o GTIN mora no {@code PRO_REFERENCIA} — 4.391 preenchidos, 4.310 deles com 13 dígitos
 * (mais 29 com 12 e 29 com 14, que são DUN de caixa), e nenhum repetido. O {@code PRO_CODIGO} é
 * um sequencial de 4 posições ("0001") e vai para o campo de código do LC.
 *
 * <p><b>O estoque é o da própria {@code PRODUTO}.</b> A tabela {@code ESTOQUE} é um espelho por
 * empresa e, na base de referência, bate <b>exatamente</b> com o cadastro: mesmas 65.820
 * unidades, mesmos 3.261 itens positivos e 45 negativos, uma empresa só. Os negativos o
 * {@code AjusteGeralStep} zera no fim.
 *
 * <p><b>A tributação é de farmácia: quase tudo ST.</b> 4.418 dos 4.420 produtos têm CSOSN 500
 * com CST 60, CFOP 5405 e alíquota de ICMS 0 — remédio é substituição tributária. O CST da
 * tabela A vem no {@code PRO_CST} com o prefixo colado ({@code "cst60"}); o CSOSN vem numérico
 * no {@code CSOSN_CODIGO}. Qual dos dois vale é o regime escolhido no portal.
 *
 * <p><b>Cuidado com o {@code CST_A}:</b> apesar do nome, ele não é o CST da tabela A — guarda
 * um dígito só e é a <b>origem da mercadoria</b> (ver {@link SmUtil#origemMercadoria}).
 *
 * <p><b>Sem CEST.</b> O produto não tem o campo, e a tabela {@code CEST} da origem é uma lista
 * de referência por NCM com 158 NCMs ambíguos — deduzir dali gravaria CEST errado.
 */
public class SmProdutoStep extends StepBase {

    private static final int AUTO_INCREMENT_INICIAL = 100000;
    /** CFOP de venda tributada normal. */
    private static final int CFOP_PADRAO = 289;
    /** CFOP de venda com substituição tributária. */
    private static final int CFOP_ST = 355;
    /** {@code codigo_barras} do LC é varchar(15). */
    private static final int BARRAS_MAX = 15;
    private static final String CSOSN_PADRAO = "102";
    private static final String CST_PADRAO = "00";
    /** CSOSN e CST de substituição tributária, que mandam o CFOP para o 355. */
    private static final String CSOSN_ST = "500";
    private static final String CST_ST = "60";

    @Override public String getNome() { return "ProdutoStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = " + AUTO_INCREMENT_INICIAL,
                   "reset AI produto");

        Map<String, Integer> mapaUnidade    = mapa(ctx, SmUtil.MAPA_UNIDADE);
        Map<String, Integer> mapaCategoria  = mapa(ctx, SmUtil.MAPA_CATEGORIA);
        Map<String, Integer> mapaFabricante = mapa(ctx, SmUtil.MAPA_FABRICANTE);
        Map<String, Integer> mapaNcm        = mapa(ctx, SmUtil.MAPA_NCM);
        Map<String, Integer> mapaFornecedor = mapa(ctx, SmUtil.MAPA_FORNECEDOR);

        boolean simples = ehSimples(ctx);
        Map<String, Integer> csts;
        try {
            csts = SmUtil.cstsDoRegime(my, simples);
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo cst: " + e.getMessage(), e);
        }
        Integer cstPadrao = csts.get(simples ? CSOSN_PADRAO : CST_PADRAO);
        LOG.info("[SmProdutoStep] regime=" + (simples ? "SIMPLES" : "NORMAL")
               + " | padrao id_cst=" + cstPadrao);

        int ins = 0, ign = 0, err = 0, negativos = 0, semBarras = 0;
        PreparedStatement pst = null;
        Statement st = null; ResultSet rs = null;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.produto(codigo, codigo_barras, referencia, nome, "
                + "preco_custo, preco_compra, custo_medio, preco_venda, estoque, estoque_minimo, "
                + "estoque_max, comissao, pode_balanca, pode_fracionado, local, observacoes, "
                + "datahora_alteracao, trib_genero, trib_icmsaliqsaida, trib_pisaliqsaida, "
                + "trib_cofinsaliqsaida, origem_produto, id_unidade, id_ncm, id_categoria, "
                + "id_fabricante, id_fornecedor, id_cst, id_cfop, ativo, id_empresa) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,0,?,?,?,?,NOW(),?,?,?,?,?,?,?,?,?,?,?,?,?,"
                + ID_EMPRESA + ")");

            st = ctx.getOrigemConn().createStatement();
            rs = st.executeQuery(
                "SELECT PRO_CODIGO, PRO_REFERENCIA, PRO_DESCRICAO, PRO_MARCA, GRU_CODIGO, "
              + "UNI_CODIGO, NCM, CLI_CODIGO, PRO_QUANTIDADE, PRO_MINIMA, PRO_MAXIMA, "
              + "PRO_VENDA, PRO_CUSTO, PRO_CUSTO_MEDIO, PRO_LOCALIZACAO, PRO_INATIVO, "
              + "PRO_CST, CSOSN_CODIGO, CST_A, PRO_ICMS, PRO_PIS, PRO_COFINS "
              + "FROM PRODUTO ORDER BY PRO_CODIGO");

            while (rs.next()) {
                String nome = SmUtil.upper(rs, "PRO_DESCRICAO");
                if (nome.isEmpty()) { ign++; continue; }

                String ncm = SmUtil.normNcm(SmUtil.txt(rs, "NCM"));
                String barras = SmUtil.txt(rs, "PRO_REFERENCIA").replaceAll("[^0-9]", "");
                if (barras.isEmpty()) semBarras++;

                String codigoTributario = simples
                        ? String.valueOf(SmUtil.inteiro(rs, "CSOSN_CODIGO"))
                        : SmUtil.cstDoTexto(SmUtil.txt(rs, "PRO_CST"));
                Integer idCst = csts.get(codigoTributario);
                if (idCst == null) idCst = cstPadrao;
                boolean st_ = simples ? CSOSN_ST.equals(codigoTributario)
                                      : CST_ST.equals(codigoTributario);

                double estoque = SmUtil.num(rs, "PRO_QUANTIDADE");
                if (estoque < 0) negativos++;
                double custo = SmUtil.num(rs, "PRO_CUSTO");
                double custoMedio = SmUtil.num(rs, "PRO_CUSTO_MEDIO");
                if (custoMedio <= 0) custoMedio = custo;

                try {
                    pst.setString(1, fit(SmUtil.txt(rs, "PRO_CODIGO"), 50));
                    pst.setString(2, barras.length() > BARRAS_MAX ? "" : barras);
                    pst.setString(3, fit(barras.length() > BARRAS_MAX ? barras : "", 50));
                    pst.setString(4, fit(nome, 250));
                    pst.setDouble(5, custo);
                    pst.setDouble(6, custo);
                    pst.setDouble(7, custoMedio);
                    pst.setDouble(8, SmUtil.num(rs, "PRO_VENDA"));
                    pst.setDouble(9, estoque);
                    pst.setDouble(10, SmUtil.num(rs, "PRO_MINIMA"));
                    pst.setDouble(11, SmUtil.num(rs, "PRO_MAXIMA"));
                    // A base nao usa balanca: PRO_BALANCA vem nulo nos 4.420.
                    pst.setString(12, "N");
                    pst.setString(13, "N");
                    pst.setString(14, fit(SmUtil.txt(rs, "PRO_LOCALIZACAO"), 80));
                    pst.setString(15, observacoes(rs));
                    pst.setString(16, ncm.length() >= 2 ? ncm.substring(0, 2) : "");
                    pst.setDouble(17, SmUtil.num(rs, "PRO_ICMS"));
                    pst.setDouble(18, SmUtil.num(rs, "PRO_PIS"));
                    pst.setDouble(19, SmUtil.num(rs, "PRO_COFINS"));
                    pst.setString(20, SmUtil.origemMercadoria(SmUtil.txt(rs, "CST_A")));
                    setIdOuNulo(pst, 21, mapaUnidade.get(SmUtil.txt(rs, "UNI_CODIGO")));
                    setIdOuNulo(pst, 22, mapaNcm.get(ncm));
                    setIdOuNulo(pst, 23, mapaCategoria.get(SmUtil.txt(rs, "GRU_CODIGO")));
                    setIdOuNulo(pst, 24, mapaFabricante.get(SmUtil.txt(rs, "PRO_MARCA")));
                    setIdOuNulo(pst, 25, mapaFornecedor.get(SmUtil.txt(rs, "CLI_CODIGO")));
                    setIdOuNulo(pst, 26, idCst);
                    pst.setInt(27, st_ ? CFOP_ST : CFOP_PADRAO);
                    pst.setInt(28, SmUtil.ativo(SmUtil.txt(rs, "PRO_INATIVO")) ? 1 : 0);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[SmProdutoStep] " + nome + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto " + nome + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ex) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro gravando produto: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        if (semBarras > 0) {
            LOG.info("[SmProdutoStep] " + semBarras + " produto(s) sem codigo de barras na origem.");
        }
        if (negativos > 0) {
            LOG.warning("[SmProdutoStep] " + negativos + " produto(s) com estoque NEGATIVO na"
                + " origem; o AjusteGeral zera o saldo abaixo de zero no fim da migracao.");
            guardarAmostraErro(ctx, negativos + " produto(s) com estoque negativo na origem"
                + " (zerados pelo AjusteGeral)");
        }
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** A marca também vai para a observação: é por ela que o balconista procura o similar. */
    private static String observacoes(ResultSet rs) {
        String marca = SmUtil.upper(rs, "PRO_MARCA");
        StringBuilder sb = new StringBuilder();
        if (!marca.isEmpty()) sb.append("LABORATORIO: ").append(marca).append("\n");
        return sb.append("MIGRADO DO SISTEMA SOLUCAO MENDES").toString();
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

package br.com.lcsistemas.syspdv.hardclub.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.hardclub.HardclubVariante;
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
 * HARDCLUB {@code cadprod} → {@code lc_sistemas.produto}.
 *
 * <p>Medido em 14/12/2026 (19.870 linhas):
 * <ul>
 *   <li>Uma filial só ({@code COD_FILIAL='02'} em 100%) e {@code COD_PRODUTO} único — não há
 *       duplicata por filial apesar de a PK incluir a filial;</li>
 *   <li>{@code COD_BARRA}: 889 são o próprio {@code COD_PRODUTO} (código interno de 13
 *       dígitos com zeros à esquerda) — vão como estão, o PDV lê assim. 3 linhas com código
 *       de 1 caractere ({@code ! @ #}: ARREDONDAMENTO, LANCAMENTO CONVENIO SO VALOR) são
 *       lançamentos do caixa, não produto, e ficam fora;</li>
 *   <li>{@code DEL='S'} em 383 — produto excluído na origem, mas 381 têm preço e 41 têm
 *       saldo. Entra com {@code ativo=0}: some do PDV sem perder estoque nem histórico;</li>
 *   <li>Preços: {@code PRECO01} é o de venda; {@code PRECO02} difere em 122 e vira
 *       {@code preco_venda2}. Custo: {@code CUSTO} (&gt;0 em 19.836), compra:
 *       {@code COMPRA} (cai no custo quando zero), médio: {@code MEDCUSTO};</li>
 *   <li>Estoque: {@code SALDOESTOQUE} (264 negativos — o AjusteGeralStep zera). As tabelas
 *       {@code estoque}/{@code estoquegeral} do PDF vieram vazias.</li>
 * </ul>
 *
 * <p>Tributação pelo regime do portal (contrato §5) — ver {@link HcUtil#temSt}.
 */
public class HardclubProdutoStep extends StepBase {

    @Override public String getNome() { return "ProdutoStep"; }

    @Override
    @SuppressWarnings("unchecked")
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection or = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = 100000",
                   "reset AI produto");

        boolean simples = "SIMPLES".equalsIgnoreCase(ctx.getConfig().getRegimeTributario());
        Map<String, Integer> mapaCst = carregarCst(my, simples ? "B" : "A");

        Map<String, Integer> mapaCategoria = mapa(ctx, HardclubCategoriaStep.CHAVE_MAPA);
        Map<String, Integer> mapaUnidade = mapa(ctx, HardclubUnidadeStep.CHAVE_MAPA);
        Map<String, Integer> mapaFabricante = mapa(ctx, HardclubFabricanteStep.CHAVE_MAPA);
        Map<String, Integer> mapaNcm = mapa(ctx, HardclubNcmStep.CHAVE_MAPA);

        int ins = 0, ign = 0, err = 0, comSt = 0, inativos = 0, aliqLixo = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = or.createStatement();
            HardclubVariante v = HcUtil.variante(ctx, or);
            // CAT e' o nivel que o CategoriaStep nomeou (grupo ou subgrupo) — as duas
            // geracoes nomeiam um so'. REFERENCIA nao existe na geracao nova: pedi-la
            // derrubaria o SELECT inteiro, e com ele o cadastro de produtos.
            rs = st.executeQuery("SELECT DEL, TRIM(COD_PRODUTO) AS COD, TRIM(COD_BARRA) AS BARRA, "
                + "DES_PRODUTO, DES_FABRICANTE, TRIM(" + v.colunaCategoria() + ") AS CAT, "
                + "TRIM(COD_UNIDADE) AS UNIDADE, CLFISCAL, PESO, MARGEM, CUSTO, COMPRA, "
                + "MEDCUSTO, PRECO01, PRECO02, PRECO03, IPI, ICMS, SALDOESTOQUE, ESTOQUEMINIMO, "
                + "ESTOQUEMAXIMO, COMISSAO, TOTFISCAL, CFOP, REGMS, " + v.exprReferencia()
                + ", ORIGEM, ALIQ_PIS, ALIQ_COFINS FROM " + v.schema() + ".cadprod "
                + "ORDER BY COD_PRODUTO");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.produto(codigo, codigo_barras, referencia, nome, "
                + "preco_venda, preco_venda2, preco_venda3, preco_compra, preco_custo, "
                + "custo_medio, margem_lucro, comissao, estoque, estoque_minimo, estoque_max, "
                + "peso_liquido, peso_bruto, trib_icmsaliqsaida, trib_ipialiqsaida, "
                + "trib_pisaliqsaida, trib_cofinsaliqsaida, trib_genero, rms_med, "
                + "origem_produto, ativo, id_categoria, id_subcategoria, id_unidade, "
                + "id_fabricante, id_ncm, id_cst, id_cfop, id_empresa) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,1,?,?,?,?,?, "
                + ID_EMPRESA + ")");

            while (rs.next()) {
                String cod = HcUtil.txt(rs.getString("COD"));
                String barra = HcUtil.txt(rs.getString("BARRA"));
                String nome = HcUtil.txt(rs.getString("DES_PRODUTO"));
                if (nome.isEmpty() || cod.length() <= 1) { ign++; continue; }

                boolean st_ = HcUtil.temSt(rs.getString("TOTFISCAL"), rs.getString("CFOP"));
                if (st_) comSt++;
                Integer idCst = mapaCst.get(HcUtil.codigoTributario(simples, st_));
                boolean ativo = !"S".equalsIgnoreCase(HcUtil.txt(rs.getString("DEL")));
                if (!ativo) inativos++;
                String ncm = HcUtil.ncm(rs.getString("CLFISCAL"));
                double icms = numBR(rs, "ICMS");
                if (HcUtil.aliquota(icms) != icms) aliqLixo++;
                double custo = numBR(rs, "CUSTO");
                double compra = numBR(rs, "COMPRA");
                double peso = numBR(rs, "PESO");
                try {
                    pst.setString(1,  fit(cod, 50));
                    pst.setString(2,  fit(barra, 15));
                    pst.setString(3,  fit(HcUtil.txt(rs.getString("REFERENCIA")), 50));
                    pst.setString(4,  fit(nome, 250));
                    pst.setDouble(5,  numBR(rs, "PRECO01"));
                    pst.setDouble(6,  numBR(rs, "PRECO02"));
                    pst.setDouble(7,  numBR(rs, "PRECO03"));
                    pst.setDouble(8,  compra > 0 ? compra : custo);
                    pst.setDouble(9,  custo);
                    pst.setDouble(10, numBR(rs, "MEDCUSTO"));
                    pst.setDouble(11, numBR(rs, "MARGEM"));
                    pst.setDouble(12, numBR(rs, "COMISSAO"));
                    pst.setDouble(13, numBR(rs, "SALDOESTOQUE"));
                    pst.setDouble(14, numBR(rs, "ESTOQUEMINIMO"));
                    pst.setDouble(15, numBR(rs, "ESTOQUEMAXIMO"));
                    pst.setDouble(16, peso);
                    pst.setDouble(17, peso);
                    pst.setDouble(18, HcUtil.aliquota(icms));
                    pst.setDouble(19, HcUtil.aliquota(numBR(rs, "IPI")));
                    pst.setDouble(20, HcUtil.aliquota(numBR(rs, "ALIQ_PIS")));
                    pst.setDouble(21, HcUtil.aliquota(numBR(rs, "ALIQ_COFINS")));
                    pst.setString(22, ncm.isEmpty() ? "" : ncm.substring(0, 2));
                    pst.setString(23, fit(HcUtil.txt(rs.getString("REGMS")), 20));
                    pst.setString(24, HcUtil.origem(rs.getString("ORIGEM")));
                    pst.setString(25, ativo ? "1" : "0");
                    setIdOuNulo(pst, 26, mapaCategoria, HcUtil.txt(rs.getString("CAT")));
                    setIdOuNulo(pst, 27, mapaUnidade, HcUtil.txt(rs.getString("UNIDADE")).toUpperCase());
                    setIdOuNulo(pst, 28, mapaFabricante,
                        HcUtil.normalizar(HcUtil.fabricante(rs.getString("DES_FABRICANTE"))));
                    setIdOuNulo(pst, 29, mapaNcm, ncm);
                    if (idCst == null) pst.setNull(30, java.sql.Types.INTEGER);
                    else pst.setInt(30, idCst.intValue());
                    pst.setInt(31, HcUtil.cfop(st_));
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[HardclubProdutoStep] cod=" + cod + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto " + cod + " (" + nome + ") -> "
                        + e.getMessage());
                    err++;
                }
                if ((ins + err) % 2000 == 0) {
                    try { my.commit(); } catch (SQLException ignored) { }
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo cadprod: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[HardclubProdutoStep] regime=" + (simples ? "SIMPLES" : "NORMAL") + " | "
            + ins + " produtos (" + comSt + " com ST, " + inativos + " inativos/DEL=S) | "
            + ign + " ignorados | " + aliqLixo + " com aliquota ICMS > 100 zerada");
        if (mapaCst.isEmpty()) {
            guardarAmostraErro(ctx, "tabela cst " + (simples ? "B" : "A")
                + " vazia no destino: produtos sem id_cst.");
        }
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    private static Map<String, Integer> mapa(MigracaoContext ctx, String chave) {
        @SuppressWarnings("unchecked")
        Map<String, Integer> m = (Map<String, Integer>) ctx.get(chave);
        return m != null ? m : new HashMap<String, Integer>();
    }

    /** FK que a origem não resolveu fica NULL — nunca um id inventado. */
    private static void setIdOuNulo(PreparedStatement pst, int pos, Map<String, Integer> mapa,
                                    String chave) throws SQLException {
        Integer id = chave == null ? null : mapa.get(chave);
        if (id == null) pst.setNull(pos, java.sql.Types.INTEGER);
        else pst.setInt(pos, id.intValue());
    }

    /** De-para da tabela de CST do LC por código tributário — nunca por id. */
    private Map<String, Integer> carregarCst(Connection my, String tabela) {
        Map<String, Integer> mapa = new HashMap<String, Integer>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, codigotributario, tabela FROM lc_sistemas.cst ORDER BY id");
            while (rs.next()) {
                if (!tabela.equalsIgnoreCase(HcUtil.txt(rs.getString("tabela")))) continue;
                String codigo = HcUtil.txt(rs.getString("codigotributario"));
                if (!codigo.isEmpty() && !mapa.containsKey(codigo)) {
                    mapa.put(codigo, Integer.valueOf(rs.getInt("id")));
                }
            }
        } catch (SQLException e) {
            LOG.warning("[HardclubProdutoStep] lendo cst: " + e.getMessage());
        } finally { close(rs); close(st); }
        return mapa;
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto", "rollback produto");
    }
}

package br.com.lcsistemas.syspdv.shoficina.step;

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
 * SHOFICINA ({@code ITENS}) &rarr; {@code lc_sistemas.produto}.
 *
 * <h3>⚠ O catálogo desta base de referência está vazio de preço</h3>
 *
 * <p>Medido nos <b>193</b> itens: {@code VENDA}, {@code PRECO_1} e {@code PRECO_2} são
 * <b>zero em todos os 193</b> — só {@code CUSTO} tem valor (R$ 1,69 a R$ 1.800,00). E
 * {@code GRUPO}, {@code SUBGRUPO}, {@code FABRICANTE}, {@code LOCAL} e {@code CEST} estão
 * vazios em 100%.
 *
 * <p>Procuramos preço noutro lugar e não há de onde tirar: {@code ITENS_NOTA.PRECO} tem
 * valores, mas sua chave {@code COD_ITEM} é <b>zero em 4.460 das 4.476 linhas</b>, e o
 * {@code OS_PECAS.COD_PECA} é zero nas 677. Dos 193 itens, <b>9</b> aparecem em alguma nota.
 *
 * <p>Ou seja: o produto migra como a origem o tem — com preço de venda R$ 0,00. É uma
 * oficina que fatura serviço por ordem de serviço, não um varejo. <b>O step avisa no log
 * do portal</b>, porque é o tipo de coisa que o operador precisa falar com a revenda antes
 * de entregar, e não descobrir depois.
 *
 * <h3>O que esta origem tem de bom</h3>
 *
 * <p>{@code NC_MERCOSUL} está preenchido nos 193 com 8 dígitos, e {@code C_CST}/{@code
 * C_CST_O} trazem a tributação — ver {@link ShoficinaTributacao}, que corrige o de-para que
 * deixava 180 dos 193 sem CST.
 *
 * <h3>Código de barras</h3>
 *
 * <p>{@code GTIN} quando existe (140 itens), senão {@code NUMERO} (193). O script zera o
 * código de barras quando ele saiu igual ao {@code CODIGO} do produto — são <b>6 itens</b>
 * em que o {@code NUMERO} é o próprio código interno, e não um EAN. Mantido.
 */
public class ShoficinaProdutoStep extends StepBase {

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
        Map<String, Integer> mapaCstA = carregarCst(my, "A");
        Map<String, Integer> mapaCstB = carregarCst(my, "B");

        Map<String, Integer> mapaCategoria =
            (Map<String, Integer>) ctx.get(ShoficinaCategoriaStep.CHAVE_MAPA);
        Map<String, Integer> mapaSubcategoria =
            (Map<String, Integer>) ctx.get(ShoficinaSubcategoriaStep.CHAVE_MAPA);
        Map<String, Integer> mapaFabricante =
            (Map<String, Integer>) ctx.get(ShoficinaFabricanteStep.CHAVE_MAPA);
        Map<String, Integer> mapaUnidade =
            (Map<String, Integer>) ctx.get(ShoficinaUnidadeStep.CHAVE_MAPA);
        Map<String, Integer> mapaNcm =
            (Map<String, Integer>) ctx.get(ShoficinaNcmStep.CHAVE_MAPA);
        Map<String, Integer> mapaCest =
            (Map<String, Integer>) ctx.get(ShoficinaCestStep.CHAVE_MAPA);

        int ins = 0, ign = 0, err = 0, semCst = 0, semPreco = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = or.createStatement();
            rs = st.executeQuery(
                "SELECT codigo, numero, nome, nomecurto, grupo, subgrupo, fabricante, "
                + "unidade, nc_mercosul, cest, c_cst, c_cst_o, c_icms, c_ipi, "
                + "estoque_min, estoque_ideal, estoque_disp, custo, venda, preco_1, "
                + "preco_2, gtin, local, ultima_compra, peso_liquido, peso_bruto, "
                + "desconto_max "
                + "FROM " + ShUtil.ORIGEM + ".itens ORDER BY codigo");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.produto(codigo, codigo_barras, nome, descricao, "
                + "local, preco_custo, preco_venda, preco_venda2, preco_venda3, "
                + "estoque, estoque_minimo, estoque_max, trib_icmsaliqsaida, "
                + "trib_ipialiqsaida, desconto_max, peso_liquido, peso_bruto, trib_genero, "
                + "origem_produto, datahora_cadastro, ativo, id_categoria, id_subcategoria, "
                + "id_fabricante, id_unidade, id_ncm, id_cest, id_cst, id_cfop, id_empresa) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?, "
                + ID_EMPRESA + ")");

            while (rs.next()) {
                String nome = ShUtil.txt(rs.getString("nome"));
                if (nome.isEmpty()) { ign++; continue; }

                int cod = rs.getInt("codigo");
                String cCst = ShUtil.txt(rs.getString("c_cst"));
                Integer idCst = ShoficinaTributacao.resolverCst(simples, cCst,
                                                                mapaCstA, mapaCstB);
                if (idCst == null) semCst++;

                double venda = numBR(rs, "venda");
                if (venda == 0) semPreco++;

                String nbm = ShUtil.txt(rs.getString("nc_mercosul"));
                String cest = ShUtil.txt(rs.getString("cest"));

                // Código de barras: o GTIN quando existe; senão o NUMERO. Quando o NUMERO é
                // o próprio código interno (6 itens medidos), não é EAN — fica vazio.
                String gtin = ShUtil.txt(rs.getString("gtin"));
                String barras = gtin.isEmpty() ? ShUtil.txt(rs.getString("numero")) : gtin;
                if (barras.equals(String.valueOf(cod))) barras = "";

                try {
                    pst.setString(1,  fit(String.valueOf(cod), 50));
                    pst.setString(2,  fit(barras, 15));
                    pst.setString(3,  fit(nome, 250));
                    pst.setString(4,  fit(ShUtil.txt(rs.getString("nomecurto")), 250));
                    pst.setString(5,  fit(ShUtil.txt(rs.getString("local")), 80));
                    pst.setDouble(6,  numBR(rs, "custo"));
                    pst.setDouble(7,  venda);
                    pst.setDouble(8,  numBR(rs, "preco_1"));
                    pst.setDouble(9,  numBR(rs, "preco_2"));
                    pst.setDouble(10, numBR(rs, "estoque_disp"));
                    pst.setDouble(11, numBR(rs, "estoque_min"));
                    pst.setDouble(12, numBR(rs, "estoque_ideal"));
                    pst.setDouble(13, numBR(rs, "c_icms"));
                    pst.setDouble(14, numBR(rs, "c_ipi"));
                    pst.setDouble(15, numBR(rs, "desconto_max"));
                    pst.setDouble(16, numBR(rs, "peso_liquido"));
                    pst.setDouble(17, numBR(rs, "peso_bruto"));
                    // trib_genero é o capítulo do NCM — os dois primeiros dígitos.
                    pst.setString(18, fit(nbm.length() >= 2 ? nbm.substring(0, 2) : "", 3));
                    pst.setString(19, ShoficinaTributacao.origem(rs.getString("c_cst_o")));
                    pst.setString(20, ShUtil.data(rs, "ultima_compra"));
                    pst.setString(21, "1");
                    setIdOuNulo(pst, 22, mapaCategoria,    chave(rs.getString("grupo")));
                    setIdOuNulo(pst, 23, mapaSubcategoria, chave(rs.getString("subgrupo")));
                    setIdOuNulo(pst, 24, mapaFabricante,   chave(rs.getString("fabricante")));
                    setIdOuNulo(pst, 25, mapaUnidade,      chave(rs.getString("unidade")));
                    setIdOuNulo(pst, 26, mapaNcm,          nbm);
                    setIdOuNulo(pst, 27, mapaCest,         cest);
                    if (idCst == null) pst.setNull(28, java.sql.Types.INTEGER);
                    else pst.setInt(28, idCst.intValue());
                    pst.setInt(29, ShoficinaTributacao.resolverCfop(cCst));
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[ShoficinaProdutoStep] codigo=" + cod + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto " + cod + " (" + nome + ") -> "
                        + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo itens: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[ShoficinaProdutoStep] regime=" + (simples ? "SIMPLES" : "NORMAL")
            + " | " + ins + " produtos | sem CST: " + semCst
            + " | sem preco de venda: " + semPreco);

        // O operador precisa VER isto no log do portal, não descobrir na entrega.
        if (semPreco > 0) {
            // Mensagem em ASCII puro de proposito: ela vai para o log do portal, e este
            // projeto ja perdeu caractere em log mais de uma vez (ver SISCOMERCIO).
            guardarAmostraErro(ctx, "ATENCAO: " + semPreco + " de " + (ins + err)
                + " produto(s) entraram com preco de venda ZERO. E o que a origem tem;"
                + " confira com a revenda antes de entregar o catalogo.");
        }
        if (semCst > 0) {
            guardarAmostraErro(ctx, semCst + " produto(s) sem CST: o codigo derivado de"
                + " C_CST nao existe na tabela " + (simples ? "B (CSOSN)" : "A (CST)")
                + " do LC.");
        }
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** A chave dos mapas de lookup é o texto em maiúsculas — ver {@code ShoficinaLookupStep}. */
    private static String chave(String v) {
        String s = ShUtil.txt(v);
        return s.isEmpty() ? null : s.toUpperCase();
    }

    /** FK que a origem não resolveu fica NULL — nunca um id inventado. */
    private static void setIdOuNulo(PreparedStatement pst, int pos,
                                    Map<String, Integer> mapa, String chave)
            throws SQLException {
        Integer id = (mapa == null || chave == null) ? null : mapa.get(chave);
        if (id == null) pst.setNull(pos, java.sql.Types.INTEGER);
        else pst.setInt(pos, id.intValue());
    }

    /** O de-para da tabela de CST do LC, por código — nunca por id. */
    private Map<String, Integer> carregarCst(Connection my, String tabela) {
        Map<String, Integer> mapa = new HashMap<String, Integer>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, codigotributario, tabela FROM lc_sistemas.cst");
            while (rs.next()) {
                if (!tabela.equalsIgnoreCase(ShUtil.txt(rs.getString("tabela")))) continue;
                String codigo = ShUtil.txt(rs.getString("codigotributario"));
                if (!codigo.isEmpty() && !mapa.containsKey(codigo)) {
                    mapa.put(codigo, Integer.valueOf(rs.getInt("id")));
                }
            }
        } catch (SQLException e) {
            LOG.warning("[ShoficinaProdutoStep] lendo cst: " + e.getMessage());
        } finally { close(rs); close(st); }
        return mapa;
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto", "rollback produto");
    }
}

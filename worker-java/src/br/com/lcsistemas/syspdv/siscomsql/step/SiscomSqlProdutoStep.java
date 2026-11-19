package br.com.lcsistemas.syspdv.siscomsql.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.siscomsql.SiscomSqlTributacao;
import br.com.lcsistemas.syspdv.siscomsql.SiscomSqlUtil;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Types;
import java.util.Map;

/**
 * SISCOM SQL Server ({@code ESTO01}) &rarr; {@code lc_sistemas.produto}. 8.211 produtos na base
 * medida em 19/11/2026 (loja de peças de moto).
 *
 * <h3>Os quatro "preços" são quatro faixas de margem sobre o mesmo custo</h3>
 *
 * A origem calcula tudo a partir do {@code C_FINAL}, cada faixa com a sua margem:
 * <pre>
 *   C_INICIAL 13,50 → C_FINAL 17,55   (custo + 30%)
 *   VENDA         35,10 = C_FINAL × 2,00   ← MARGEM4 = 100%
 *   PRECO_MINIMO  43,88 = C_FINAL × 2,50   ← MARGEM3 = 150%
 *   PRECO2        52,65 = C_FINAL × 3,00   ← MARGEM2 = 200%
 *   VENDAV        61,42 = C_FINAL × 3,50   ← MARGEM1 = 250%
 * </pre>
 * A ordem {@code VENDA < PRECO_MINIMO < PRECO2 < VENDAV} vale em <b>7.568 dos ~7.900</b>
 * produtos com os quatro preenchidos. <b>Os nomes mentem</b>: {@code PRECO_MINIMO} não é o
 * menor e {@code PRECO2} não é o preço 2.
 *
 * <p><b>Decidido com o Ruan em 19/11/2026:</b> o preço de balcão é o mais caro e as faixas de
 * atacado descem a partir dele, que é como o LC trata preço 2 e 3 —
 * {@code preco_venda = VENDAV}, {@code preco_venda2 = PRECO2},
 * {@code preco_venda3 = PRECO_MINIMO}. A faixa {@code VENDA} (a mais barata) fica de fora.
 *
 * <h3>O que o cliente pediu, e por que é constante</h3>
 *
 * A origem <b>não tem</b> quantidade mínima de atacado nem unidade de atacado — foi medido,
 * não suposto. O cliente então definiu: {@code qtd_minimapv2} e {@code qtd_minimapv3} = <b>1</b>,
 * {@code id_unidadeatacado2} e {@code id_unidadeatacado3} = <b>UN</b>. E a <b>MARCA vai para
 * dois lugares</b>, {@code referencia} e {@code fabricante}, porque no sistema dele marca e
 * fabricante são a mesma coisa. A {@code REFERENCIA} da origem é descartada de propósito: ela
 * é só o código com zeros à esquerda ({@code 00007936} para o produto 7936), não serve de nada.
 *
 * <h3>O resto, medido</h3>
 * <ul>
 *   <li><b>custo:</b> {@code CUSTO} é <b>zero nos 8.211</b>. Quem vale é {@code C_FINAL}
 *       (custo com encargos, 8.211 preenchidos) e {@code C_INICIAL} (7.854).</li>
 *   <li><b>local:</b> {@code LOCALIZACAO} em 4.042 dos 8.211 — o cliente marcou como
 *       obrigatório, e é prateleira de verdade ("GG-62", "PAINEL").</li>
 *   <li><b>fornecedor:</b> {@code FORNECEDOR} preenchido nos 8.211, apontando
 *       {@code INT003.CODIGO}. Também marcado como obrigatório pelo cliente.</li>
 *   <li><b>estoque:</b> 5.807 produtos zerados, nenhum negativo, soma 11.837.</li>
 *   <li><b>código:</b> {@code CODIGO} é {@code decimal} na origem e chega como 7936.0 —
 *       daí o {@link SiscomSqlUtil#inteiro}.</li>
 * </ul>
 */
public class SiscomSqlProdutoStep extends StepBase {

    /** A origem não tem faixa por quantidade: o cliente definiu 1 para as duas. */
    static final double QTD_MINIMA_ATACADO = 1.0;
    /** A origem não tem unidade de atacado: o cliente definiu UN para as duas. */
    static final String UNIDADE_ATACADO = "UN";

    @Override public String getNome() { return "ProdutoStep"; }

    @Override
    @SuppressWarnings("unchecked")
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = 100000", "reset AI produto");

        Map<String, Integer> mapaUnid = (Map<String, Integer>) ctx.get(SiscomSqlUtil.MAPA_UNIDADE);
        Map<String, Integer> mapaCat  = (Map<String, Integer>) ctx.get(SiscomSqlUtil.MAPA_CATEGORIA);
        Map<String, Integer> mapaFab  = (Map<String, Integer>) ctx.get(SiscomSqlUtil.MAPA_FABRICANTE);
        Map<String, Integer> mapaNcm  = (Map<String, Integer>) ctx.get(SiscomSqlUtil.MAPA_NCM);
        Map<String, Integer> mapaCest = (Map<String, Integer>) ctx.get(SiscomSqlUtil.MAPA_CEST);
        Map<Integer, Integer> mapaForn =
            (Map<Integer, Integer>) ctx.get(SiscomSqlUtil.MAPA_FORNECEDOR);

        SiscomSqlTributacao trib = SiscomSqlTributacao.carregar(my, ctx);
        Integer idUnidAtacado = mapaUnid != null ? mapaUnid.get(UNIDADE_ATACADO) : null;

        int ins = 0, ign = 0, err = 0, semLocal = 0, semFornecedor = 0, st = 0;

        PreparedStatement pst = null;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.produto(codigo, codigo_barras, trib_genero, nome, "
                + "preco_compra, preco_custo, custo_medio, preco_venda, preco_venda2, "
                + "preco_venda3, qtd_minimapv2, qtd_minimapv3, id_unidadeatacado2, "
                + "id_unidadeatacado3, ativo, datahora_cadastro, pode_balanca, pode_fracionado, "
                + "local, referencia, id_unidade, id_cst, id_cfop, trib_icmsaliqsaida, "
                + "id_ncm, id_cest, id_fabricante, id_categoria, id_fornecedor, estoque, "
                + "observacoes, id_empresa) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,'1',?,'N','N',?,?,?,?,?,?,?,?,?,?,?,?,?,1)");

            for (Map<String, Object> r : SiscomSqlUtil.banco(ctx).ler(SiscomSqlUtil.T_PRODUTO)) {
                int    codigo = SiscomSqlUtil.inteiro(r, "CODIGO");
                String nome   = SiscomSqlUtil.txt(r, "ITEM");
                if (nome.isEmpty() || codigo <= 0) { ign++; continue; }

                String marca = SiscomSqlUtil.upper(r, "MARCA");
                String local = SiscomSqlUtil.txt(r, "LOCALIZACAO");
                if (local.isEmpty()) semLocal++;

                int codForn = SiscomSqlUtil.inteiro(r, "FORNECEDOR");
                Integer idForn = mapaForn != null ? mapaForn.get(Integer.valueOf(codForn)) : null;
                if (idForn == null) semFornecedor++;

                String ncm = SiscomSqlUtil.digitos(SiscomSqlUtil.txt(r, "NCM"));
                Integer idNcm = (mapaNcm != null && ncm.length() == 8) ? mapaNcm.get(ncm) : null;

                String cest = SiscomSqlUtil.cestNormalizado(SiscomSqlUtil.txt(r, "CEST"));
                Integer idCest = (mapaCest != null && !cest.isEmpty()) ? mapaCest.get(cest) : null;

                Integer idUnid = mapaUnid != null
                    ? mapaUnid.get(SiscomSqlUtil.upper(r, "UNIDADE")) : null;
                Integer idCat = mapaCat != null ? mapaCat.get(grupoDe(r)) : null;
                Integer idFab = (mapaFab != null && !marca.isEmpty()) ? mapaFab.get(marca) : null;

                SiscomSqlTributacao.Resultado t =
                    trib.resolver(SiscomSqlUtil.txt(r, "CST_ICMS"));
                if (t.idCfop == SiscomSqlTributacao.CFOP_ST) st++;

                String cadastro = SiscomSqlUtil.data(r, "DATA_CADASTRO");

                try {
                    int p = 1;
                    pst.setString(p++, fit(String.valueOf(codigo), 50));
                    pst.setString(p++, fit(SiscomSqlUtil.txt(r, "COD_BARRA"), 15));
                    pst.setString(p++, fit(ncm.length() >= 2 ? ncm.substring(0, 2) : "", 3));
                    pst.setString(p++, fit(nome, 250));
                    pst.setDouble(p++, SiscomSqlUtil.num(r, "C_INICIAL"));   // preco_compra
                    pst.setDouble(p++, SiscomSqlUtil.num(r, "C_FINAL"));     // preco_custo
                    pst.setDouble(p++, SiscomSqlUtil.num(r, "C_FINAL"));     // custo_medio
                    pst.setDouble(p++, SiscomSqlUtil.num(r, "VENDAV"));        // preço 1
                    pst.setDouble(p++, SiscomSqlUtil.num(r, "PRECO2"));        // preço 2
                    pst.setDouble(p++, SiscomSqlUtil.num(r, "PRECO_MINIMO"));  // preço 3
                    pst.setDouble(p++, QTD_MINIMA_ATACADO);
                    pst.setDouble(p++, QTD_MINIMA_ATACADO);
                    setIntOuNulo(pst, p++, idUnidAtacado);
                    setIntOuNulo(pst, p++, idUnidAtacado);
                    if (cadastro.isEmpty()) pst.setNull(p++, Types.VARCHAR);
                    else pst.setString(p++, cadastro + " 00:00:00");
                    pst.setString(p++, fit(local, 80));
                    pst.setString(p++, fit(marca, 50));        // a MARCA na referência
                    setIntOuNulo(pst, p++, idUnid);
                    setIntOuNulo(pst, p++, t.idCst);
                    pst.setInt(p++, t.idCfop);
                    pst.setDouble(p++, SiscomSqlUtil.num(r, "ALIQ_ICMS"));
                    setIntOuNulo(pst, p++, idNcm);
                    setIntOuNulo(pst, p++, idCest);
                    setIntOuNulo(pst, p++, idFab);
                    setIntOuNulo(pst, p++, idCat);
                    setIntOuNulo(pst, p++, idForn);
                    pst.setDouble(p++, SiscomSqlUtil.num(r, "ESTOQUE"));
                    pst.setString(p, SiscomSqlUtil.txt(r, "OBS"));
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[" + getNome() + "] produto=" + codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto cod=" + codigo + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err + ign) % 500 == 0) {
                    try { my.commit(); } catch (SQLException ignored) { /* segue */ }
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro gravando produto: " + e.getMessage(), e);
        } finally { close(pst); }

        LOG.info("[" + getNome() + "] " + st + " produto(s) em substituicao tributaria; "
            + semLocal + " sem localizacao na origem; " + semFornecedor + " sem fornecedor casado.");
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** Mesma regra do {@link SiscomSqlCategoriaStep}: o código numérico vira "GRUPO 22". */
    static String grupoDe(Map<String, Object> r) {
        int g = SiscomSqlUtil.inteiro(r, "GRUPO");
        return g > 0 ? "GRUPO " + g : "";
    }

    private static void setIntOuNulo(PreparedStatement pst, int pos, Integer v) throws SQLException {
        if (v != null) pst.setInt(pos, v.intValue()); else pst.setNull(pos, Types.INTEGER);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto",
            "rollback SiscomSqlProdutoStep");
    }
}

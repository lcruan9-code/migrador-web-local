package br.com.lcsistemas.syspdv.smallstart.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * SMALL START ESTOQUE → lc_sistemas.produto
 *
 * <p><b>Mapeamento do script</b> (bloco PRODUTO de {@code 2 - SCRIPT.txt}):
 * <pre>
 * codigo               ← CODIGO
 * trib_genero          ← substr(CF, 1, 2)
 * codigo_barras        ← CODEBAR.EAN (join por CODIGO)
 * nome                 ← DESCRICAO      (atenção: invertido em relação ao nome das colunas)
 * descricao            ← NOME
 * preco_venda          ← PRECO          preco_custo ← CUSTOCOMPR   custo_medio ← CUSTOMEDIO
 * estoque              ← QTD_ATUAL      estoque_minimo ← QTD_MINIM  peso_bruto ← PESO
 * local, comissao      ← LOCAL, COMISSAO
 * preco_promocao       ← ONPROMO null/0 ? OFFPROMO : ONPROMO
 * trib_pissaida        ← CST_PIS_COFINS_SAIDA (mesma coluna serve PIS e COFINS)
 * trib_pisaliqsaida    ← ALIQ_PIS_SAIDA       trib_cofinsaliqsaida ← ALIQ_COFINS_SAIDA
 * referencia           ← REFERENCIA ('SEM GTIN' vira vazio)
 * </pre>
 *
 * <p><b>Tributação por regime</b> (regra fixa da casa, e é o que o script faz em dois UPDATEs):
 * regime NORMAL usa {@code cst.tabela='A'} casando {@code ESTOQUE.CST}; regime SIMPLES usa
 * {@code tabela='B'} casando {@code ESTOQUE.CSOSN} (vazio/nulo → '102'). O CFOP sai do CST:
 * {@code id_cst 9 ou 22 → 355, senão 289}.
 *
 * <p>FKs de categoria/unidade/ncm/cest/fornecedor são resolvidas pelos mapas carregados do
 * destino — é o equivalente em Java dos {@code ALTER}+{@code UPDATE … JOIN} do script.
 */
public class SmallstartProdutoStep extends SmallstartStepBase {

    /** CFOP por CST, conforme o CASE do script. */
    private static final int CFOP_ST = 355;      // id_cst 9 ou 22
    private static final int CFOP_PADRAO = 289;

    @Override public String getNome() { return "ProdutoStep"; }

    @Override
    @SuppressWarnings("unchecked")
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();
        boolean simples = !"NORMAL".equalsIgnoreCase(ctx.getConfig().getRegimeTributario());

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = 100000", "reset AI produto");

        // Mapas do destino (o que o script resolve com UPDATE ... JOIN)
        Map<String, Integer> mapaUnid = new HashMap<String, Integer>();
        Map<String, Integer> mapaNcm  = new HashMap<String, Integer>();
        Map<String, Integer> mapaCest = new HashMap<String, Integer>();
        Map<String, Integer> mapaCst  = new HashMap<String, Integer>();
        try {
            loadStrInt(my, "SELECT descricao, id FROM lc_sistemas.unidade", mapaUnid, true);
            loadStrInt(my, "SELECT codigo, id FROM lc_sistemas.ncm", mapaNcm, false);
            loadStrInt(my, "SELECT cest, id FROM lc_sistemas.cest", mapaCest, false);
            loadStrInt(my, "SELECT codigotributario, id FROM lc_sistemas.cst WHERE tabela = '"
                + (simples ? "B" : "A") + "'", mapaCst, false);
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro carregando mapas do destino: " + e.getMessage(), e);
        }
        Map<String, Integer> mapaCateg = (Map<String, Integer>) ctx.get("mapaCategoriaSmallstart");
        Map<String, Integer> mapaForn  = (Map<String, Integer>) ctx.get("mapaFornecedorSmallstart");
        if (mapaCateg == null) mapaCateg = new HashMap<String, Integer>();
        if (mapaForn == null)  mapaForn  = new HashMap<String, Integer>();

        Map<String, String> barras = codigosDeBarras(fb);

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT CODIGO, REFERENCIA, DESCRICAO, NOME, PRECO, CUSTOCOMPR, CUSTOMEDIO, "
                + "QTD_ATUAL, QTD_MINIM, PESO, LOCAL, COMISSAO, ONPROMO, OFFPROMO, "
                + "CST_PIS_COFINS_SAIDA, ALIQ_PIS_SAIDA, ALIQ_COFINS_SAIDA, "
                + "CF, CEST, CST, CSOSN, MEDIDA, FORNECEDOR "
                + "FROM ESTOQUE WHERE CHAR_LENGTH(TRIM(DESCRICAO)) >= 1");

            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.produto("
                + "codigo, trib_genero, codigo_barras, nome, descricao, preco_venda, preco_custo, "
                + "custo_medio, estoque, estoque_minimo, peso_bruto, local, comissao, preco_promocao, "
                + "trib_pissaida, trib_cofinssaida, trib_pisaliqsaida, trib_cofinsaliqsaida, "
                + "id_fornecedor, id_unidade, id_ncm, id_cest, id_cst, id_cfop, referencia, "
                + "id_categoria, id_empresa) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?," + ID_EMPRESA + ")");

            while (rs.next()) {
                String codigo = sCol(rs, "CODIGO");
                String descricaoOrigem = sCol(rs, "DESCRICAO");   // vira NOME no LC
                if (descricaoOrigem.isEmpty()) { ign++; continue; }

                String referencia = sCol(rs, "REFERENCIA");
                if ("SEM GTIN".equalsIgnoreCase(referencia)) referencia = "";
                String cf = digits(sCol(rs, "CF"));
                String cest = digits(sCol(rs, "CEST"));
                String pisCofins = sCol(rs, "CST_PIS_COFINS_SAIDA");

                // CST pelo regime (script: tabela A com CST, tabela B com CSOSN default 102)
                String chaveCst = simples ? sCol(rs, "CSOSN") : sCol(rs, "CST");
                if (simples && chaveCst.isEmpty()) chaveCst = "102";
                Integer idCst = mapaCst.get(chaveCst);
                Integer idCfop = (idCst == null) ? null
                    : Integer.valueOf((idCst.intValue() == 9 || idCst.intValue() == 22) ? CFOP_ST : CFOP_PADRAO);

                double onPromo = dCol(rs, "ONPROMO");
                double promocao = (onPromo <= 0) ? dCol(rs, "OFFPROMO") : onPromo;

                try {
                    pst.setString(1, fit(codigo, 20));
                    pst.setString(2, fit(cf.length() >= 2 ? cf.substring(0, 2) : "", 2));
                    pst.setString(3, fit(s(barras.get(codigo)), 30));
                    pst.setString(4, fit(descricaoOrigem.toUpperCase(), 80));
                    pst.setString(5, fit(sCol(rs, "NOME").toUpperCase(), 255));
                    pst.setDouble(6, dCol(rs, "PRECO"));
                    pst.setDouble(7, dCol(rs, "CUSTOCOMPR"));
                    pst.setDouble(8, dCol(rs, "CUSTOMEDIO"));
                    pst.setDouble(9, dCol(rs, "QTD_ATUAL"));
                    pst.setDouble(10, dCol(rs, "QTD_MINIM"));
                    pst.setDouble(11, dCol(rs, "PESO"));
                    pst.setString(12, fit(sCol(rs, "LOCAL"), 20));
                    pst.setDouble(13, dCol(rs, "COMISSAO"));
                    pst.setDouble(14, promocao);
                    pst.setString(15, fit(pisCofins, 2));
                    pst.setString(16, fit(pisCofins, 2));
                    pst.setDouble(17, dCol(rs, "ALIQ_PIS_SAIDA"));
                    pst.setDouble(18, dCol(rs, "ALIQ_COFINS_SAIDA"));
                    setIntOrNull(pst, 19, mapaForn.get(sCol(rs, "FORNECEDOR").toUpperCase()));
                    setIntOrNull(pst, 20, mapaUnid.get(sCol(rs, "MEDIDA").toUpperCase()));
                    setIntOrNull(pst, 21, mapaNcm.get(cf));
                    setIntOrNull(pst, 22, mapaCest.get(cest));
                    setIntOrNull(pst, 23, idCst);
                    setIntOrNull(pst, 24, idCfop);
                    pst.setString(25, fit(referencia, 30));
                    setIntOrNull(pst, 26, mapaCateg.get(sCol(rs, "NOME").toUpperCase()));
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[SmallstartProdutoStep] codigo=" + codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto codigo=" + codigo + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ignore) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo ESTOQUE: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto", "rollback SmallstartProdutoStep");
    }

    /** CODEBAR: CODIGO → EAN (o script traz por join e grava em ESTOQUE.codigo_barras). */
    private Map<String, String> codigosDeBarras(Connection fb) {
        Map<String, String> out = new HashMap<String, String>();
        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT CODIGO, EAN FROM CODEBAR WHERE CHAR_LENGTH(TRIM(EAN)) >= 1");
            while (rs.next()) {
                String cod = s(rs.getString(1));
                String ean = s(rs.getString(2));
                if (!cod.isEmpty() && !ean.isEmpty() && !out.containsKey(cod)) out.put(cod, ean);
            }
        } catch (SQLException e) {
            // CODEBAR é opcional em algumas bases — produto migra sem barras
            LOG.warning("[SmallstartProdutoStep] CODEBAR indisponível: " + e.getMessage());
        } finally { close(rs); close(st); }
        return out;
    }
}

package br.com.lcsistemas.syspdv.lsinsgestor.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * LSI NS GESTOR ({@code PRODUTO}) → {@code lc_sistemas.produto}.
 *
 * <h3>Tributação</h3>
 *
 * <p>Esta origem <b>não tem CST aproveitável</b>: {@code CST} e {@code CSOSN} são
 * {@code CHAR(4)} idênticos entre si, com o valor {@code '0'} em 34 produtos e NULL em 82,
 * e as tabelas {@code LEI_FISCAL_CST} e {@code CSTICMS_PRODUTO} estão vazias. O
 * {@code substring(csosn, 2, 3)} do script do setor devolve espaço em branco — por isso as
 * migrações feitas à mão entregam produto sem CST e sem CFOP. Aqui o código sai do
 * <b>regime do portal</b>, como manda o contrato: CSOSN 102 no Simples, CST 00 no Normal,
 * CFOP 289 nos dois (não há substituição tributária nesta origem).
 *
 * <p>O CST de PIS e de COFINS existe em tabela própria, mas {@code ID_CSTPIS} e
 * {@code ID_CSTCOFINS} são NULL em 115 dos 116 produtos — o que vier entra, o resto fica
 * para o {@code GrupoTributacaoStep} preencher com o padrão.
 *
 * <h3>Código</h3>
 *
 * <p>{@code CODIGO_BALANCA} é nulo ou zero nos 116 produtos, então não há código de
 * balança para trazer e {@code pode_balanca} sai {@code 'N'}. O código do produto é o
 * {@code CODIGO_INTERNO} (98 preenchidos) e a referência é a {@code REFERENCIA} (116).
 *
 * <h3>Colunas opcionais</h3>
 *
 * <p>{@code DESCRICAO_PDV}, {@code PESO_LIQUIDO} e {@code PESO_BRUTO} são projetadas por
 * {@code probeColumns}: se a base do cliente não tiver alguma, ela vira NULL em vez de
 * derrubar a consulta inteira.
 */
public class NsGestorProdutoStep extends StepBase {

    static final String TABELA = "PRODUTO";

    private static final int CFOP_PADRAO = 289;
    private static final int CFOP_ST     = 355;

    private static final int CATEGORIA_PADRAO    = 1;
    private static final int SUBCATEGORIA_PADRAO = 1;
    private static final int FABRICANTE_PADRAO   = 1;

    /** O status 1 é "Produto Ativo" em {@code STATUS_PRODUTO}. */
    private static final int STATUS_ATIVO = 1;

    private static final String TIPO_MERCADORIA = "PRODUTO";

    /** A origem não tem coluna de origem do produto; 0 é "nacional". */
    private static final String ORIGEM_PADRAO = "0";

    @Override public String getNome() { return "ProdutoStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = 100000",
                   "reset AI produto");

        boolean simples = regimeSimples(ctx);
        String  codigoTributario = NsGestorUtil.codigoTributario(simples);
        boolean st = NsGestorUtil.ehSubstituicao(codigoTributario);

        Integer idCst;
        try {
            idCst = NsGestorUtil.cstsDoRegime(my, simples).get(codigoTributario);
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo lc_sistemas.cst: " + e.getMessage(), e);
        }
        int idCfop = st ? CFOP_ST : CFOP_PADRAO;

        Map<Integer, Integer> mapaCategoria    = mapaInt(ctx, NsGestorCategoriaStep.MAPA);
        Map<Integer, Integer> mapaSubcategoria = mapaInt(ctx, NsGestorSubcategoriaStep.MAPA);
        Map<Integer, Integer> mapaUnidade      = mapaInt(ctx, NsGestorUnidadeStep.MAPA);
        Map<String, Integer>  mapaNcm          = mapaTexto(ctx, NsGestorNcmStep.MAPA);
        Map<String, Integer>  mapaCest         = mapaTexto(ctx, NsGestorCestStep.MAPA);
        Map<String, Integer>  mapaFornecedor   = mapaTexto(ctx, NsGestorFornecedorStep.MAPA);

        Map<Integer, String> cstPis    = codigosDe(fb, "CSTPIS_PRODUTO");
        Map<Integer, String> cstCofins = codigosDe(fb, "CSTCOFINS_PRODUTO");

        Set<String> cols = probeColumns(fb, TABELA);
        String colDescricao = opcional(cols, "DESCRICAO_PDV", "descricao_pdv", "VARCHAR(250)");
        String colPesoLiq   = opcional(cols, "PESO_LIQUIDO", "peso_liquido", "NUMERIC(15,4)");
        String colPesoBru   = opcional(cols, "PESO_BRUTO", "peso_bruto", "NUMERIC(15,4)");

        int ins = 0, ign = 0, err = 0;
        int semNome = 0, semVenda = 0, semFornecedor = 0, inativos = 0, semNcm = 0;

        Statement stFb = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            stFb = fb.createStatement();
            rs = stFb.executeQuery(
                "SELECT ID, NOME, " + colDescricao + ", GTIN, CODIGO_INTERNO, REFERENCIA, "
              + "NCM, CEST, QTD_ESTOQUE, ESTOQUE_MIN, ESTOQUE_MAX, "
              + "VALOR_CUSTO, VALOR_COMPRA, VALOR_VENDA, VALOR_ATACADO, CUSTO_MEDIO, "
              + "TAXA_PIS, TAXA_COFINS, " + colPesoLiq + ", " + colPesoBru + ", "
              + "ID_UNIDADE_PRODUTO, ID_GRUPO_PRODUTO, ID_SUBGRUPO_PRODUTO, ID_FORNECEDOR, "
              + "ID_CSTPIS, ID_CSTCOFINS, ID_STATUS_PRODUTO "
              + "FROM " + TABELA + " ORDER BY ID");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.produto("
              + "tipo_produto, codigo, referencia, codigo_barras, nome, descricao, "
              + "pode_balanca, datahora_cadastro, datahora_alteracao, "
              + "preco_custo, preco_compra, preco_venda, preco_venda2, custo_medio, "
              + "estoque, estoque_minimo, estoque_max, peso_liquido, peso_bruto, "
              + "trib_genero, origem_produto, trib_pisaliqsaida, trib_cofinsaliqsaida, "
              + "trib_pissaida, trib_cofinssaida, "
              + "id_cst, id_cfop, id_ncm, id_cest, id_unidade, id_categoria, "
              + "id_subcategoria, id_fornecedor, id_fabricante, ativo, id_empresa) "
              + "VALUES ('" + TIPO_MERCADORIA + "',?,?,?,?,?,"
              + "?,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP,"
              + "?,?,?,?,?,"
              + "?,?,?,?,?,"
              + "?,'" + ORIGEM_PADRAO + "',?,?,"
              + "?,?,"
              + "?,?,?,?,?,?,"
              + "?,?," + FABRICANTE_PADRAO + ",?," + ID_EMPRESA + ")");

            while (rs.next()) {
                Integer id   = toIntOrNull(rs.getString("ID"));
                String  nome = NsGestorUtil.txt(rs, "NOME").toUpperCase();
                if (id == null || nome.isEmpty()) { semNome++; ign++; continue; }

                Integer status = toIntOrNull(rs.getString("ID_STATUS_PRODUTO"));
                boolean ativo = status == null || status.intValue() == STATUS_ATIVO;
                if (!ativo) inativos++;

                String ncm = NsGestorUtil.soDigitos(NsGestorUtil.txt(rs, "NCM"));
                Integer idNcm = ncm.length() == 8 ? mapaNcm.get(ncm) : null;
                if (idNcm == null) semNcm++;

                String cest = NsGestorUtil.soDigitos(NsGestorUtil.txt(rs, "CEST"));
                Integer idCest = cest.length() == 7 ? mapaCest.get(cest) : null;

                Integer idUnidade = mapaUnidade.get(toIntOrNull(rs.getString("ID_UNIDADE_PRODUTO")));

                Integer grupo = toIntOrNull(rs.getString("ID_GRUPO_PRODUTO"));
                Integer idCategoria = grupo == null ? null : mapaCategoria.get(grupo);
                if (idCategoria == null) idCategoria = Integer.valueOf(CATEGORIA_PADRAO);

                Integer subgrupo = toIntOrNull(rs.getString("ID_SUBGRUPO_PRODUTO"));
                Integer idSubcategoria = subgrupo == null ? null : mapaSubcategoria.get(subgrupo);
                if (idSubcategoria == null) idSubcategoria = Integer.valueOf(SUBCATEGORIA_PADRAO);

                Integer forn = toIntOrNull(rs.getString("ID_FORNECEDOR"));
                Integer idFornecedor = forn == null ? null
                    : mapaFornecedor.get(NsGestorUtil.chaveFornecedor(forn.intValue()));
                if (idFornecedor == null) semFornecedor++;

                double venda = numBR(rs, "VALOR_VENDA");
                if (venda <= 0.0) semVenda++;

                try {
                    int i = 1;
                    pst.setString(i++, fit(NsGestorUtil.txt(rs, "CODIGO_INTERNO"), 50));
                    pst.setString(i++, fit(NsGestorUtil.txt(rs, "REFERENCIA"), 50));
                    pst.setString(i++, fit(NsGestorUtil.codigoBarras(
                        NsGestorUtil.txt(rs, "GTIN")), 15));
                    pst.setString(i++, fit(nome, 250));
                    pst.setString(i++, fit(NsGestorUtil.txt(rs, "descricao_pdv").toUpperCase(), 250));
                    pst.setString(i++, "N");                                   // pode_balanca
                    pst.setDouble(i++, NsGestorUtil.clamp(numBR(rs, "VALOR_CUSTO")));
                    pst.setDouble(i++, NsGestorUtil.clamp(numBR(rs, "VALOR_COMPRA")));
                    pst.setDouble(i++, NsGestorUtil.clamp(venda));
                    pst.setDouble(i++, NsGestorUtil.clamp(numBR(rs, "VALOR_ATACADO")));
                    pst.setDouble(i++, NsGestorUtil.clamp(numBR(rs, "CUSTO_MEDIO")));
                    pst.setDouble(i++, NsGestorUtil.clamp(numBR(rs, "QTD_ESTOQUE")));
                    pst.setDouble(i++, NsGestorUtil.clamp(numBR(rs, "ESTOQUE_MIN")));
                    pst.setDouble(i++, NsGestorUtil.clamp(numBR(rs, "ESTOQUE_MAX")));
                    pst.setDouble(i++, NsGestorUtil.clamp(numBR(rs, "peso_liquido")));
                    pst.setDouble(i++, NsGestorUtil.clamp(numBR(rs, "peso_bruto")));
                    pst.setString(i++, ncm.length() >= 2 ? ncm.substring(0, 2) : "");
                    pst.setDouble(i++, NsGestorUtil.clamp(numBR(rs, "TAXA_PIS")));
                    pst.setDouble(i++, NsGestorUtil.clamp(numBR(rs, "TAXA_COFINS")));
                    pst.setString(i++, fit(cstPis.get(
                        toIntOrNull(rs.getString("ID_CSTPIS"))), 3));
                    pst.setString(i++, fit(cstCofins.get(
                        toIntOrNull(rs.getString("ID_CSTCOFINS"))), 3));
                    setInteiro(pst, i++, idCst);
                    pst.setInt(i++, idCfop);
                    setInteiro(pst, i++, idNcm);
                    setInteiro(pst, i++, idCest);
                    setInteiro(pst, i++, idUnidade);
                    pst.setInt(i++, idCategoria.intValue());
                    pst.setInt(i++, idSubcategoria.intValue());
                    setInteiro(pst, i++, idFornecedor);
                    pst.setString(i++, ativo ? "1" : "0");
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[" + getNome() + "] produto=" + id + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto=" + id + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo " + TABELA + ": " + e.getMessage(), e);
        } finally { close(rs); close(stFb); close(pst); }

        LOG.info("[" + getNome() + "] regime=" + (simples ? "SIMPLES" : "NORMAL")
               + " cst=" + codigoTributario + " cfop=" + idCfop
               + " | sem nome=" + semNome + " inativos=" + inativos
               + " sem preco de venda=" + semVenda + " sem NCM no de-para=" + semNcm
               + " sem fornecedor=" + semFornecedor);

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** {@code id → CODIGO} de uma tabela de CST de PIS/COFINS. */
    private Map<Integer, String> codigosDe(Connection fb, String tabela) {
        Map<Integer, String> mapa = new HashMap<Integer, String>();
        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT ID, CODIGO FROM " + tabela);
            while (rs.next()) {
                Integer id = toIntOrNull(rs.getString(1));
                if (id != null) mapa.put(id, NsGestorUtil.s(rs.getString(2)));
            }
        } catch (SQLException e) {
            LOG.warning("[" + getNome() + "] " + tabela + " indisponivel: " + e.getMessage());
        } finally { close(rs); close(st); }
        return mapa;
    }

    /** Projeta a coluna quando ela existe, senão um NULL com o mesmo apelido. */
    private static String opcional(Set<String> cols, String coluna, String apelido, String tipo) {
        if (cols.contains(coluna.toUpperCase())) return coluna + " AS " + apelido;
        return "CAST(NULL AS " + tipo + ") AS " + apelido;
    }

    private static void setInteiro(PreparedStatement pst, int i, Integer v) throws SQLException {
        if (v == null) pst.setNull(i, Types.INTEGER); else pst.setInt(i, v.intValue());
    }

    @SuppressWarnings("unchecked")
    private static Map<Integer, Integer> mapaInt(MigracaoContext ctx, String chave) {
        Object o = ctx.get(chave);
        return o instanceof Map ? (Map<Integer, Integer>) o : new HashMap<Integer, Integer>();
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Integer> mapaTexto(MigracaoContext ctx, String chave) {
        Object o = ctx.get(chave);
        return o instanceof Map ? (Map<String, Integer>) o : new HashMap<String, Integer>();
    }

    /** O regime vem do portal, nunca de heurística (contrato, seção 5). */
    private static boolean regimeSimples(MigracaoContext ctx) {
        String regime = ctx.getConfig().getRegimeTributario();
        return regime == null || regime.trim().isEmpty()
            || regime.trim().toUpperCase().startsWith("SIMPLES");
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto",
                   "rollback NsGestorProdutoStep");
    }
}

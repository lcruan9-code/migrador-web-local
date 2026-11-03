package br.com.lcsistemas.syspdv.lestore.step;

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
import java.util.Set;

/**
 * LE STORE (Postgres {@code public.materiais}) &rarr; {@code lc_sistemas.produto}.
 *
 * <p>As FKs vêm dos mapas montados pelos steps anteriores (unidade, categoria, ncm, cest,
 * fabricante, fornecedor, cst). O de-para fiscal está em {@link LestoreTributacao}.
 *
 * <h3>Coisas desta origem que não se adivinham pelo nome da coluna</h3>
 *
 * <p><b>O código de barras com mais de 14 caracteres troca de campo.</b> {@code mat_004} é
 * varchar(50) e aceita qualquer coisa; o {@code codigo_barras} do LC é varchar(15) e o PDV o lê
 * como GTIN. Acima de 14 o valor não é código de barras — na base de referência há exatamente
 * <b>1</b> assim ({@code mat_001}=27, {@code 3130003E8070B3C}, 15 caracteres com letras) —, então
 * ele vai para a {@code referencia} e o campo de barras fica vazio, como manda o script do setor.
 * Os outros 167 ficam no campo de barras: 101 com 13 caracteres (EAN-13) e 60 com até 7, que são
 * códigos internos que o lojista usa na balança/PDV.
 *
 * <p><b>O estoque é somado, não filtrado.</b> O script do setor lê
 * {@code setor_estoque_material} com {@code id_setor = 1 AND id_empresa = 1} e deixa escrito ao
 * lado "## VERIFICAR OS SETORES E EMPRESAS" — ou seja, o próprio autor não sabia se havia mais.
 * Medido na base de referência: existe <b>um</b> setor ("LOJA", id 1, empresa 1), 158 linhas de
 * estoque, 6.404 unidades, nenhuma linha órfã. Somar todos os setores dá o mesmo resultado aqui e
 * não perde o estoque de quem tiver dois depósitos — o LC tem um campo de estoque só. Os 10
 * produtos sem linha ficam com zero.
 *
 * <p><b>PIS/COFINS precisam do zero à esquerda</b> — ver {@link LeUtil#cstDoisDigitos}.
 *
 * <p><b>Não há coluna de "ativo" na origem.</b> O único status é {@code sit_001}, sem documentação
 * nem tabela de domínio no banco; 167 produtos têm 4 e 1 tem 3. O script do setor não filtra nada
 * por ele, e as duas migrações que a revenda já fez com esse script saíram assim. Mantido: todos
 * entram ativos. Se um dia descobrirmos o significado do 3, é aqui que entra o filtro.
 */
public class LestoreProdutoStep extends StepBase {

    @Override public String getNome() { return "ProdutoStep"; }

    /** Acima disso o valor não cabe no {@code codigo_barras} do LC nem é GTIN. */
    private static final int MAX_BARRAS = 14;

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = 100000", "reset AI produto");

        boolean simples = "SIMPLES".equalsIgnoreCase(ctx.getConfig().getRegimeTributario());
        LOG.info("[LestoreProdutoStep] regime do portal=" + (simples ? "SIMPLES" : "NORMAL"));

        Map<Integer, Integer> mUnidade    = LeUtil.mapa(ctx, LestoreUnidadeStep.CHAVE_MAPA);
        Map<Integer, Integer> mCategoria  = LeUtil.mapa(ctx, LestoreCategoriaStep.CHAVE_MAPA);
        Map<String, Integer>  mNcm        = LeUtil.mapa(ctx, LestoreNcmStep.CHAVE_MAPA);
        Map<String, Integer>  mCest       = LeUtil.mapa(ctx, LestoreCestStep.CHAVE_MAPA);
        Map<String, Integer>  mFabricante = LeUtil.mapa(ctx, LestoreFabricanteStep.CHAVE_MAPA);
        Map<Integer, Integer> mFornecedor = LeUtil.mapa(ctx, LestoreFornecedorStep.CHAVE_MAPA);
        Map<String, Integer>  mCstA       = LeUtil.mapa(ctx, LestoreCstCfopStep.CHAVE_A);
        Map<String, Integer>  mCstB       = LeUtil.mapa(ctx, LestoreCstCfopStep.CHAVE_B);

        Object todosObj = ctx.get(LestoreCstCfopStep.CHAVE_TODOS);
        @SuppressWarnings("unchecked")
        Set<String> todosCst = todosObj instanceof Set
            ? (Set<String>) todosObj : new java.util.HashSet<String>();

        Map<Integer, Double>  estoque      = carregarEstoque(pg);
        Map<Integer, Integer> fornecedorDe = carregarFornecedorDoProduto(pg);

        int ins = 0, ign = 0, err = 0, semCst = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(
                "SELECT mat_001, mat_003, mat_004, cod_ref, mat_008, mat_012, valor_atacado, "
                + "preco4, preco5, icms, pis_codigo_saida, cof_codigo_saida, ncm, cest, "
                + "cst_consumidor, cso_codigo, peso_bruto, peso_liquido, uni_001, cat_001, marca, "
                + "id_fornecedor, b_exporta_peso_balanca, b_peso_balanca "
                + "FROM materiais WHERE length(trim(mat_003)) >= 1 ORDER BY mat_001");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.produto(codigo, nome, codigo_barras, referencia, "
                + "preco_venda, preco_custo, preco_venda2, preco_venda3, preco_venda4, estoque, "
                + "peso_bruto, peso_liquido, trib_icmsaliqsaida, trib_pissaida, trib_cofinssaida, "
                + "trib_genero, pode_balanca, pode_fracionado, pode_lerpeso, id_unidade, "
                + "id_categoria, id_ncm, id_cest, id_fabricante, id_fornecedor, id_cst, id_cfop, "
                + "id_empresa, ativo) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,"
                + ID_EMPRESA + ",'1')");

            while (rs.next()) {
                Integer idMaterial = toIntOrNull(rs.getString("mat_001"));
                String nome = LeUtil.s(rs.getString("mat_003"));
                if (nome.isEmpty()) { ign++; continue; }

                String barrasBruto = LeUtil.s(rs.getString("mat_004"));
                String codRef      = LeUtil.s(rs.getString("cod_ref"));
                boolean cabeEmBarras = barrasBruto.length() <= MAX_BARRAS;
                String codigoBarras = cabeEmBarras ? barrasBruto : "";
                String referencia   = cabeEmBarras ? codRef : barrasBruto;

                String ncm  = LeUtil.digitos(rs.getString("ncm"));
                String cest = LeUtil.digitos(rs.getString("cest"));

                Integer idCst  = LestoreTributacao.resolverCst(
                    rs.getString("cst_consumidor"), rs.getString("cso_codigo"),
                    simples, mCstA, mCstB, todosCst);
                Integer idCfop = LestoreTributacao.cfopDoCst(idCst);
                if (idCst == null) semCst++;

                Integer idUnidade   = mUnidade.get(toIntOrNull(rs.getString("uni_001")));
                Integer idCategoria = mCategoria.get(toIntOrNull(rs.getString("cat_001")));
                Integer idNcm       = ncm.length() == 8  ? mNcm.get(ncm)   : null;
                Integer idCest      = cest.length() == 7 ? mCest.get(cest) : null;

                String marca = LeUtil.s(rs.getString("marca")).toUpperCase();
                Integer idFabricante = marca.isEmpty() ? null : mFabricante.get(marca);

                Integer idFornecedor = mFornecedor.get(
                    fornecedorDoProduto(rs.getString("id_fornecedor"), idMaterial, fornecedorDe));

                Double est = estoque.get(idMaterial);

                try {
                    pst.setString(1,  fit(idMaterial == null ? "" : idMaterial.toString(), 50));
                    pst.setString(2,  fit(nome, 250).toUpperCase());
                    pst.setString(3,  fit(codigoBarras, 15));
                    pst.setString(4,  fit(referencia, 50));
                    pst.setDouble(5,  LeUtil.clamp(numBR(rs, "mat_008")));
                    pst.setDouble(6,  LeUtil.clamp(numBR(rs, "mat_012")));
                    pst.setDouble(7,  LeUtil.clamp(numBR(rs, "valor_atacado")));
                    pst.setDouble(8,  LeUtil.clamp(numBR(rs, "preco4")));
                    pst.setDouble(9,  LeUtil.clamp(numBR(rs, "preco5")));
                    pst.setDouble(10, est != null ? LeUtil.clamp(est.doubleValue()) : 0);
                    pst.setDouble(11, LeUtil.clamp(numBR(rs, "peso_bruto")));
                    pst.setDouble(12, LeUtil.clamp(numBR(rs, "peso_liquido")));
                    pst.setDouble(13, LeUtil.clamp(numBR(rs, "icms")));
                    pst.setString(14, LeUtil.cstDoisDigitos(rs.getString("pis_codigo_saida")));
                    pst.setString(15, LeUtil.cstDoisDigitos(rs.getString("cof_codigo_saida")));
                    pst.setString(16, ncm.length() >= 2 ? ncm.substring(0, 2) : "");
                    pst.setString(17, LeUtil.isTrue(rs.getString("b_exporta_peso_balanca")) ? "S" : "N");
                    pst.setString(18, LeUtil.isTrue(rs.getString("b_exporta_peso_balanca")) ? "S" : "N");
                    pst.setString(19, LeUtil.isTrue(rs.getString("b_peso_balanca")) ? "S" : "N");
                    LeUtil.setIntOrNull(pst, 20, idUnidade);
                    LeUtil.setIntOrNull(pst, 21, idCategoria);
                    LeUtil.setIntOrNull(pst, 22, idNcm);
                    LeUtil.setIntOrNull(pst, 23, idCest);
                    LeUtil.setIntOrNull(pst, 24, idFabricante);
                    LeUtil.setIntOrNull(pst, 25, idFornecedor);
                    LeUtil.setIntOrNull(pst, 26, idCst);
                    LeUtil.setIntOrNull(pst, 27, idCfop);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[LestoreProdutoStep] mat_001=" + idMaterial + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto mat_001=" + idMaterial + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo materiais: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        if (semCst > 0) {
            LOG.warning("[LestoreProdutoStep] " + semCst
                + " produto(s) sem CST resolvido no regime escolhido — conferir no portal.");
        }
        LOG.info("[LestoreProdutoStep] inseridos=" + ins + " ignorados=" + ign + " erros=" + err);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /**
     * De qual fornecedor é o produto.
     *
     * <p>A origem tem dois caminhos: {@code materiais.id_fornecedor} (direto) e a tabela de
     * ligação {@code materiais_fornecedor}. O script do setor usa a segunda e fecha o join pelo
     * <b>nome fantasia</b>; aqui a ligação é pelo id, via mapa do {@link LestoreFornecedorStep},
     * porque nome é chave frágil (dois fornecedores com a mesma fantasia trocam de produto).
     * Na base de referência os dois caminhos estão vazios — {@code id_fornecedor} é nulo nos 168
     * produtos e {@code materiais_fornecedor} não tem linha —, então nenhum produto sai com
     * fornecedor.
     */
    private static Integer fornecedorDoProduto(String direto, Integer idMaterial,
                                               Map<Integer, Integer> pelaTabelaDeLigacao) {
        Integer id = toIntOrNull(direto);
        if (id != null && id.intValue() > 0) return id;
        return pelaTabelaDeLigacao.get(idMaterial);
    }

    /** {@code mat_001} &rarr; soma de {@code setor_estoque_material.quantidade}, de todos os setores. */
    private static Map<Integer, Double> carregarEstoque(Connection pg) {
        Map<Integer, Double> mapa = new HashMap<Integer, Double>();
        Statement st = null; ResultSet rs = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(
                "SELECT id_material, SUM(quantidade) FROM setor_estoque_material GROUP BY id_material");
            while (rs.next()) {
                Integer id = toIntOrNull(rs.getString(1));
                if (id != null) mapa.put(id, Double.valueOf(numBR(rs, 2)));
            }
        } catch (SQLException e) {
            LOG.warning("[LestoreProdutoStep] estoque: " + e.getMessage());
        } finally { close(rs); close(st); }
        return mapa;
    }

    /** {@code mat_001} &rarr; {@code id_fornecedor}, pela tabela de ligação da origem. */
    private static Map<Integer, Integer> carregarFornecedorDoProduto(Connection pg) {
        Map<Integer, Integer> mapa = new HashMap<Integer, Integer>();
        Statement st = null; ResultSet rs = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(
                "SELECT id_material, MIN(id_fornecedor) FROM materiais_fornecedor "
                + "GROUP BY id_material");
            while (rs.next()) {
                Integer material = toIntOrNull(rs.getString(1));
                Integer forn     = toIntOrNull(rs.getString(2));
                if (material != null && forn != null) mapa.put(material, forn);
            }
        } catch (SQLException e) {
            LOG.warning("[LestoreProdutoStep] materiais_fornecedor: " + e.getMessage());
        } finally { close(rs); close(st); }
        return mapa;
    }

    /** {@code numBR} por índice de coluna — o helper do StepBase recebe nome. */
    private static double numBR(ResultSet rs, int coluna) {
        try { return numBR(rs.getString(coluna)); }
        catch (SQLException e) { return 0; }
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto",
            "rollback LestoreProdutoStep");
    }
}

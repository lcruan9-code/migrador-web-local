package br.com.lcsistemas.syspdv.gigatron.step;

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
 * GIGATRON ({@code GRUPOS_PRODUTO}) → {@code lc_sistemas.categoria}.
 *
 * <p>O operador pediu os grupos da origem nas nossas categorias. São 84 grupos, todos
 * ativos, e os 78 valores distintos de {@code PRODUTOS.COD_GRUPO} existem todos aqui — não
 * há grupo órfão. Os 7 produtos sem grupo caem na categoria 1 do LC, que é de fábrica.
 *
 * <p><b>Não há segundo nível.</b> {@code GRUPOS_PRODUTO} não tem coluna de pai e não existe
 * tabela de subgrupo, então este sistema não tem {@code SubcategoriaStep}: o produto sai com
 * {@code id_subcategoria = 1}.
 */
public class GigatronCategoriaStep extends StepBase {

    static final String TABELA = "GRUPOS_PRODUTO";

    /** Linhas fixas do LC na tabela categoria (contrato, seção 2). */
    private static final int FIXAS = 1;

    /** Chave do mapa COD_GRUPO → categoria.id, consumido pelo ProdutoStep. */
    static final String MAPA = "mapaCategoriaGigatron";

    @Override public String getNome() { return "CategoriaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.categoria WHERE id > " + FIXAS);
        execIgnore(my, "ALTER TABLE lc_sistemas.categoria AUTO_INCREMENT = " + (FIXAS + 1),
                   "reset AI categoria");

        Map<Integer, Integer> mapa = new HashMap<Integer, Integer>();
        int ins = 0, ign = 0, err = 0;

        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT COD_GRUPO, DESC_GRUPO FROM " + TABELA + " ORDER BY COD_GRUPO");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.categoria(nome, comissao, pode_gourmet, "
              + "datahora_alteracao, ativo) VALUES (?, 0, 'NAO', CURRENT_TIMESTAMP, 1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                Integer cod  = toIntOrNull(rs.getString("COD_GRUPO"));
                String  desc = GigatronUtil.txt(rs, "DESC_GRUPO");

                if (cod == null || desc.isEmpty()) { ign++; continue; }

                try {
                    pst.setString(1, fit(desc, 45));
                    pst.executeUpdate();

                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(cod, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[" + getNome() + "] grupo=" + cod + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "categoria grupo=" + cod + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo " + TABELA + ": " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(MAPA, mapa);
        LOG.info("[" + getNome() + "] grupos mapeados: " + mapa.size());
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.categoria WHERE id > " + FIXAS,
                   "rollback GigatronCategoriaStep");
    }
}

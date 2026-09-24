package br.com.lcsistemas.syspdv.navi.step;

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
 * NAVI ({@code prod_subgrupo}) &rarr; {@code lc_sistemas.subcategoria}.
 *
 * <p>SCRIPT: mesmo filtro da categoria (descrição não vazia, fora de 'geral'/'padrao', não
 * deletada).
 *
 * <p><b>Pai da subcategoria.</b> O script joga tudo em {@code id_categoria = 1}; aqui a
 * subcategoria fica sob a categoria real ({@code prod_subgrupo.id_prod_grupo}) quando ela veio
 * na migração, e só cai no 1 quando o grupo de origem é genérico ou foi apagado — a informação
 * existe na origem e não custa nada respeitá-la.
 *
 * <p>Deixa {@code ctx["mapaSubcategoriaNavi"]} ({@code id_prod_subgrupo → subcategoria.id}).
 */
public class NaviSubcategoriaStep extends StepBase {

    public static final String CHAVE_MAPA = "mapaSubcategoriaNavi";

    /** Subcategoria genérica que já vem no banco novo do LC. */
    private static final int CATEGORIA_PADRAO = 1;

    @Override public String getNome() { return "SubcategoriaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection sq = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.subcategoria WHERE id > 1");
        execIgnore(my, "ALTER TABLE lc_sistemas.subcategoria AUTO_INCREMENT = 2",
                   "reset AI subcategoria");

        Map<String, Integer> mapaCategoria =
            NaviProdutoStep.mapaTexto(ctx, NaviCategoriaStep.CHAVE_MAPA);
        Map<String, Integer> porId = new HashMap<String, Integer>();

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = sq.createStatement();
            rs = st.executeQuery("SELECT id_prod_subgrupo, id_prod_grupo, descricao, "
                + "data_hora_deletado FROM prod_subgrupo");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.subcategoria(id_categoria, nome, datahora_alteracao, ativo) "
                + "VALUES (?, ?, NOW(), 1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String chave = NaviUtil.txt(rs.getString("id_prod_subgrupo"));
                String nome  = NaviUtil.txt(rs.getString("descricao"));
                if (chave.isEmpty() || nome.isEmpty()) { ign++; continue; }
                if (NaviUtil.deletado(rs, "data_hora_deletado")) { ign++; continue; }
                if (NaviCategoriaStep.GENERICOS.contains(nome.toUpperCase())) { ign++; continue; }

                Integer idCat = mapaCategoria.get(NaviUtil.txt(rs.getString("id_prod_grupo")));
                try {
                    pst.setInt(1, idCat != null ? idCat.intValue() : CATEGORIA_PADRAO);
                    pst.setString(2, fit(nome, 45));
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) porId.put(chave, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "subcategoria " + nome + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo prod_subgrupo: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(CHAVE_MAPA, porId);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.subcategoria WHERE id > 1", "rollback subcategoria");
    }
}

package br.com.lcsistemas.syspdv.gestaoloja.step;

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
 * GESTÃO LOJA / GC ({@code secao} e {@code grupo}) &rarr; categoria e subcategoria do LC.
 *
 * <p>No GC a hierarquia é <b>seção &rarr; grupo</b>, e o {@code grupo} aponta para a sua seção
 * pelo {@code sec_grp}. Vira categoria e subcategoria do LC, com a subcategoria pendurada na
 * categoria certa (diferente do que a maioria dos sistemas permite, aqui a origem diz a quem
 * cada grupo pertence).
 *
 * <p>Os cadastros que o GC cria sozinho — {@code SECAO PADRAO}, {@code GRUPO PADRAO} — ficam de
 * fora: o LC já tem a categoria 1 para eles.
 *
 * <p>Deixa {@code ctx["mapaCategoriaGc"]} (cod_sec &rarr; categoria.id) e
 * {@code ctx["mapaSubcategoriaGc"]} (cod_grp &rarr; subcategoria.id).
 */
public class GcCategoriaStep extends StepBase {

    private static final int CATEGORIA_FIXAS = 1;
    private static final int SUBCATEGORIA_FIXAS = 1;
    /** Subcategoria de grupo cuja seção não migrou fica na categoria 1. */
    private static final int CATEGORIA_PADRAO = 1;
    static final String CHAVE_MAPA = "mapaCategoriaGc";
    static final String CHAVE_MAPA_SUB = "mapaSubcategoriaGc";

    @Override public String getNome() { return "CategoriaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.subcategoria WHERE id > " + SUBCATEGORIA_FIXAS);
        exec(my, "DELETE FROM lc_sistemas.categoria WHERE id > " + CATEGORIA_FIXAS);
        execIgnore(my, "ALTER TABLE lc_sistemas.categoria AUTO_INCREMENT = " + (CATEGORIA_FIXAS + 1),
                   "reset AI categoria");
        execIgnore(my, "ALTER TABLE lc_sistemas.subcategoria AUTO_INCREMENT = "
                   + (SUBCATEGORIA_FIXAS + 1), "reset AI subcategoria");

        Map<Integer, Integer> porSecao = new HashMap<Integer, Integer>();
        Map<Integer, Integer> porGrupo = new HashMap<Integer, Integer>();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery("SELECT cod_sec, nom_sec FROM " + GcUtil.SCHEMA + ".secao");
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.categoria(nome, comissao, pode_gourmet, "
                + "datahora_alteracao, ativo) VALUES (?, 0.000, 'SIM', NOW(), 1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                int cod = rs.getInt("cod_sec");
                String nome = GcUtil.txt(rs.getString("nom_sec"));
                if (GcUtil.generico(nome)) { ign++; continue; }
                try {
                    pst.setString(1, fit(nome, 45));
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) porSecao.put(Integer.valueOf(cod), Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "categoria " + nome + " -> " + e.getMessage());
                    err++;
                }
            }
            close(rs); close(pst);
            my.commit();

            rs = st.executeQuery("SELECT cod_grp, sec_grp, nom_grp FROM " + GcUtil.SCHEMA + ".grupo");
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.subcategoria(id_categoria, nome, datahora_alteracao, ativo) "
                + "VALUES (?, ?, NOW(), 1)", Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                int cod = rs.getInt("cod_grp");
                String nome = GcUtil.txt(rs.getString("nom_grp"));
                if (GcUtil.generico(nome)) { ign++; continue; }
                Integer idCat = porSecao.get(Integer.valueOf(rs.getInt("sec_grp")));
                try {
                    pst.setInt(1, idCat != null ? idCat.intValue() : CATEGORIA_PADRAO);
                    pst.setString(2, fit(nome, 45));
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) porGrupo.put(Integer.valueOf(cod), Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "subcategoria " + nome + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo secao/grupo: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(CHAVE_MAPA, porSecao);
        ctx.put(CHAVE_MAPA_SUB, porGrupo);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.subcategoria WHERE id > " + SUBCATEGORIA_FIXAS,
            "rollback subcategoria");
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.categoria WHERE id > " + CATEGORIA_FIXAS, "rollback categoria");
    }
}

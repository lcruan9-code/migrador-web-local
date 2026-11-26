package br.com.lcsistemas.syspdv.uniplus.step;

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
 * UNIPLUS ({@code hierarquia}) &rarr; {@code lc_sistemas.categoria}.
 *
 * <p>São 16 hierarquias na base de referência e <b>os 3.376 produtos casam</b> por
 * {@code produto.idhierarquia = hierarquia.id} (medido em 26/11/2026).
 *
 * <p>O descarte de nome genérico é por <b>igualdade</b>, não por {@code LIKE} — ver
 * {@link UniUtil#GENERICOS}: "ACESSÓRIOS EM GERAL" e "DOCES EM GERAL" são categorias boas,
 * com 201 produtos entre as duas.
 *
 * <p>Deixa {@code ctx["mapaCategoriaUniplus"]} ({@code hierarquia.id → categoria.id}).
 */
public class UniCategoriaStep extends StepBase {

    private static final int CATEGORIAS_FIXAS = 1;

    public static final String CHAVE_MAPA = UniUtil.MAPA_CATEGORIA;

    @Override public String getNome() { return "CategoriaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.categoria WHERE id > " + CATEGORIAS_FIXAS);
        execIgnore(my, "ALTER TABLE lc_sistemas.categoria AUTO_INCREMENT = " + (CATEGORIAS_FIXAS + 1),
                   "reset AI categoria");

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery("SELECT id, nome, comissao FROM hierarquia");
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.categoria(nome, comissao, pode_gourmet, "
                + "datahora_alteracao, ativo) VALUES (?, ?, 'SIM', NOW(), 1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String nome = UniUtil.txt(rs, "nome");
                String id = UniUtil.txt(rs, "id");
                if (UniUtil.generico(nome)) { ign++; continue; }
                try {
                    // categoria.nome e' varchar(45); hierarquia.nome e' varchar(40)
                    pst.setString(1, fit(nome.toUpperCase(), 45));
                    pst.setDouble(2, UniUtil.clamp(rs.getDouble("comissao")));
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next() && !id.isEmpty()) mapa.put(id, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "categoria " + nome + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo hierarquia: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(CHAVE_MAPA, mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.categoria WHERE id > " + CATEGORIAS_FIXAS, "rollback categoria");
    }
}

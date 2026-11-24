package br.com.lcsistemas.syspdv.megasys.step;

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
 * MEGASYS ({@code GRUPO}) &rarr; {@code lc_sistemas.categoria}.
 *
 * <p>São 28 grupos na base de referência, e {@code PRODUTOS.PRO_GRUPO} aponta para
 * {@code GP_CODIGO} — mas vem <b>NULL em 1.009 dos 10.825 produtos</b>, que entram sem categoria.
 *
 * <p>A {@code SECAO} do MEGASYS seria a subcategoria e <b>chegou vazia</b> (0 linhas, e
 * {@code PRO_SECAO} é NULL em todos os produtos): não há step de subcategoria.
 *
 * <p>Deixa {@code ctx["mapaCategoriaMegasys"]} ({@code GP_CODIGO → categoria.id}).
 */
public class MegasysCategoriaStep extends StepBase {

    private static final int CATEGORIAS_FIXAS = 1;

    public static final String CHAVE_MAPA = MegasysUtil.MAPA_CATEGORIA;

    @Override public String getNome() { return "CategoriaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.categoria WHERE id > " + CATEGORIAS_FIXAS);
        execIgnore(my, "ALTER TABLE lc_sistemas.categoria AUTO_INCREMENT = " + (CATEGORIAS_FIXAS + 1),
                   "reset AI categoria");

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT GP_CODIGO, GP_DESCRI FROM GRUPO");
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.categoria(nome, comissao, pode_gourmet, "
                + "datahora_alteracao, ativo) VALUES (?, 0.000, 'SIM', NOW(), 1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String nome = MegasysUtil.txt(rs, "GP_DESCRI");
                String codigo = MegasysUtil.txt(rs, "GP_CODIGO");
                if (MegasysUtil.generico(nome)) { ign++; continue; }
                try {
                    // categoria.nome e' varchar(45) no banco_novo.sql, e GP_DESCRI e' VARCHAR(50)
                    pst.setString(1, fit(nome, 45));
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next() && !codigo.isEmpty()) mapa.put(codigo, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "categoria " + nome + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo GRUPO: " + e.getMessage(), e);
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

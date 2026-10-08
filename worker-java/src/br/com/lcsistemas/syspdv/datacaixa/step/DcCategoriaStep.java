package br.com.lcsistemas.syspdv.datacaixa.step;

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
 * DATACAIXA ({@code GRUPOS}) &rarr; {@code lc_sistemas.categoria}.
 *
 * <p>SCRIPT: o grupo do DATACAIXA é a categoria do LC, ligada ao item pelo {@code ID_GRUPO}.
 *
 * <p>Deixa {@code ctx["mapaCategoriaDc"]} (ID_GRUPO &rarr; categoria.id).
 */
public class DcCategoriaStep extends StepBase {

    private static final int CATEGORIA_FIXAS = 1;
    static final String CHAVE_MAPA = "mapaCategoriaDc";

    @Override public String getNome() { return "CategoriaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.categoria WHERE id > " + CATEGORIA_FIXAS);
        execIgnore(my, "ALTER TABLE lc_sistemas.categoria AUTO_INCREMENT = " + (CATEGORIA_FIXAS + 1),
                   "reset AI categoria");

        Map<Integer, Integer> porGrupo = new HashMap<Integer, Integer>();
        Map<String, Integer> porNome = new HashMap<String, Integer>();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT ID_GRUPO, DESCRICAO FROM GRUPOS");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.categoria(nome, comissao, pode_gourmet, "
                + "datahora_alteracao, ativo) VALUES (?, 0.000, 'SIM', NOW(), 1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                int cod = rs.getInt("ID_GRUPO");
                String nome = DcUtil.txt(rs.getString("DESCRICAO"));
                if (nome.isEmpty()) { ign++; continue; }

                Integer jaTem = porNome.get(nome.toUpperCase());
                if (jaTem != null) { porGrupo.put(Integer.valueOf(cod), jaTem); continue; }
                try {
                    pst.setString(1, fit(nome, 45));
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) {
                        Integer id = Integer.valueOf(gk.getInt(1));
                        porNome.put(nome.toUpperCase(), id);
                        porGrupo.put(Integer.valueOf(cod), id);
                    }
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "categoria " + nome + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo GRUPOS: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(CHAVE_MAPA, porGrupo);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.categoria WHERE id > " + CATEGORIA_FIXAS, "rollback categoria");
    }
}

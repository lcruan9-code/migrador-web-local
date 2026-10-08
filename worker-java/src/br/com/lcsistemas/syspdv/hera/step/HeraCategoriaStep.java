package br.com.lcsistemas.syspdv.hera.step;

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
 * HERA ({@code grupos}) &rarr; {@code lc_sistemas.categoria}.
 *
 * <p>SCRIPT: o grupo do HERA é a categoria do LC. Os nomes genéricos que o sistema cria na
 * instalação ({@code Padrao}, {@code Diversos}, {@code Geral}) ficam de fora — o LC já tem a
 * categoria 1 para eles.
 *
 * <p>Deixa {@code ctx["mapaCategoriaHera"]} ligando o <b>id do grupo na origem</b> ao id da
 * categoria no LC. O script fazia esse caminho por dois JOINs (produto &rarr; grupo &rarr;
 * categoria pelo nome); aqui o mapa já guarda o resultado, e produto sem grupo cai na
 * categoria 1 pelo AjusteGeral.
 */
public class HeraCategoriaStep extends StepBase {

    private static final int CATEGORIA_FIXAS = 1;
    static final String CHAVE_MAPA = "mapaCategoriaHera";

    @Override public String getNome() { return "CategoriaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection or = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.categoria WHERE id > " + CATEGORIA_FIXAS);
        execIgnore(my, "ALTER TABLE lc_sistemas.categoria AUTO_INCREMENT = " + (CATEGORIA_FIXAS + 1),
                   "reset AI categoria");

        Map<Integer, Integer> porGrupo = new HashMap<Integer, Integer>();
        Map<String, Integer> porNome = new HashMap<String, Integer>();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = or.createStatement();
            rs = st.executeQuery("SELECT id, nome FROM " + HeraUtil.SCHEMA + ".grupos");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.categoria(nome, comissao, pode_gourmet, "
                + "datahora_alteracao, ativo) VALUES (?, 0.000, 'SIM', NOW(), 1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                int idGrupo = rs.getInt("id");
                String nome = HeraUtil.txt(rs.getString("nome"));
                if (nome.isEmpty() || HeraUtil.generico(nome)) { ign++; continue; }

                Integer jaTem = porNome.get(nome.toUpperCase());
                if (jaTem != null) { porGrupo.put(Integer.valueOf(idGrupo), jaTem); continue; }
                try {
                    pst.setString(1, fit(nome, 45));
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) {
                        Integer id = Integer.valueOf(gk.getInt(1));
                        porNome.put(nome.toUpperCase(), id);
                        porGrupo.put(Integer.valueOf(idGrupo), id);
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
            throw new MigracaoException(getNome(), "Erro lendo grupos: " + e.getMessage(), e);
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

package br.com.lcsistemas.syspdv.navi.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * NAVI ({@code prod_grupo}) &rarr; {@code lc_sistemas.categoria}.
 *
 * <p>SCRIPT: {@code where length(trim(descricao))>=1 and descricao not in('geral','padrao')
 * and data_hora_deletado is null} — os grupos genéricos do NAVI não viram categoria; o produto
 * deles fica sem categoria mesmo.
 *
 * <p>Deixa {@code ctx["mapaCategoriaNavi"]} ({@code id_prod_grupo → categoria.id}).
 */
public class NaviCategoriaStep extends StepBase {

    public static final String CHAVE_MAPA = "mapaCategoriaNavi";

    /** SCRIPT: os nomes genéricos do NAVI, que não viram categoria no LC. */
    static final Set<String> GENERICOS =
        new HashSet<String>(Arrays.asList("GERAL", "PADRAO", "PADRÃO"));

    @Override public String getNome() { return "CategoriaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection sq = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.categoria WHERE id > 1");
        execIgnore(my, "ALTER TABLE lc_sistemas.categoria AUTO_INCREMENT = 2", "reset AI categoria");

        Map<String, Integer> porNome = new HashMap<String, Integer>();
        Map<String, Integer> porId   = new HashMap<String, Integer>();

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = sq.createStatement();
            rs = st.executeQuery("SELECT id_prod_grupo, descricao, data_hora_deletado FROM prod_grupo");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.categoria(nome, comissao, pode_gourmet, "
                + "datahora_alteracao, ativo) VALUES (?, 0.000, 'SIM', NOW(), 1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String chave = NaviUtil.txt(rs.getString("id_prod_grupo"));
                String nome  = NaviUtil.txt(rs.getString("descricao"));
                if (chave.isEmpty() || nome.isEmpty()) { ign++; continue; }
                if (NaviUtil.deletado(rs, "data_hora_deletado")) { ign++; continue; }
                if (GENERICOS.contains(nome.toUpperCase())) { ign++; continue; }

                String nomeChave = nome.toUpperCase();
                Integer id = porNome.get(nomeChave);
                if (id == null) {
                    try {
                        pst.setString(1, fit(nome, 45));
                        pst.executeUpdate();
                        ResultSet gk = pst.getGeneratedKeys();
                        if (gk.next()) id = Integer.valueOf(gk.getInt(1));
                        close(gk);
                        if (id != null) porNome.put(nomeChave, id);
                        ins++;
                    } catch (SQLException e) {
                        guardarAmostraErro(ctx, "categoria " + nome + " -> " + e.getMessage());
                        err++;
                        continue;
                    }
                }
                if (id != null) porId.put(chave, id);
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo prod_grupo: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(CHAVE_MAPA, porId);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.categoria WHERE id > 1", "rollback categoria");
    }
}

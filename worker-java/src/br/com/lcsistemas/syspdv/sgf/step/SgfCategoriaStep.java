package br.com.lcsistemas.syspdv.sgf.step;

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
 * SGF ({@code TABEST8}, os setores) → {@code lc_sistemas.categoria}.
 *
 * <p>SCRIPT SERVSIC: {@code insert into lc_sistemas.categoria(nome, comissao, pode_gourmet,
 * datahora_alteracao, ativo) select setor, 0.000, 'SIM', now(), 1 from tabest8 where
 * length(setor)>=1 group by setor}, e o produto casa por {@code TABEST1.LKSETOR =
 * TABEST8.CONTROLE} (20.479 dos 21.492 produtos casam nesta base).
 */
public class SgfCategoriaStep extends StepBase {

    public static final String CHAVE_MAPA = "mapaCategoriaSgf";

    @Override public String getNome() { return "CategoriaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.categoria WHERE id > 1");
        execIgnore(my, "ALTER TABLE lc_sistemas.categoria AUTO_INCREMENT = 2", "reset AI categoria");

        Map<String, Integer> porNome  = new HashMap<String, Integer>();
        Map<String, Integer> porChave = new HashMap<String, Integer>();

        int ins = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT CONTROLE, SETOR FROM TABEST8");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.categoria(nome, comissao, pode_gourmet, "
                + "datahora_alteracao, ativo) VALUES (?, 0.000, 'SIM', NOW(), 1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String chave = SgfUtil.chave(rs.getString(1));
                String nome  = SgfUtil.txt(rs.getString(2));
                if (chave.isEmpty() || nome.isEmpty()) continue;

                String porNomeChave = nome.toUpperCase();
                Integer id = porNome.get(porNomeChave);
                if (id == null) {
                    try {
                        pst.setString(1, fit(nome, 45));
                        pst.executeUpdate();
                        ResultSet gk = pst.getGeneratedKeys();
                        if (gk.next()) id = Integer.valueOf(gk.getInt(1));
                        close(gk);
                        if (id != null) porNome.put(porNomeChave, id);
                        ins++;
                    } catch (SQLException e) {
                        guardarAmostraErro(ctx, "categoria " + nome + " -> " + e.getMessage());
                        err++;
                        continue;
                    }
                }
                if (id != null) porChave.put(chave, id);
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo TABEST8: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(CHAVE_MAPA, porChave);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.categoria WHERE id > 1",
                   "rollback categoria");
    }
}

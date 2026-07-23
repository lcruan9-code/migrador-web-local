package br.com.lcsistemas.syspdv.yzidro.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * YZIDRO (Postgres public.sub_grupo) → lc_sistemas.subcategoria
 * Mapa sub_grupo.sub_codigo(int) → subcategoria.id em ctx["mapaSubYzidro"]. id_categoria=1. Exclui DIVERSOS/GERAL.
 */
public class YzidroSubcategoriaStep extends StepBase {

    @Override public String getNome() { return "SubcategoriaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.subcategoria WHERE id > 1");

        int ins = 0;
        Map<String, Integer>  nomeToId = new HashMap<>();
        Map<Integer, Integer> mapaSub  = new HashMap<>();
        PreparedStatement pst = null; Statement st = null; ResultSet rs = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(
                "SELECT sub_codigo, sub_descricao FROM public.sub_grupo " +
                "WHERE char_length(trim(sub_descricao)) >= 1 AND upper(trim(sub_descricao)) NOT IN ('DIVERSOS','GERAL')");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.subcategoria(id_categoria, nome, datahora_alteracao, ativo) VALUES (1,?,NOW(),1)",
                Statement.RETURN_GENERATED_KEYS);
            while (rs.next()) {
                int    cod   = rs.getInt(1);
                String nome  = rs.getString(2);
                if (nome == null || nome.trim().isEmpty()) continue;
                nome = nome.trim();
                String key = nome.toUpperCase();
                Integer lcId = nomeToId.get(key);
                if (lcId == null) {
                    try {
                        pst.setString(1, fit(nome, 120));
                        pst.executeUpdate();
                        ResultSet gk = pst.getGeneratedKeys();
                        if (gk.next()) lcId = gk.getInt(1);
                        close(gk);
                        if (lcId != null) { nomeToId.put(key, lcId); ins++; }
                    } catch (SQLException e) { LOG.warning("[YzidroSubcategoriaStep] " + e.getMessage()); }
                }
                if (lcId != null) mapaSub.put(cod, lcId);
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo public.sub_grupo: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put("mapaSubYzidro", mapaSub);
        contarInseridos(ctx, ins);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.subcategoria WHERE id > 1", "rollback YzidroSubcategoriaStep");
    }
}

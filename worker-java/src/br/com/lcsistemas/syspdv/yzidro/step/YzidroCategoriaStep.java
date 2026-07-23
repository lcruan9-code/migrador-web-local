package br.com.lcsistemas.syspdv.yzidro.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * YZIDRO (Postgres public.grupos) → lc_sistemas.categoria
 * Mapa grupos.grp_codigo(int) → categoria.id em ctx["mapaCatYzidro"]. Exclui DIVERSOS/GERAL.
 */
public class YzidroCategoriaStep extends StepBase {

    @Override public String getNome() { return "CategoriaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.categoria WHERE id > 1");

        int ins = 0;
        Map<String, Integer>  nomeToId = new HashMap<>();
        Map<Integer, Integer> mapaCat  = new HashMap<>();
        PreparedStatement pst = null; Statement st = null; ResultSet rs = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(
                "SELECT grp_codigo, grp_descricao FROM public.grupos " +
                "WHERE char_length(trim(grp_descricao)) >= 1 AND upper(trim(grp_descricao)) NOT IN ('DIVERSOS','GERAL')");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.categoria(nome, comissao, pode_gourmet, datahora_alteracao, ativo) VALUES (?,0.0000,'SIM',NOW(),1)",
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
                    } catch (SQLException e) { LOG.warning("[YzidroCategoriaStep] " + e.getMessage()); }
                }
                if (lcId != null) mapaCat.put(cod, lcId);
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo public.grupos: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put("mapaCatYzidro", mapaCat);
        contarInseridos(ctx, ins);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.categoria WHERE id > 1", "rollback YzidroCategoriaStep");
    }
}

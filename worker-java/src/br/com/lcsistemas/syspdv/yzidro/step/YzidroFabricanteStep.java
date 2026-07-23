package br.com.lcsistemas.syspdv.yzidro.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * YZIDRO (Postgres public.marca) → lc_sistemas.fabricante
 * Mapa marca.ma_codigo(int) → fabricante.id em ctx["mapaFabYzidro"]. Exclui DIVERSOS/GERAL.
 */
public class YzidroFabricanteStep extends StepBase {

    @Override public String getNome() { return "FabricanteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fabricante WHERE id > 1");

        int ins = 0;
        Map<String, Integer>  nomeToId = new HashMap<>();
        Map<Integer, Integer> mapaFab  = new HashMap<>();
        PreparedStatement pst = null; Statement st = null; ResultSet rs = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(
                "SELECT ma_codigo, ma_descricao FROM public.marca " +
                "WHERE char_length(trim(ma_descricao)) >= 1 AND upper(trim(ma_descricao)) NOT IN ('DIVERSOS','GERAL')");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.fabricante(nome, datahora_alteracao, ativo) VALUES (?,NOW(),1)",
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
                        pst.setString(1, fit(nome, 100));
                        pst.executeUpdate();
                        ResultSet gk = pst.getGeneratedKeys();
                        if (gk.next()) lcId = gk.getInt(1);
                        close(gk);
                        if (lcId != null) { nomeToId.put(key, lcId); ins++; }
                    } catch (SQLException e) { LOG.warning("[YzidroFabricanteStep] " + e.getMessage()); }
                }
                if (lcId != null) mapaFab.put(cod, lcId);
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo public.marca: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put("mapaFabYzidro", mapaFab);
        contarInseridos(ctx, ins);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fabricante WHERE id > 1", "rollback YzidroFabricanteStep");
    }
}

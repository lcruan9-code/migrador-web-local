package br.com.lcsistemas.syspdv.lcweb.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * LC WEB (Postgres public.unidade) → lc_sistemas.unidade
 * Mapa PG unidade.id → lc unidade.id em ctx["mapaUnidLcWeb"] (existente ou novo, por descricao).
 */
public class LcWebUnidadeStep extends StepBase {

    @Override public String getNome() { return "UnidadeStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.unidade WHERE id > 36");

        // lc unidades existentes: descricaoUpper -> id
        Map<String, Integer> lcByDesc = new HashMap<>();
        Statement stMy0 = null; ResultSet rsMy0 = null;
        try {
            stMy0 = my.createStatement();
            rsMy0 = stMy0.executeQuery("SELECT id, descricao FROM lc_sistemas.unidade");
            while (rsMy0.next()) { String d = rsMy0.getString(2); if (d != null) lcByDesc.put(d.trim().toUpperCase(), rsMy0.getInt(1)); }
        } catch (SQLException e) { LOG.warning("[LcWebUnidadeStep] " + e.getMessage()); }
        finally { close(rsMy0); close(stMy0); }

        int ins = 0;
        Map<String, Integer>  mapaUnid = new HashMap<>();   // chave = UUID (PG)
        PreparedStatement pst = null; Statement st = null; ResultSet rs = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery("SELECT id, descricao FROM public.unidade WHERE char_length(trim(descricao)) >= 1");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.unidade(descricao, nome, fator_conversao, datahora_alteracao, ativo) VALUES (?,'','1.000',NOW(),1)",
                Statement.RETURN_GENERATED_KEYS);
            while (rs.next()) {
                String pgId = rs.getString(1);
                String desc = rs.getString(2);
                if (desc == null || desc.trim().isEmpty()) continue;
                desc = desc.trim();
                String key = desc.toUpperCase();
                Integer lcId = lcByDesc.get(key);
                if (lcId == null) {
                    try {
                        pst.setString(1, fit(desc, 20));
                        pst.executeUpdate();
                        ResultSet gk = pst.getGeneratedKeys();
                        if (gk.next()) lcId = gk.getInt(1);
                        close(gk);
                        if (lcId != null) { lcByDesc.put(key, lcId); ins++; }
                    } catch (SQLException e) { LOG.warning("[LcWebUnidadeStep] " + e.getMessage()); }
                }
                if (lcId != null) mapaUnid.put(pgId, lcId);
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo public.unidade: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put("mapaUnidLcWeb", mapaUnid);
        contarInseridos(ctx, ins);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.unidade WHERE id > 36", "rollback LcWebUnidadeStep");
    }
}

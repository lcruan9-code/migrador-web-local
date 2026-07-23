package br.com.lcsistemas.syspdv.lcweb.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * LC WEB (Postgres public.categoria) → lc_sistemas.categoria
 * Mapa PG categoria.id → lc categoria.id em ctx["mapaCategoriaLcWeb"] (resolvido por nome).
 * SCRIPT: upper(nome), exclui Geral/Diversos/padrao.
 */
public class LcWebCategoriaStep extends StepBase {

    @Override public String getNome() { return "CategoriaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.categoria WHERE id > 1");

        int ins = 0;
        Map<String, Integer>  nomeToId = new HashMap<>();
        Map<String, Integer>  mapaCat  = new HashMap<>();   // chave = UUID (PG)
        PreparedStatement pst = null; Statement st = null; ResultSet rs = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(
                "SELECT id, nome FROM public.categoria " +
                "WHERE char_length(trim(nome)) >= 1 AND upper(trim(nome)) NOT IN ('GERAL','DIVERSOS','PADRAO')");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.categoria(nome, comissao, pode_gourmet, datahora_alteracao, ativo) VALUES (?,0.0000,'SIM',NOW(),1)",
                Statement.RETURN_GENERATED_KEYS);
            while (rs.next()) {
                String pgId  = rs.getString(1);
                String nome  = rs.getString(2);
                if (nome == null || nome.trim().isEmpty()) continue;
                String key = nome.trim().toUpperCase();
                Integer lcId = nomeToId.get(key);
                if (lcId == null) {
                    try {
                        pst.setString(1, fit(key, 120));
                        pst.executeUpdate();
                        ResultSet gk = pst.getGeneratedKeys();
                        if (gk.next()) lcId = gk.getInt(1);
                        close(gk);
                        if (lcId != null) { nomeToId.put(key, lcId); ins++; }
                    } catch (SQLException e) { LOG.warning("[LcWebCategoriaStep] " + e.getMessage()); }
                }
                if (lcId != null) mapaCat.put(pgId, lcId);
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo public.categoria: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put("mapaCategoriaLcWeb", mapaCat);
        contarInseridos(ctx, ins);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.categoria WHERE id > 1", "rollback LcWebCategoriaStep");
    }
}

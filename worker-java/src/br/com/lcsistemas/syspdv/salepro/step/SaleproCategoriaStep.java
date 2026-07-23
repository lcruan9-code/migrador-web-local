package br.com.lcsistemas.syspdv.salepro.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * SALEPRO (Firebird) → lc_sistemas.categoria
 * GRUPO.DESCRICAO (length > 1). Mapa GRUPO.CODIGO → categoria.id em ctx["mapaGrupoSalepro"].
 * Conforme SCRIPT.txt: comissao=0, pode_gourmet=''.
 */
public class SaleproCategoriaStep extends StepBase {

    @Override public String getNome() { return "CategoriaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.categoria WHERE id > 1");

        int ins = 0;
        Map<String, Integer>  nomeToId  = new HashMap<>();
        Map<Integer, Integer> mapaGrupo = new HashMap<>();
        PreparedStatement pst = null; Statement stFb = null; ResultSet rs = null;
        try {
            stFb = fb.createStatement();
            rs = stFb.executeQuery("SELECT CODIGO, DESCRICAO FROM GRUPO WHERE CHAR_LENGTH(TRIM(DESCRICAO)) > 1");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.categoria(nome, comissao, pode_gourmet, datahora_alteracao, ativo) VALUES (?,0.0000,'',NOW(),1)",
                Statement.RETURN_GENERATED_KEYS);
            while (rs.next()) {
                int    cod   = rs.getInt(1);
                String descr = rs.getString(2);
                if (descr == null || descr.trim().length() <= 1) continue;
                descr = descr.trim();
                String key = descr.toUpperCase();
                Integer idCateg = nomeToId.get(key);
                if (idCateg == null) {
                    try {
                        pst.setString(1, fit(descr, 120));
                        pst.executeUpdate();
                        ResultSet gk = pst.getGeneratedKeys();
                        if (gk.next()) idCateg = gk.getInt(1);
                        close(gk);
                        if (idCateg != null) { nomeToId.put(key, idCateg); ins++; }
                    } catch (SQLException e) { LOG.warning("[SaleproCategoriaStep] " + e.getMessage()); }
                }
                if (idCateg != null) mapaGrupo.put(cod, idCateg);
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo GRUPO: " + e.getMessage(), e);
        } finally { close(rs); close(stFb); close(pst); }

        ctx.put("mapaGrupoSalepro", mapaGrupo);
        contarInseridos(ctx, ins);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.categoria WHERE id > 1", "rollback SaleproCategoriaStep");
    }
}

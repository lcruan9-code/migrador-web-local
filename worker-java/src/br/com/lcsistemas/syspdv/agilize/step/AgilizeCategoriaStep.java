package br.com.lcsistemas.syspdv.agilize.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * AGILIZE SISTEMAS (Firebird 4.0) → lc_sistemas.categoria
 * Lê GRUPO. Salva mapa GRUPO.CODIGO(int) → categoria.id em ctx["mapaGrupoAgilize"].
 * Ignora descrições 'geral'/'padrao'/'DIVERSOS'.
 */
public class AgilizeCategoriaStep extends StepBase {

    @Override public String getNome() { return "CategoriaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.categoria WHERE id > 1");

        int ins = 0;
        Map<String, Integer>  nomeToId   = new HashMap<>();   // descricao (upper) → categoria.id
        Map<Integer, Integer> mapaGrupo  = new HashMap<>();   // grupo.codigo → categoria.id
        PreparedStatement pst = null; Statement stFb = null; ResultSet rs = null;
        try {
            stFb = fb.createStatement();
            rs = stFb.executeQuery("SELECT CODIGO, DESCRICAO FROM GRUPO WHERE CHAR_LENGTH(TRIM(DESCRICAO)) >= 1");
            pst = prepararInsert(my, 
                "INSERT INTO lc_sistemas.categoria(nome, comissao, pode_gourmet, datahora_alteracao, ativo) VALUES (?,0.000,'SIM',NOW(),1)",
                Statement.RETURN_GENERATED_KEYS);
            while (rs.next()) {
                int    cod   = rs.getInt(1);
                String descr = rs.getString(2);
                if (descr == null || descr.trim().isEmpty()) continue;
                descr = descr.trim();
                String up = descr.toUpperCase();
                if (up.equals("GERAL") || up.equals("PADRAO") || up.equals("DIVERSOS")) continue;

                Integer idCateg = nomeToId.get(up);
                if (idCateg == null) {
                    try {
                        pst.setString(1, descr);
                        pst.executeUpdate();
                        ResultSet gk = pst.getGeneratedKeys();
                        if (gk.next()) idCateg = gk.getInt(1);
                        close(gk);
                        if (idCateg != null) { nomeToId.put(up, idCateg); ins++; }
                    } catch (SQLException e) { LOG.warning("[AgilizeCategoriaStep] " + e.getMessage()); }
                }
                if (idCateg != null) mapaGrupo.put(cod, idCateg);
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo GRUPO: " + e.getMessage(), e);
        } finally { close(rs); close(stFb); close(pst); }

        ctx.put("mapaGrupoAgilize", mapaGrupo);
        contarInseridos(ctx, ins);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.categoria WHERE id > 1", "rollback AgilizeCategoriaStep");
    }
}

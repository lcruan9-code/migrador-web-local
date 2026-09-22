package br.com.lcsistemas.syspdv.sga.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * SGA SISTEMAS (Firebird GRUPOS) → lc_sistemas.categoria
 *
 * <p>SCRIPT: distinct NOMEGRUPO onde {@code length(nomegrupo)>=1} — <b>sem exclusão</b>
 * de PADRAO/GERAL/DIVERSOS (diferente do CMM). comissao=GRUPOS.COMISSAOGRU (vem da
 * origem), pode_gourmet='SIM' fixo, ativo=1 fixo. O produto resolve id_categoria via
 * {@code GRUPOS.IDGRUPO = PRODUTOS.IDGRUPO} depois {@code categoria.nome = GRUPOS.NOMEGRUPO}.
 * Monta ctx.put("mapaCategoriaSga"): GRUPOS.IDGRUPO (String) → categoria.id.
 */
public class SgaCategoriaStep extends StepBase {

    @Override public String getNome() { return "CategoriaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.categoria WHERE id > 1");
        execIgnore(my, "ALTER TABLE lc_sistemas.categoria AUTO_INCREMENT = 2", "reset AI categoria");

        int ins = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT NOMEGRUPO, COMISSAOGRU FROM GRUPOS " +
                "WHERE NOMEGRUPO IS NOT NULL AND CHAR_LENGTH(TRIM(NOMEGRUPO)) >= 1");
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.categoria(nome, comissao, pode_gourmet, datahora_alteracao, ativo) " +
                "VALUES (?, ?, 'SIM', CURRENT_TIMESTAMP, 1)");
            Set<String> vistos = new HashSet<>();
            while (rs.next()) {
                String nome = fit(rs.getString(1), 45).toUpperCase();
                if (nome.isEmpty() || !vistos.add(nome)) continue;
                double comissao = numBR(rs, "COMISSAOGRU");
                pst.setString(1, nome);
                pst.setDouble(2, comissao);
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo GRUPOS: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        Map<String, Integer> catByNome = new HashMap<>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, nome FROM lc_sistemas.categoria");
            while (rm.next()) { String n = rm.getString(2); if (n != null) catByNome.put(n.trim().toUpperCase(), rm.getInt(1)); }
        } catch (SQLException e) { LOG.warning("[SgaCategoriaStep] catByNome: " + e.getMessage()); }
        finally { close(rm); close(sm); }

        Map<String, Integer> mapa = new HashMap<>();
        Statement sg = null; ResultSet rg = null;
        try {
            sg = fb.createStatement();
            rg = sg.executeQuery("SELECT IDGRUPO, NOMEGRUPO FROM GRUPOS WHERE NOMEGRUPO IS NOT NULL");
            while (rg.next()) {
                String id = rg.getString(1);
                String nome = fit(rg.getString(2), 45).toUpperCase();
                Integer catId = catByNome.get(nome);
                if (id != null && catId != null) mapa.put(id.trim(), catId);
            }
        } catch (SQLException e) { LOG.warning("[SgaCategoriaStep] mapa: " + e.getMessage()); }
        finally { close(rg); close(sg); }

        ctx.put("mapaCategoriaSga", mapa);
        contarInseridos(ctx, ins);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.categoria WHERE id > 1", "rollback SgaCategoriaStep");
    }
}

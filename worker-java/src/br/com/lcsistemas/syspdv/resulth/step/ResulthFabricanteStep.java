package br.com.lcsistemas.syspdv.resulth.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * RESULTH CADFABR (distinct DESCRICAO, exceto Padrao/Diversos/Geral) → lc_sistemas.fabricante.
 * Espelha o bloco FABRICANTE do .txt (nome, datahora_alteracao, ativo 1).
 */
public class ResulthFabricanteStep extends ResulthStepBase {

    @Override public String getNome() { return "FabricanteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fabricante WHERE id > 1");

        Set<String> nomes = new LinkedHashSet<>();
        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT DESCRICAO FROM CADFABR");
            while (rs.next()) {
                String d = sCol(rs, "DESCRICAO");
                if (d.isEmpty()) continue;
                String u = d.toUpperCase();
                if (u.equals("PADRAO") || u.equals("DIVERSOS") || u.equals("GERAL")) continue;
                nomes.add(d);
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo CADFABR: " + e.getMessage(), e);
        } finally { close(rs); close(st); }

        int ins = 0, err = 0;
        PreparedStatement pst = null;
        try {
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.fabricante(nome, datahora_alteracao, ativo) VALUES (?, ?, 1)");
            Timestamp agora = agoraTs();
            for (String n : nomes) {
                try { pst.setString(1, fit(n, 150)); pst.setTimestamp(2, agora); pst.executeUpdate(); ins++; }
                catch (SQLException e) { err++; guardarAmostraErro(ctx, "fabricante " + n + " → " + e.getMessage()); }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro inserindo fabricante: " + e.getMessage(), e);
        } finally { close(pst); }

        contarInseridos(ctx, ins); contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fabricante WHERE id > 1", "rollback FabricanteStep");
    }
}

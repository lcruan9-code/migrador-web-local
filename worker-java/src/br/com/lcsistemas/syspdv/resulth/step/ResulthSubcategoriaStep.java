package br.com.lcsistemas.syspdv.resulth.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * RESULTH SUBGRUP (distinct DESCRICAO efetivamente usada por produtos) → lc_sistemas.subcategoria.
 * Espelha o bloco SUBCATEGORIA do .txt: junta SUBGRUP a PRODUTO por (CODGRUPO, CODSUBGRUPO),
 * grava id_categoria = 1 (fixo, como no .txt) e resolve id_subcategoria no ProdutoStep por nome.
 */
public class ResulthSubcategoriaStep extends ResulthStepBase {

    @Override public String getNome() { return "SubcategoriaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.subcategoria WHERE id > 1");

        Set<String> nomes = new LinkedHashSet<>();
        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT DISTINCT s.DESCRICAO FROM SUBGRUP s " +
                "INNER JOIN PRODUTO p ON p.CODSUBGRUPO = s.CODSUBGRUPO AND p.CODGRUPO = s.CODGRUPO " +
                "WHERE CHAR_LENGTH(TRIM(s.DESCRICAO)) >= 1");
            while (rs.next()) {
                String d = sCol(rs, "DESCRICAO");
                if (d.isEmpty()) continue;
                String u = d.toUpperCase();
                if (u.equals("PADRAO") || u.equals("DIVERSOS") || u.equals("GERAL")) continue;
                nomes.add(d);
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo SUBGRUP: " + e.getMessage(), e);
        } finally { close(rs); close(st); }

        int ins = 0, err = 0;
        PreparedStatement pst = null;
        try {
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.subcategoria(id_categoria, nome, datahora_alteracao, ativo) " +
                "VALUES (1, ?, ?, 1)");
            Timestamp agora = agoraTs();
            for (String n : nomes) {
                try { pst.setString(1, fit(n, 45)); pst.setTimestamp(2, agora); pst.executeUpdate(); ins++; }
                catch (SQLException e) { err++; guardarAmostraErro(ctx, "subcategoria " + n + " → " + e.getMessage()); }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro inserindo subcategoria: " + e.getMessage(), e);
        } finally { close(pst); }

        contarInseridos(ctx, ins); contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.subcategoria WHERE id > 1", "rollback SubcategoriaStep");
    }
}

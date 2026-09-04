package br.com.lcsistemas.syspdv.galago.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * GALAGO SUBGRUPO.NOMESUBGRUPO (distinct, exceto 'TESTE' e '*') → lc_sistemas.subcategoria.
 * Espelha o bloco SUBCATEGORIA do .txt: id_categoria fixo = 1 (como no .txt — a subcategoria
 * não é vinculada a uma categoria pai específica na origem), nome = UPPER(nomesubgrupo).
 */
public class GalagoSubcategoriaStep extends GalagoStepBase {

    @Override public String getNome() { return "SubcategoriaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.subcategoria WHERE id > 1");

        Set<String> nomes = new LinkedHashSet<>();
        try (Statement st = fb.createStatement();
             ResultSet rs = st.executeQuery(
                 "SELECT NOMESUBGRUPO FROM SUBGRUPO WHERE CHAR_LENGTH(TRIM(NOMESUBGRUPO)) >= 1")) {
            while (rs.next()) {
                String d = sCol(rs, "NOMESUBGRUPO");
                if (d.isEmpty() || "*".equals(d)) continue;
                String u = d.toUpperCase();
                if (u.contains("TESTE")) continue;
                nomes.add(u);
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo SUBGRUPO: " + e.getMessage(), e);
        }

        int ins = 0, err = 0;
        try (PreparedStatement pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.subcategoria(id_categoria, nome, datahora_alteracao, ativo) " +
                "VALUES (1, ?, ?, 1)")) {
            Timestamp agora = agoraTs();
            for (String n : nomes) {
                try { pst.setString(1, fit(n, 45)); pst.setTimestamp(2, agora); pst.executeUpdate(); ins++; }
                catch (SQLException e) { err++; guardarAmostraErro(ctx, "subcategoria " + n + " → " + e.getMessage()); }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro inserindo subcategoria: " + e.getMessage(), e);
        }

        contarInseridos(ctx, ins); contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.subcategoria WHERE id > 1", "rollback SubcategoriaStep");
    }
}

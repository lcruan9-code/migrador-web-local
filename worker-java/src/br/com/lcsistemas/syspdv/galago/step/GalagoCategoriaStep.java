package br.com.lcsistemas.syspdv.galago.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * GALAGO GRUPOS.NOME_GRUPO (distinct, exceto 'TESTE') → lc_sistemas.categoria.
 * Espelha o bloco CATEGORIA do .txt: nome = UPPER(nome_grupo), comissao 0.000,
 * pode_gourmet 'SIM', ativo 1. Exclui nomes contendo "TESTE" (like '%TESTE%' no .txt).
 */
public class GalagoCategoriaStep extends GalagoStepBase {

    @Override public String getNome() { return "CategoriaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.categoria WHERE id > 1");

        Set<String> nomes = new LinkedHashSet<>();
        try (Statement st = fb.createStatement();
             ResultSet rs = st.executeQuery("SELECT NOME_GRUPO FROM GRUPOS GROUP BY NOME_GRUPO")) {
            while (rs.next()) {
                String d = sCol(rs, "NOME_GRUPO");
                if (d.isEmpty()) continue;
                String u = d.toUpperCase();
                if (u.contains("TESTE")) continue;
                nomes.add(u);
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo GRUPOS: " + e.getMessage(), e);
        }

        int ins = 0, err = 0;
        try (PreparedStatement pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.categoria(nome, comissao, pode_gourmet, datahora_alteracao, ativo) " +
                "VALUES (?, 0.000, 'SIM', ?, 1)")) {
            Timestamp agora = agoraTs();
            for (String n : nomes) {
                try { pst.setString(1, fit(n, 45)); pst.setTimestamp(2, agora); pst.executeUpdate(); ins++; }
                catch (SQLException e) { err++; guardarAmostraErro(ctx, "categoria " + n + " → " + e.getMessage()); }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro inserindo categoria: " + e.getMessage(), e);
        }

        contarInseridos(ctx, ins); contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.categoria WHERE id > 1", "rollback CategoriaStep");
    }
}

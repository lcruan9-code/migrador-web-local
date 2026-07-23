package br.com.lcsistemas.syspdv.athenas.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * ATHENAS C000017 (GRUPO) → lc_sistemas.categoria.
 * Insere DISTINCT UPPER(TRIM(grupo)) onde length&gt;=1 e NOT IN ('GERAL','PADRAO').
 *
 * <p>NÃO grava o mapa aqui: o ProdutoStep monta o lookup nome→id direto do destino
 * (igual GFIL faz com loadStrInt), resolvendo a categoria por nome do grupo.
 */
public class AthenasCategoriaStep extends AthenasStepBase {

    @Override public String getNome() { return "CategoriaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.categoria WHERE id > 1");

        Set<String> nomes = new LinkedHashSet<>();
        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT codigo, grupo FROM C000017");
            while (rs.next()) {
                String d = sCol(rs, "grupo").toUpperCase();
                if (d.length() >= 1 && !d.equals("GERAL") && !d.equals("PADRAO")) nomes.add(d);
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo C000017 (GRUPO): " + e.getMessage(), e);
        } finally { close(rs); close(st); }

        int ins = 0, err = 0;
        PreparedStatement pst = null;
        try {
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.categoria(nome, comissao, datahora_alteracao, ativo) " +
                "VALUES (?, 0, ?, 1)");
            String agora = agora();
            for (String n : nomes) {
                try { pst.setString(1, fit(n, 45)); pst.setString(2, agora); pst.executeUpdate(); ins++; }
                catch (SQLException e) { err++; guardarAmostraErro(ctx, "categoria " + n + " → " + e.getMessage()); }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro inserindo categoria: " + e.getMessage(), e);
        } finally { close(pst); }

        contarInseridos(ctx, ins); contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.categoria WHERE id > 1", "rollback CategoriaStep");
    }
}

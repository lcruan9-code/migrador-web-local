package br.com.lcsistemas.syspdv.athenas.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * ATHENAS C000018 (SUBGRUPO) → lc_sistemas.subcategoria.
 * Insere DISTINCT UPPER(TRIM(subgrupo)) onde length&gt;=1 e NOT IN ('GERAL','PADRAO'),
 * sempre com id_categoria=1 (conforme o script legado). O ProdutoStep resolve a
 * subcategoria por nome do subgrupo lendo o lookup nome→id do destino.
 */
public class AthenasSubcategoriaStep extends AthenasStepBase {

    private static final int ID_CATEGORIA_PADRAO = 1;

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
            rs = st.executeQuery("SELECT codigo, subgrupo FROM C000018");
            while (rs.next()) {
                String d = sCol(rs, "subgrupo").toUpperCase();
                if (d.length() >= 1 && !d.equals("GERAL") && !d.equals("PADRAO")) nomes.add(d);
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo C000018 (SUBGRUPO): " + e.getMessage(), e);
        } finally { close(rs); close(st); }

        int ins = 0, err = 0;
        PreparedStatement pst = null;
        try {
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.subcategoria(id_categoria, nome, datahora_alteracao, ativo) " +
                "VALUES (?, ?, ?, 1)");
            String agora = agora();
            for (String n : nomes) {
                try {
                    pst.setInt(1, ID_CATEGORIA_PADRAO);
                    pst.setString(2, fit(n, 45));
                    pst.setString(3, agora);
                    pst.executeUpdate(); ins++;
                } catch (SQLException e) { err++; guardarAmostraErro(ctx, "subcategoria " + n + " → " + e.getMessage()); }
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

package br.com.lcsistemas.syspdv.tcl.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * TCL ERP ({@code tclerp.produto_marca}) → {@code lc_sistemas.fabricante}.
 *
 * <p>366 marcas na base medida em 18/11/2026. O produto aponta {@code ID_MARCA_PRODUTO}, e
 * é por esse id que o mapa sai — o script do setor fazia a volta por nome, que falha assim
 * que duas marcas tiverem o mesmo nome.
 *
 * <p>Fica de fora o que o próprio TCL cria como marca de sistema ('padrao', 'Geral',
 * 'Diversos'), igual à categoria.
 */
public class TclFabricanteStep extends StepBase {

    @Override public String getNome() { return "FabricanteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my     = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fabricante WHERE id > 1");
        execIgnore(my, "ALTER TABLE lc_sistemas.fabricante AUTO_INCREMENT = 2", "reset AI fabricante");

        Map<Integer, Integer> mapa = new HashMap<Integer, Integer>();
        Map<String, Integer> porNome = new HashMap<String, Integer>();
        int ins = 0, ign = 0;

        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery("SELECT ID, NOME FROM tclerp.produto_marca ORDER BY ID");
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fabricante(nome, datahora_alteracao, ativo) "
                + "VALUES (?,CURRENT_TIMESTAMP,'1')", Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                int    id   = rs.getInt("ID");
                String nome = fit(octets(rs, "NOME"), 150).trim();
                if (nome.isEmpty()
                    || TclCategoriaStep.DESCARTADAS.contains(nome.toUpperCase())) { ign++; continue; }

                Integer jaTem = porNome.get(nome.toUpperCase());
                if (jaTem != null) { mapa.put(id, jaTem); ign++; continue; }

                pst.setString(1, nome);
                pst.executeUpdate();
                ResultSet gk = pst.getGeneratedKeys();
                if (gk.next()) {
                    int novo = gk.getInt(1); mapa.put(id, novo); porNome.put(nome.toUpperCase(), novo);
                }
                close(gk);
                ins++;
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo produto_marca: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put("mapaFabricanteTcl", mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fabricante WHERE id > 1",
            "rollback TclFabricanteStep");
    }
}

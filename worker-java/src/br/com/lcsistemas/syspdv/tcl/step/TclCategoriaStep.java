package br.com.lcsistemas.syspdv.tcl.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * TCL ERP ({@code tclerp.produto_categoria}) → {@code lc_sistemas.categoria}.
 *
 * <p>99 categorias na base medida em 18/11/2026. O script do setor descarta os nomes
 * 'padrao', 'Geral' e 'Diversos' — mantido, porque são as categorias de sistema que o TCL
 * cria sozinho e que no LC só poluiriam a lista.
 *
 * <p>O mapa sai por <b>id da origem</b> ({@code produto.ID_PRODUTO_CATEGORIA}).
 */
public class TclCategoriaStep extends StepBase {

    static final java.util.Set<String> DESCARTADAS = new java.util.HashSet<String>(
        java.util.Arrays.asList("PADRAO", "PADRÃO", "GERAL", "DIVERSOS"));

    @Override public String getNome() { return "CategoriaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my     = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.categoria WHERE id > 1");
        execIgnore(my, "ALTER TABLE lc_sistemas.categoria AUTO_INCREMENT = 2", "reset AI categoria");

        Map<Integer, Integer> mapa = new HashMap<Integer, Integer>();
        Map<String, Integer> porNome = new HashMap<String, Integer>();
        int ins = 0, ign = 0;

        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery("SELECT ID, NOME FROM tclerp.produto_categoria ORDER BY ID");
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.categoria(nome, comissao, pode_gourmet, "
                + "datahora_alteracao, ativo) VALUES (?,0.000,'SIM',CURRENT_TIMESTAMP,1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                int    id   = rs.getInt("ID");
                String nome = fit(octets(rs, "NOME"), 45).trim().toUpperCase();
                if (nome.isEmpty() || DESCARTADAS.contains(nome)) { ign++; continue; }

                Integer jaTem = porNome.get(nome);
                if (jaTem != null) { mapa.put(id, jaTem); ign++; continue; }

                pst.setString(1, nome);
                pst.executeUpdate();
                ResultSet gk = pst.getGeneratedKeys();
                if (gk.next()) { int novo = gk.getInt(1); mapa.put(id, novo); porNome.put(nome, novo); }
                close(gk);
                ins++;
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo produto_categoria: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put("mapaCategoriaTcl", mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.categoria WHERE id > 1",
            "rollback TclCategoriaStep");
    }
}

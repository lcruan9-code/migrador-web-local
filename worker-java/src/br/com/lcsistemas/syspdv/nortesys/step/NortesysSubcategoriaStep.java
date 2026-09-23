package br.com.lcsistemas.syspdv.nortesys.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * NORTESYS (SQL Server {@code dbo.sub_grupos}) → {@code lc_sistemas.subcategoria}
 *
 * <p>SCRIPT (bloco SUBCATEGORIA):
 * <pre>
 *   insert into lc_sistemas.subcategoria(id_categoria, nome, datahora_alteracao, ativo)
 *   select 1, nome, now(), 1 from nortesys.sub_grupos;
 *   update produtos p inner join sub_grupos g on g.codigo = p.subg
 *                     inner join subcategoria c on c.nome = g.nome set p.id_subcategoria = c.id;
 * </pre>
 * {@code id_categoria = 1} FIXO para todas (a origem não liga sub_grupo a grupo nas colunas
 * que o script usa — é exatamente o que o script grava). Mapa em memória
 * ctx["mapaSubcategoriaNortesys"]: {@code sub_grupos.codigo → subcategoria.id}.
 */
public class NortesysSubcategoriaStep extends StepBase {

    @Override public String getNome() { return "SubcategoriaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.subcategoria WHERE id > 1");
        execIgnore(my, "ALTER TABLE lc_sistemas.subcategoria AUTO_INCREMENT = 2", "reset AI subcategoria");

        Set<String> cols = probeColumns(ms, "dbo.sub_grupos");

        Map<String, Integer> mapa = new HashMap<>();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery("SELECT " + NortesysCol.txt(cols, "g", "codigo", 50) + ", "
                                            + NortesysCol.txt(cols, "g", "nome", 100)
                               + " FROM dbo.sub_grupos g");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.subcategoria(id_categoria, nome, datahora_alteracao, ativo) "
                + "VALUES (1, ?, CURRENT_TIMESTAMP, 1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String codigo = NortesysCol.chave(rs.getString("codigo"));
                String nome   = NortesysCol.s(rs.getString("nome"));
                if (nome.isEmpty()) { ign++; continue; }

                try {
                    pst.setString(1, fit(nome, 45));
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next() && !codigo.isEmpty()) mapa.put(codigo, gk.getInt(1));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[NortesysSubcategoriaStep] sub_grupo codigo=" + codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "subcategoria sub_grupo=" + codigo + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ignored) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo dbo.sub_grupos: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put("mapaSubcategoriaNortesys", mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.subcategoria WHERE id > 1",
                   "rollback NortesysSubcategoriaStep");
    }
}

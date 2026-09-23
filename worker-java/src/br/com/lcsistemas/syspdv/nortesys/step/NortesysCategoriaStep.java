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
 * NORTESYS (SQL Server {@code dbo.grupos}) → {@code lc_sistemas.categoria}
 *
 * <p>SCRIPT (bloco CATEGORIA):
 * <pre>
 *   insert into lc_sistemas.categoria(nome, comissao, datahora_alteracao, ativo)
 *   select nome, 0, now(), 1 from nortesys.grupos;
 *   update produtos p inner join grupos g on g.codigo = p.grupo
 *                     inner join categoria c on c.nome = g.nome  set p.id_categoria = c.id;
 * </pre>
 * Uma categoria por linha de {@code grupos} (sem DISTINCT, sem UPPER). O
 * {@code UPDATE ... INNER JOIN} vira ctx["mapaCategoriaNortesys"]:
 * {@code grupos.codigo → categoria.id} (liga por código, não por nome — ver
 * {@link NortesysFabricanteStep}).
 */
public class NortesysCategoriaStep extends StepBase {

    @Override public String getNome() { return "CategoriaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.categoria WHERE id > 1");
        execIgnore(my, "ALTER TABLE lc_sistemas.categoria AUTO_INCREMENT = 2", "reset AI categoria");

        Set<String> cols = probeColumns(ms, "dbo.grupos");

        Map<String, Integer> mapa = new HashMap<>();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery("SELECT " + NortesysCol.txt(cols, "g", "codigo", 50) + ", "
                                            + NortesysCol.txt(cols, "g", "nome", 100)
                               + " FROM dbo.grupos g");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.categoria(nome, comissao, datahora_alteracao, ativo) "
                + "VALUES (?, 0, CURRENT_TIMESTAMP, 1)",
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
                    LOG.warning("[NortesysCategoriaStep] grupo codigo=" + codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "categoria grupo=" + codigo + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ignored) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo dbo.grupos: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put("mapaCategoriaNortesys", mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.categoria WHERE id > 1",
                   "rollback NortesysCategoriaStep");
    }
}

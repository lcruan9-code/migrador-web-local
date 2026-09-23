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
 * NORTESYS (SQL Server {@code dbo.marcas}) → {@code lc_sistemas.fabricante}
 *
 * <p>SCRIPT (bloco FABRICANTE):
 * <pre>
 *   insert into lc_sistemas.fabricante(nome, datahora_alteracao, ativo)
 *   select nome, now(), 1 from nortesys.marcas;
 *   update produtos p inner join marcas m on m.codigo = p.marca
 *                     inner join fabricante f on f.nome = m.nome  set p.id_fabricante = f.id;
 * </pre>
 * Uma linha de fabricante por linha de {@code marcas} (sem DISTINCT e sem UPPER — o script
 * insere o nome como está). O {@code UPDATE ... INNER JOIN} vira mapa em memória
 * ctx["mapaFabricanteNortesys"]: {@code marcas.codigo → fabricante.id}. O mapa liga por
 * CÓDIGO em vez de por nome: é a mesma ligação, sem a ambiguidade do join por nome quando
 * duas marcas têm o mesmo texto (nesse caso o MySQL escolhia uma qualquer).
 */
public class NortesysFabricanteStep extends StepBase {

    @Override public String getNome() { return "FabricanteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fabricante WHERE id > 1");
        execIgnore(my, "ALTER TABLE lc_sistemas.fabricante AUTO_INCREMENT = 2", "reset AI fabricante");

        Set<String> cols = probeColumns(ms, "dbo.marcas");

        Map<String, Integer> mapa = new HashMap<>();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery("SELECT " + NortesysCol.txt(cols, "m", "codigo", 50) + ", "
                                            + NortesysCol.txt(cols, "m", "nome", 150)
                               + " FROM dbo.marcas m");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fabricante(nome, datahora_alteracao, ativo) "
                + "VALUES (?, CURRENT_TIMESTAMP, '1')",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String codigo = NortesysCol.chave(rs.getString("codigo"));
                String nome   = NortesysCol.s(rs.getString("nome"));
                if (nome.isEmpty()) { ign++; continue; }

                try {
                    pst.setString(1, fit(nome, 150));
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next() && !codigo.isEmpty()) mapa.put(codigo, gk.getInt(1));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[NortesysFabricanteStep] marca codigo=" + codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "fabricante marca=" + codigo + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ignored) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo dbo.marcas: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put("mapaFabricanteNortesys", mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fabricante WHERE id > 1",
                   "rollback NortesysFabricanteStep");
    }
}

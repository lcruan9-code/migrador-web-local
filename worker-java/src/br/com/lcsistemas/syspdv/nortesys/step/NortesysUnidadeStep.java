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
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * NORTESYS (SQL Server {@code dbo.produtos.unidade}) → {@code lc_sistemas.unidade}
 *
 * <p>SCRIPT (bloco UNIDADE):
 * <pre>
 *   delete from lc_sistemas.unidade where id > 36;
 *   insert into lc_sistemas.unidade(descricao, nome, fator_conversao, datahora_alteracao, ativo)
 *   select upper(unidade), '', 1.000, now(), 1 from nortesys.produtos
 *   where unidade &lt;&gt; '' and unidade is not null
 *     and unidade not in (select descricao from lc_sistemas.unidade) group by unidade;
 *   update produtos p inner join unidade u on u.descricao = p.unidade set p.id_unidade = u.id;
 * </pre>
 * As 36 primeiras unidades são o seed do LC e ficam intactas; só entra o que a origem tem e
 * o seed não. O mapa ctx["mapaUnidadeNortesys"] é {@code UPPER(unidade) → unidade.id} e é
 * montado relendo o destino (assim as unidades do seed também casam, como no JOIN do script,
 * cuja comparação é case-insensitive pela collation do MySQL).
 */
public class NortesysUnidadeStep extends StepBase {

    @Override public String getNome() { return "UnidadeStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.unidade WHERE id > 36");
        execIgnore(my, "ALTER TABLE lc_sistemas.unidade AUTO_INCREMENT = 37", "reset AI unidade");

        // Unidades já existentes (seed id <= 36) — o "not in (select descricao ...)" do script.
        Set<String> jaExistem = new HashSet<>();
        Statement sf = null; ResultSet rf = null;
        try {
            sf = my.createStatement();
            rf = sf.executeQuery("SELECT descricao FROM lc_sistemas.unidade");
            while (rf.next()) {
                String d = rf.getString(1);
                if (d != null) jaExistem.add(d.trim().toUpperCase());
            }
        } catch (SQLException e) {
            LOG.warning("[NortesysUnidadeStep] unidades fixas: " + e.getMessage());
        } finally { close(rf); close(sf); }

        Set<String> cols = probeColumns(ms, "dbo.produtos");

        int ins = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery("SELECT DISTINCT " + NortesysCol.txt(cols, "p", "unidade", 30)
                               + " FROM dbo.produtos p");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.unidade(descricao, nome, fator_conversao, datahora_alteracao, ativo) "
                + "VALUES (?, '', 1, CURRENT_TIMESTAMP, '1')");

            Set<String> vistos = new HashSet<>();
            while (rs.next()) {
                String unidade = NortesysCol.s(rs.getString("unidade"));
                if (unidade.isEmpty()) continue;

                String desc = fit(unidade.toUpperCase(), 10);
                if (jaExistem.contains(desc) || !vistos.add(desc)) continue;

                pst.setString(1, desc);
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo dbo.produtos.unidade: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        // descricao(UPPER) → unidade.id (inclui o seed, como o JOIN do script)
        Map<String, Integer> mapa = new HashMap<>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, descricao FROM lc_sistemas.unidade");
            while (rm.next()) {
                String d = rm.getString(2);
                if (d != null) mapa.put(d.trim().toUpperCase(), rm.getInt(1));
            }
        } catch (SQLException e) {
            LOG.warning("[NortesysUnidadeStep] mapa: " + e.getMessage());
        } finally { close(rm); close(sm); }

        ctx.put("mapaUnidadeNortesys", mapa);
        contarInseridos(ctx, ins);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.unidade WHERE id > 36",
                   "rollback NortesysUnidadeStep");
    }
}

package br.com.lcsistemas.syspdv.bst.step;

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
import java.util.TreeSet;

/**
 * {@code bst.mercadorias.cest} → {@code lc_sistemas.cest}.
 *
 * <p>Mesma história do NCM: 855 dos 1.159 produtos gravam sete zeros, e sobram 304 linhas com
 * 69 CEST distintos.
 *
 * <p><b>Desvio proposital do script do setor.</b> Lá o insert agrupa por {@code ncm} ("group by
 * ncm") enquanto seleciona {@code cest} — com isso dois CEST diferentes que dividem o mesmo NCM
 * perdem um dos dois, e dois NCM que dividem o mesmo CEST o duplicam. Aqui o agrupamento é
 * pelo próprio CEST, que é o que a tabela de destino indexa.
 *
 * <p>Deixa em {@code ctx["mapaCestBst"]} o de-para código → id.
 */
public class BstCestStep extends StepBase {

    @Override public String getNome() { return "CestStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my     = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cest WHERE id > 1");
        execIgnore(my, "ALTER TABLE lc_sistemas.cest AUTO_INCREMENT = 2", "reset AI cest");

        TreeSet<String> codigos = new TreeSet<String>();
        Statement st = null; ResultSet rs = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery("SELECT cest FROM " + BstUtil.ORIGEM + ".mercadorias");
            while (rs.next()) {
                String c = BstUtil.normCest(rs.getString(1));
                if (!c.isEmpty()) codigos.add(c);
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo mercadorias.cest: " + e.getMessage(), e);
        } finally { close(rs); close(st); }

        int ins = 0;
        PreparedStatement pst = null;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cest(cest, ncm, descricao) VALUES (?, '"
                + BstUtil.NCM_VAZIO + "', '')");
            for (String c : codigos) {
                pst.setString(1, c);
                try { pst.executeUpdate(); ins++; }
                catch (SQLException e) { LOG.warning("[" + getNome() + "] cest=" + c + ": " + e.getMessage()); }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro gravando cest: " + e.getMessage(), e);
        } finally { close(pst); }

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, cest FROM lc_sistemas.cest");
            while (rm.next()) {
                String c = rm.getString(2);
                if (c != null) mapa.put(c.trim(), Integer.valueOf(rm.getInt(1)));
            }
        } catch (SQLException e) {
            LOG.warning("[" + getNome() + "] mapa cest: " + e.getMessage());
        } finally { close(rm); close(sm); }

        ctx.put("mapaCestBst", mapa);
        contarInseridos(ctx, ins);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cest WHERE id > 1", "rollback CestStep");
    }
}

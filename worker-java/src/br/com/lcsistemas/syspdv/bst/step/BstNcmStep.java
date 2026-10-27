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
 * {@code bst.mercadorias.ncm} → {@code lc_sistemas.ncm}.
 *
 * <p>A origem grava o NCM com ponto e, quando não tem, oito zeros. Na base de referência são
 * 717 produtos com {@code 00000000} e 442 com NCM de verdade, em 150 códigos distintos.
 * O que não tem 8 dígitos ou é só zero não vira NCM — o produto fica sem.
 *
 * <p>Deixa em {@code ctx["mapaNcmBst"]} o de-para código → id.
 */
public class BstNcmStep extends StepBase {

    @Override public String getNome() { return "NcmStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my     = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.ncm WHERE id > 1");
        execIgnore(my, "ALTER TABLE lc_sistemas.ncm AUTO_INCREMENT = 2", "reset AI ncm");

        TreeSet<String> codigos = new TreeSet<String>();
        Statement st = null; ResultSet rs = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery("SELECT ncm FROM " + BstUtil.ORIGEM + ".mercadorias");
            while (rs.next()) {
                String c = BstUtil.normNcm(rs.getString(1));
                if (!c.isEmpty()) codigos.add(c);
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo mercadorias.ncm: " + e.getMessage(), e);
        } finally { close(rs); close(st); }

        int ins = 0;
        PreparedStatement pst = null;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.ncm(codigo, ex, descricao, aliquota_nacional, "
              + "aliquota_internacional, aliquota_estadual, aliquota_municipal, vigenciainicio, "
              + "vigenciafim, chave, versao, ativo) "
              + "VALUES (?, '', '', 0, 0, 0, 0, NULL, NULL, '', '', 1)");
            for (String c : codigos) {
                pst.setString(1, c);
                try { pst.executeUpdate(); ins++; }
                catch (SQLException e) { LOG.warning("[" + getNome() + "] ncm=" + c + ": " + e.getMessage()); }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro gravando ncm: " + e.getMessage(), e);
        } finally { close(pst); }

        ctx.put("mapaNcmBst", carregarMapa(my));
        contarInseridos(ctx, ins);
    }

    private Map<String, Integer> carregarMapa(Connection my) {
        Map<String, Integer> mapa = new HashMap<String, Integer>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, codigo FROM lc_sistemas.ncm");
            while (rs.next()) {
                String c = rs.getString(2);
                if (c != null) mapa.put(c.trim(), Integer.valueOf(rs.getInt(1)));
            }
        } catch (SQLException e) {
            LOG.warning("[" + getNome() + "] mapa ncm: " + e.getMessage());
        } finally { close(rs); close(st); }
        return mapa;
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.ncm WHERE id > 1", "rollback NcmStep");
    }
}

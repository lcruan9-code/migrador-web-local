package br.com.lcsistemas.syspdv.supernet.step;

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
 * SUPERNET ({@code supernet_produtos.cest}) &rarr; {@code lc_sistemas.cest}.
 *
 * <p>Como o NCM, o CEST que vale é o gravado no produto — {@code supernet_cest} está vazia
 * nesta base. Entram só os de <b>7 dígitos</b> não-zerados: medido, 142 produtos têm CEST e os
 * outros 6.172 estão vazios ou nulos.
 *
 * <p>O par vai com {@code ncm = '00000000'} e descrição vazia, como no script do setor: quem
 * preenche a descrição depois é a tabela oficial do próprio LC.
 */
public class SupernetCestStep extends StepBase {

    static final String CHAVE_MAPA = "mapaCestSupernet";

    private static final int DIGITOS_CEST = 7;

    @Override public String getNome() { return "CestStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cest WHERE id > 1");

        int ins = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery("SELECT DISTINCT cest FROM supernet_produtos WHERE "
                + SnUtil.VIVO + " AND cest IS NOT NULL");
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cest(cest, ncm, descricao) VALUES (?, '00000000', '')");

            Set<String> vistos = new HashSet<String>();
            while (rs.next()) {
                String cest = SnUtil.digitos(rs.getString(1));
                if (!SnUtil.codigoUtil(cest, DIGITOS_CEST) || !vistos.add(cest)) continue;
                pst.setString(1, cest);
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo supernet_produtos.cest: "
                + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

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
            LOG.warning("[SupernetCestStep] mapa: " + e.getMessage());
        } finally { close(rm); close(sm); }

        ctx.put(CHAVE_MAPA, mapa);
        LOG.info("[SupernetCestStep] inseridos=" + ins);
        contarInseridos(ctx, ins);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cest WHERE id > 1",
            "rollback SupernetCestStep");
    }
}

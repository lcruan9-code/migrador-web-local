package br.com.lcsistemas.syspdv.plana.step;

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
 * PLANA ({@code ITEM.ITEM_CF}) &rarr; {@code lc_sistemas.ncm}.
 *
 * <p>SCRIPT: {@code where length(item_cf)=8}. No banco de referência 5.976 dos 9.478 itens têm
 * NCM de 8 dígitos.
 */
public class PlanaNcmStep extends StepBase {

    private static final int NCM_FIXOS = 1;

    @Override public String getNome() { return "NcmStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.ncm WHERE id > " + NCM_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.ncm AUTO_INCREMENT = " + (NCM_FIXOS + 1), "reset AI ncm");

        int ins = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT DISTINCT ITEM_CF FROM ITEM");
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.ncm(codigo, ex, descricao, aliquota_nacional, "
                + "aliquota_internacional, aliquota_estadual, aliquota_municipal, vigenciainicio, "
                + "vigenciafim, chave, versao, ativo) "
                + "VALUES (?, '', '', 0.000, 0.000, 0.000, 0.000, NULL, NULL, '', '', 1)");

            Set<String> vistos = new HashSet<String>();
            while (rs.next()) {
                String ncm = norm(PlanaUtil.txt(rs, "ITEM_CF"));
                if (ncm.isEmpty() || !vistos.add(ncm)) continue;
                try {
                    pst.setString(1, ncm);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "ncm " + ncm + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo ITEM.ITEM_CF: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.setMapaNcm(carregarMapa(my));
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    /** Oito dígitos; zerado e truncado não são NCM. */
    static String norm(String raw) {
        if (raw == null) return "";
        String so = raw.replaceAll("[^0-9]", "");
        return (so.length() == 8 && !"00000000".equals(so)) ? so : "";
    }

    private Map<String, Integer> carregarMapa(Connection my) throws MigracaoException {
        Map<String, Integer> mapa = new HashMap<String, Integer>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, codigo FROM lc_sistemas.ncm");
            while (rs.next()) {
                String c = rs.getString(2);
                if (c != null && !c.trim().isEmpty() && !mapa.containsKey(c.trim()))
                    mapa.put(c.trim(), Integer.valueOf(rs.getInt(1)));
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo lc_sistemas.ncm: " + e.getMessage(), e);
        } finally { close(rs); close(st); }
        return mapa;
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.ncm WHERE id > " + NCM_FIXOS, "rollback ncm");
    }
}

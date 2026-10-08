package br.com.lcsistemas.syspdv.hera.step;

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

/**
 * HERA ({@code produotos.codigoNCM}) &rarr; {@code lc_sistemas.ncm}.
 *
 * <p>SCRIPT: o NCM também mora no produto. Entra o valor distinto com 8 dígitos; alíquotas
 * e vigências ficam zeradas, que é como o LC recebe NCM de migração. Na base de referência
 * são 128 NCMs distintos e <b>todos</b> os 891 produtos têm o seu.
 *
 * <p>Deixa {@code ctx["mapaNcmHera"]} (ncm &rarr; ncm.id) para o {@link HeraProdutoStep}.
 */
public class HeraNcmStep extends StepBase {

    private static final int NCM_FIXOS = 1;
    static final String CHAVE_MAPA = "mapaNcmHera";

    @Override public String getNome() { return "NcmStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection or = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.ncm WHERE id > " + NCM_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.ncm AUTO_INCREMENT = " + (NCM_FIXOS + 1),
                   "reset AI ncm");

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        int ins = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = or.createStatement();
            rs = st.executeQuery("SELECT DISTINCT codigoNCM FROM " + HeraUtil.SCHEMA + ".produotos");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.ncm(codigo, ex, descricao, aliquota_nacional, "
                + "aliquota_internacional, aliquota_estadual, aliquota_municipal, "
                + "vigenciainicio, vigenciafim, chave, versao, ativo) "
                + "VALUES (?, '', '', 0, 0, 0, 0, NULL, NULL, '', '', 1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String ncm = norm(rs.getString(1));
                if (ncm.isEmpty() || mapa.containsKey(ncm)) continue;
                try {
                    pst.setString(1, ncm);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(ncm, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "ncm " + ncm + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo o NCM de produotos: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(CHAVE_MAPA, mapa);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    /** SCRIPT: {@code length(codigoncm)=8 and codigoncm>0}. */
    static String norm(String raw) {
        String v = raw == null ? "" : raw.trim().replaceAll("[^0-9]", "");
        return (v.length() == 8 && !"00000000".equals(v)) ? v : "";
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.ncm WHERE id > " + NCM_FIXOS,
                   "rollback ncm");
    }
}

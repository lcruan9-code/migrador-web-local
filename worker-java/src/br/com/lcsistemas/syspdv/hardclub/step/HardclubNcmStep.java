package br.com.lcsistemas.syspdv.hardclub.step;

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
 * HARDCLUB {@code cadprod.CLFISCAL} → {@code lc_sistemas.ncm}.
 *
 * <p>O NCM mora no {@code CLFISCAL} ("classificação fiscal"). Só entra o de 8 dígitos
 * (12.661 produtos, 407 valores); {@code "NC"} (552) e os de 7/9/10 dígitos (126) ficam sem
 * NCM. A origem não tem CEST — não há step de CEST.
 */
public class HardclubNcmStep extends StepBase {

    private static final int NCM_FIXOS = 1;
    static final String CHAVE_MAPA = "mapaNcmHardclub";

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
            rs = st.executeQuery("SELECT DISTINCT TRIM(CLFISCAL) AS NCM FROM "
                + HcUtil.schema(ctx, or) + ".cadprod ORDER BY NCM");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.ncm(codigo, ex, descricao, aliquota_nacional, "
                + "aliquota_internacional, aliquota_estadual, aliquota_municipal, "
                + "vigenciainicio, vigenciafim, chave, versao, ativo) "
                + "VALUES (?, '', '', 0, 0, 0, 0, NULL, NULL, '', '', 1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String codigo = HcUtil.ncm(rs.getString("NCM"));
                if (codigo.isEmpty() || mapa.containsKey(codigo)) continue;
                try {
                    pst.setString(1, codigo);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(codigo, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "ncm " + codigo + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo CLFISCAL: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(CHAVE_MAPA, mapa);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.ncm WHERE id > " + NCM_FIXOS, "rollback ncm");
    }
}

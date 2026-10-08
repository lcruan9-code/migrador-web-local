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
 * HERA ({@code produotos.codigoCEST}) &rarr; {@code lc_sistemas.cest}.
 *
 * <p>SCRIPT: o CEST mora no próprio produto, não em tabela de apoio — entra o valor distinto
 * com 7 dígitos, sem NCM amarrado ({@code '00000000'}). Na base de referência são 134 CESTs
 * distintos para 701 produtos.
 *
 * <p>Deixa {@code ctx["mapaCestHera"]} (cest &rarr; cest.id) para o {@link HeraProdutoStep}.
 */
public class HeraCestStep extends StepBase {

    /** Quantos registros fixos o LC já traz na tabela. */
    private static final int CEST_FIXOS = 1;
    static final String CHAVE_MAPA = "mapaCestHera";
    /** Sem CEST amarrado a NCM: o script grava este marcador. */
    private static final String NCM_VAZIO = "00000000";

    @Override public String getNome() { return "CestStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection or = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cest WHERE id > " + CEST_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.cest AUTO_INCREMENT = " + (CEST_FIXOS + 1),
                   "reset AI cest");

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        int ins = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = or.createStatement();
            rs = st.executeQuery("SELECT DISTINCT codigoCEST FROM " + HeraUtil.SCHEMA + ".produotos");

            pst = prepararInsert(my, "INSERT INTO lc_sistemas.cest(cest, ncm, descricao) "
                + "VALUES (?, '" + NCM_VAZIO + "', '')", Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String cest = norm(rs.getString(1));
                if (cest.isEmpty() || mapa.containsKey(cest)) continue;
                try {
                    pst.setString(1, cest);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(cest, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "cest " + cest + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo o CEST de produotos: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(CHAVE_MAPA, mapa);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    /** SCRIPT: {@code length(codigocest)=7 and codigocest>0} — zerado não é CEST. */
    static String norm(String raw) {
        String v = raw == null ? "" : raw.trim().replaceAll("[^0-9]", "");
        return (v.length() == 7 && !"0000000".equals(v)) ? v : "";
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cest WHERE id > " + CEST_FIXOS,
                   "rollback cest");
    }
}

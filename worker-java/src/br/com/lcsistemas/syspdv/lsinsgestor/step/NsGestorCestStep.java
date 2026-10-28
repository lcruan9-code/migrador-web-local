package br.com.lcsistemas.syspdv.lsinsgestor.step;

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
 * LSI NS GESTOR ({@code PRODUTO.CEST}) → {@code lc_sistemas.cest}.
 *
 * <p>24 CESTs distintos na base de referência, todos com 7 dígitos; 11 produtos estão sem
 * CEST. A coluna {@code ncm} do destino entra zerada de propósito: a origem não liga CEST
 * a NCM no cadastro, e inventar esse vínculo criaria tributação errada.
 */
public class NsGestorCestStep extends StepBase {

    /** Linhas fixas do LC na tabela cest (contrato, seção 2). */
    private static final int FIXAS = 1;

    /** Chave do mapa CEST → cest.id. */
    static final String MAPA = "mapaCestNsGestor";

    @Override public String getNome() { return "CestStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cest WHERE id > " + FIXAS);
        execIgnore(my, "ALTER TABLE lc_sistemas.cest AUTO_INCREMENT = " + (FIXAS + 1),
                   "reset AI cest");

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        int ins = 0, err = 0;

        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            // tamTexto/trimSql: o mesmo step atende Firebird e SQL Server (ver StepBase).
            rs = st.executeQuery(
                "SELECT DISTINCT CEST FROM " + NsGestorProdutoStep.TABELA
              + " WHERE CEST IS NOT NULL AND "
              + tamTexto(ctx, trimSql(ctx, "CEST")) + " = 7");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cest(cest, ncm, descricao) VALUES (?, '00000000', '')",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String cest = NsGestorUtil.soDigitos(NsGestorUtil.txt(rs, "CEST"));
                if (cest.length() != 7) continue;

                try {
                    pst.setString(1, fit(cest, 9));
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(cest, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[" + getNome() + "] cest=" + cest + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cest=" + cest + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo CEST: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(MAPA, mapa);
        LOG.info("[" + getNome() + "] CESTs distintos: " + mapa.size());
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cest WHERE id > " + FIXAS,
                   "rollback NsGestorCestStep");
    }
}

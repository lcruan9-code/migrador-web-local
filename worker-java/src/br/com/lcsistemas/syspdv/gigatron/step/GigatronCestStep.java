package br.com.lcsistemas.syspdv.gigatron.step;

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
 * GIGATRON ({@code PRODUTOS.COD_CEST}) → {@code lc_sistemas.cest}.
 *
 * <p>São só 4 CESTs distintos nesta base, todos com 7 dígitos — e um deles,
 * {@code 1003600}, cobre 3.117 dos 3.200 produtos. 73 produtos estão sem CEST.
 *
 * <p>A coluna {@code ncm} do destino entra zerada de propósito: a origem não liga CEST a
 * NCM no cadastro do produto, e inventar esse vínculo criaria tributação errada. Quem liga
 * os dois no LC é o grupo de tributação, depois.
 */
public class GigatronCestStep extends StepBase {

    /** Linhas fixas do LC na tabela cest (contrato, seção 2). */
    private static final int FIXAS = 1;

    /** Chave do mapa COD_CEST → cest.id, consumido pelo ProdutoStep. */
    static final String MAPA = "mapaCestGigatron";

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
            rs = st.executeQuery(
                "SELECT DISTINCT COD_CEST FROM " + GigatronProdutoStep.TABELA + " "
              + "WHERE COD_CEST IS NOT NULL AND CHAR_LENGTH(TRIM(COD_CEST)) = 7");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cest(cest, ncm, descricao) VALUES (?, '00000000', '')",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String cest = GigatronUtil.soDigitos(GigatronUtil.txt(rs, "COD_CEST"));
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
            throw new MigracaoException(getNome(), "Erro lendo COD_CEST: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(MAPA, mapa);
        LOG.info("[" + getNome() + "] CESTs distintos: " + mapa.size());
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cest WHERE id > " + FIXAS,
                   "rollback GigatronCestStep");
    }
}

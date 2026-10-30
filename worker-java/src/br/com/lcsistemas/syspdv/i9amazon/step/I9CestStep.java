package br.com.lcsistemas.syspdv.i9amazon.step;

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
 * I9 ({@code cad_produto.cest}) → {@code lc_sistemas.cest}.
 *
 * <p>88 valores distintos na base de referência, 2.266 produtos com CEST de 7 dígitos e
 * 13.055 sem nenhum.
 *
 * <p>A coluna {@code ncm} do destino entra zerada de propósito: a origem não liga CEST a
 * NCM no cadastro do produto, e inventar esse vínculo criaria tributação errada.
 */
public class I9CestStep extends StepBase {

    /** Linhas fixas do LC na tabela cest (contrato, seção 2). */
    private static final int FIXAS = 1;

    /** Chave do mapa {@code cest (7 dígitos) → cest.id}. */
    static final String MAPA = "mapaCestI9";

    @Override public String getNome() { return "CestStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cest WHERE id > " + FIXAS);
        execIgnore(my, "ALTER TABLE lc_sistemas.cest AUTO_INCREMENT = " + (FIXAS + 1),
                   "reset AI cest");

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        Set<String> vistos = new HashSet<String>();
        int ins = 0, err = 0;

        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery("SELECT DISTINCT cest FROM " + I9Produtos.TABELA
                               + " WHERE cest IS NOT NULL AND cest <> ''");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cest(cest, ncm, descricao) VALUES (?, '00000000', '')",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String cest = I9Util.soDigitos(rs.getString("cest"));
                if (cest.length() != 7 || !vistos.add(cest)) continue;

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
        LOG.info("[" + getNome() + "] CESTs distintos: " + ins);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cest WHERE id > " + FIXAS,
                   "rollback I9CestStep");
    }
}

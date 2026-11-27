package br.com.lcsistemas.syspdv.sysala.step;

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
 * SYS ALA ({@code sys_produto.prod_cod_cest}, descrito pelo {@code sys_cest}) &rarr;
 * {@code lc_sistemas.cest}.
 *
 * <p>Mesma regra do NCM: entra só o CEST que algum produto usa, não as 1.063 linhas da tabela
 * oficial embutida no sistema.
 *
 * <p>Medido na base de referência em 27/11/2026: {@code prod_cod_cest} está preenchido em
 * <b>18.536 dos 35.619 produtos</b> — ao contrário do NCM, aqui a metade do catálogo não tem
 * CEST, e isso é fiel à origem. Produto sem CEST chega com {@code id_cest} nulo.
 */
public class SysAlaCestStep extends StepBase {

    private static final int CEST_FIXOS = 1;

    @Override public String getNome() { return "CestStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cest WHERE id > " + CEST_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.cest AUTO_INCREMENT = " + (CEST_FIXOS + 1),
                   "reset AI cest");

        int ins = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(
                "SELECT TRIM(p.prod_cod_cest) AS cest, MAX(c.cest_descricao) AS descricao"
                + "  FROM sys_produto p"
                + "  LEFT JOIN sys_cest c ON TRIM(c.cest_codigo_cest) = TRIM(p.prod_cod_cest)"
                + " WHERE p.prod_cod_cest IS NOT NULL AND TRIM(p.prod_cod_cest) <> ''"
                + " GROUP BY TRIM(p.prod_cod_cest)");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cest(cest, ncm, descricao) VALUES (?, '00000000', ?)");

            Set<String> vistos = new HashSet<String>();
            while (rs.next()) {
                String cest = SysAlaUtil.cest(SysAlaUtil.txt(rs, "cest"));
                if (cest.isEmpty() || !vistos.add(cest)) continue;
                try {
                    pst.setString(1, cest);
                    pst.setString(2, fit(SysAlaUtil.txt(rs, "descricao"), 255));
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "cest " + cest + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(),
                "Erro lendo sys_produto.prod_cod_cest: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[SysAlaCestStep] " + ins + " CEST usado(s) pelo catalogo.");

        ctx.setMapaCest(carregarMapa(my));
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    private Map<String, Integer> carregarMapa(Connection my) throws MigracaoException {
        Map<String, Integer> mapa = new HashMap<String, Integer>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, cest FROM lc_sistemas.cest");
            while (rs.next()) {
                String c = rs.getString(2);
                if (c != null && !c.trim().isEmpty() && !mapa.containsKey(c.trim())) {
                    mapa.put(c.trim(), Integer.valueOf(rs.getInt(1)));
                }
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(),
                "Erro lendo lc_sistemas.cest: " + e.getMessage(), e);
        } finally { close(rs); close(st); }
        return mapa;
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.cest WHERE id > " + CEST_FIXOS, "rollback cest");
    }
}

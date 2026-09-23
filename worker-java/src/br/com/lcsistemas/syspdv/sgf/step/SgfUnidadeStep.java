package br.com.lcsistemas.syspdv.sgf.step;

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
 * SGF ({@code TABEST1.UNIDADE}) → {@code lc_sistemas.unidade}.
 *
 * <p>SCRIPT SERVSIC: as 36 unidades de fábrica do LC ficam; da origem entram só as que ainda
 * não existem lá, com {@code fator_conversao = 1.000}. O {@code update ... replace(unidade,
 * '.', '')} do script vira a limpeza aqui — a origem do worker é somente-leitura.
 *
 * <p>Nesta base são 12 unidades: UN (14.293), CX, FR, TB, PC, EN, DZ, SC, BR, CJ, PR e KG.
 */
public class SgfUnidadeStep extends StepBase {

    private static final int UNIDADES_FIXAS = 36;

    @Override public String getNome() { return "UnidadeStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.unidade WHERE id > " + UNIDADES_FIXAS);
        execIgnore(my, "ALTER TABLE lc_sistemas.unidade AUTO_INCREMENT = " + (UNIDADES_FIXAS + 1),
                   "reset AI unidade");

        Map<String, Integer> existentes = carregarMapa(my);

        int ins = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT DISTINCT UNIDADE FROM TABEST1");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.unidade(descricao, nome, fator_conversao, "
                + "datahora_alteracao, ativo) VALUES (?, ?, 1.000, NOW(), 1)");

            Set<String> vistos = new HashSet<String>();
            while (rs.next()) {
                String u = norm(rs.getString(1));
                if (u.isEmpty() || !vistos.add(u) || existentes.containsKey(u)) continue;
                try {
                    pst.setString(1, fit(u, 10));
                    pst.setString(2, fit(u, 30));
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "unidade " + u + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo TABEST1.UNIDADE: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.setMapaUnidade(carregarMapa(my));
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    /** SCRIPT: sem ponto, sem espaço nas pontas, comparação em maiúscula. */
    static String norm(String raw) {
        return raw == null ? "" : raw.replace(".", "").trim().toUpperCase();
    }

    private Map<String, Integer> carregarMapa(Connection my) throws MigracaoException {
        Map<String, Integer> mapa = new HashMap<String, Integer>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, descricao FROM lc_sistemas.unidade");
            while (rs.next()) {
                String d = norm(rs.getString(2));
                if (!d.isEmpty() && !mapa.containsKey(d)) mapa.put(d, rs.getInt(1));
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo lc_sistemas.unidade: " + e.getMessage(), e);
        } finally { close(rs); close(st); }
        return mapa;
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.unidade WHERE id > " + UNIDADES_FIXAS, "rollback unidade");
    }
}

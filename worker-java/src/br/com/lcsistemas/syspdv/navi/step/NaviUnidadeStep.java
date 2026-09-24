package br.com.lcsistemas.syspdv.navi.step;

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
 * NAVI ({@code prod_unidade}) → {@code lc_sistemas.unidade}.
 *
 * <p>SCRIPT: entra a {@code descricao} que ainda não existe na unidade do LC
 * ({@code where descricao not in (select descricao from lc_sistemas.unidade)}); o produto casa
 * por {@code produto.id_prod_unidade = prod_unidade.id_prod_unidade}.
 *
 * <p>Deixa {@code ctx["mapaUnidadeNavi"]} ({@code id_prod_unidade → unidade.id}) para o produto —
 * o mapa por descrição do contexto não serve aqui, porque a origem casa por id, não por texto.
 */
public class NaviUnidadeStep extends StepBase {

    /** As 36 unidades que já vêm no banco novo do LC. */
    private static final int UNIDADES_FIXAS = 36;

    public static final String CHAVE_MAPA = "mapaUnidadeNavi";

    @Override public String getNome() { return "UnidadeStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection sq = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.unidade WHERE id > " + UNIDADES_FIXAS);
        execIgnore(my, "ALTER TABLE lc_sistemas.unidade AUTO_INCREMENT = " + (UNIDADES_FIXAS + 1),
                   "reset AI unidade");

        Map<String, Integer> existentes = carregarMapa(my);
        Map<String, Integer> porId = new HashMap<String, Integer>();

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = sq.createStatement();
            rs = st.executeQuery(
                "SELECT id_prod_unidade, descricao, data_hora_deletado FROM prod_unidade");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.unidade(descricao, nome, fator_conversao, "
                + "datahora_alteracao, ativo) VALUES (?, '', 1, NOW(), 1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String chave = NaviUtil.txt(rs.getString("id_prod_unidade"));
                String desc  = norm(rs.getString("descricao"));
                if (chave.isEmpty() || desc.isEmpty()) { ign++; continue; }

                Integer id = existentes.get(desc);
                if (id == null) {
                    try {
                        pst.setString(1, fit(desc, 10));
                        pst.executeUpdate();
                        ResultSet gk = pst.getGeneratedKeys();
                        if (gk.next()) id = Integer.valueOf(gk.getInt(1));
                        close(gk);
                        if (id != null) existentes.put(desc, id);
                        ins++;
                    } catch (SQLException e) {
                        guardarAmostraErro(ctx, "unidade " + desc + " -> " + e.getMessage());
                        err++;
                        continue;
                    }
                }
                if (id != null) porId.put(chave, id);
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo prod_unidade: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(CHAVE_MAPA, porId);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** Comparação com o que já existe no LC: sem espaço nas pontas, em maiúscula. */
    static String norm(String raw) {
        return raw == null ? "" : raw.trim().toUpperCase();
    }

    private Map<String, Integer> carregarMapa(Connection my) throws MigracaoException {
        Map<String, Integer> mapa = new HashMap<String, Integer>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, descricao FROM lc_sistemas.unidade");
            while (rs.next()) {
                String d = norm(rs.getString(2));
                if (!d.isEmpty() && !mapa.containsKey(d)) mapa.put(d, Integer.valueOf(rs.getInt(1)));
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

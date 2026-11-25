package br.com.lcsistemas.syspdv.erpretaguarda.step;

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
 * ERP RETAGUARDA ({@code PRODUTO.UNIDADE}) &rarr; {@code lc_sistemas.unidade}.
 *
 * <p>Não há tabela de unidade utilizável na origem (a {@code UNIDADE} tem 1 linha): a unidade é
 * texto dentro do produto. As 36 unidades que o LC já traz são <b>reaproveitadas</b>; só entra o
 * que não existe lá.
 *
 * <p>Na base de referência é 'UN' nos 2.475 produtos — nada é inserido, o step existe para montar
 * o mapa. A normalização do lixo de cadastro está em {@link ErpRetUtil#unidade(String)}.
 *
 * <p>Deixa {@code ctx["mapaUnidadeErpRet"]} (unidade normalizada &rarr; {@code unidade.id}).
 */
public class ErpRetUnidadeStep extends StepBase {

    private static final int UNIDADES_FIXAS = 36;

    public static final String CHAVE_MAPA = ErpRetUtil.MAPA_UNIDADE;

    @Override public String getNome() { return "UnidadeStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.unidade WHERE id > " + UNIDADES_FIXAS);
        execIgnore(my, "ALTER TABLE lc_sistemas.unidade AUTO_INCREMENT = " + (UNIDADES_FIXAS + 1),
                   "reset AI unidade");

        Map<String, Integer> mapa = carregarExistentes(my);
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT DISTINCT UNIDADE FROM PRODUTO");
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.unidade(descricao, nome, fator_conversao, "
                + "datahora_alteracao, ativo) VALUES (?, '', 1.000, NOW(), '1')",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String u = ErpRetUtil.unidade(ErpRetUtil.txt(rs, "UNIDADE"));
                if (u.isEmpty() || mapa.containsKey(u)) { ign++; continue; }
                try {
                    pst.setString(1, fit(u, 10));
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(u, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "unidade " + u + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo PRODUTO.UNIDADE: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(CHAVE_MAPA, mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    private Map<String, Integer> carregarExistentes(Connection my) throws MigracaoException {
        Map<String, Integer> mapa = new HashMap<String, Integer>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, descricao FROM lc_sistemas.unidade");
            while (rs.next()) {
                String d = rs.getString(2) == null ? "" : rs.getString(2).trim().toUpperCase();
                if (!d.isEmpty() && !mapa.containsKey(d)) mapa.put(d, Integer.valueOf(rs.getInt(1)));
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(),
                "Erro lendo lc_sistemas.unidade: " + e.getMessage(), e);
        } finally { close(rs); close(st); }
        return mapa;
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.unidade WHERE id > " + UNIDADES_FIXAS, "rollback unidade");
    }
}

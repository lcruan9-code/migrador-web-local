package br.com.lcsistemas.syspdv.datacaixa.step;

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
 * DATACAIXA ({@code ITENS.UNIDADE}) &rarr; {@code lc_sistemas.unidade}.
 *
 * <p>SCRIPT: a unidade é texto dentro do item, não tabela de apoio. Entra o valor distinto que
 * o LC ainda não tem; o produto aponta para a unidade existente quando já houver.
 *
 * <p>Deixa {@code ctx["mapaUnidadeDc"]} (sigla em maiúsculas &rarr; unidade.id).
 */
public class DcUnidadeStep extends StepBase {

    /** Unidades que o LC já traz na instalação. */
    private static final int UNIDADE_FIXAS = 36;
    static final String CHAVE_MAPA = "mapaUnidadeDc";

    @Override public String getNome() { return "UnidadeStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.unidade WHERE id > " + UNIDADE_FIXAS);
        execIgnore(my, "ALTER TABLE lc_sistemas.unidade AUTO_INCREMENT = " + (UNIDADE_FIXAS + 1),
                   "reset AI unidade");

        Map<String, Integer> mapa = carregarExistentes(my);
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT DISTINCT UNIDADE FROM ITENS");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.unidade(descricao, nome, fator_conversao, "
                + "datahora_alteracao, ativo) VALUES (?, '', 1.000, NOW(), 1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String sigla = DcUtil.txt(rs.getString(1));
                if (sigla.isEmpty()) { ign++; continue; }
                if (mapa.containsKey(sigla.toUpperCase())) continue;
                try {
                    pst.setString(1, fit(sigla, 10));
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(sigla.toUpperCase(), Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "unidade " + sigla + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo ITENS.UNIDADE: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(CHAVE_MAPA, mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    private Map<String, Integer> carregarExistentes(Connection my) {
        Map<String, Integer> mapa = new HashMap<String, Integer>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, descricao FROM lc_sistemas.unidade");
            while (rs.next()) {
                String d = rs.getString(2);
                if (d == null) continue;
                String chave = d.trim().toUpperCase();
                if (!chave.isEmpty()) mapa.putIfAbsent(chave, Integer.valueOf(rs.getInt(1)));
            }
        } catch (SQLException e) {
            LOG.warning("[DcUnidadeStep] lendo unidade: " + e.getMessage());
        } finally { close(rs); close(st); }
        return mapa;
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.unidade WHERE id > " + UNIDADE_FIXAS, "rollback unidade");
    }
}

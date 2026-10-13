package br.com.lcsistemas.syspdv.neopdv.step;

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
 * NEOPDV ({@code PRODUTO.UNIDADE}) &rarr; {@code lc_sistemas.unidade}.
 *
 * <p>Não existe tabela de unidade no NEOPDV: a unidade é texto livre dentro do produto.
 * SCRIPT: entram as distintas que ainda não existem no LC. No banco de referência são duas
 * (UN em 832 produtos, KG em 1).
 *
 * <p>Deixa {@code ctx["mapaUnidadeNeo"]} (DESCRICAO em maiúsculas &rarr; unidade.id), incluindo
 * as que o LC já trazia de fábrica — senão o produto com unidade padrão ficaria sem ligação.
 */
public class NeoUnidadeStep extends StepBase {

    /** Unidades que o LC já traz na instalação. */
    private static final int UNIDADE_FIXAS = 36;
    static final String CHAVE_MAPA = "mapaUnidadeNeo";

    @Override public String getNome() { return "UnidadeStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.unidade WHERE id > " + UNIDADE_FIXAS);
        execIgnore(my, "ALTER TABLE lc_sistemas.unidade AUTO_INCREMENT = " + (UNIDADE_FIXAS + 1),
                   "reset AI unidade");

        Map<String, Integer> mapa = carregarExistentes(my);
        int ins = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT DISTINCT CAST(UNIDADE AS VARCHAR(10) CHARACTER SET OCTETS) AS UNIDADE "
                + "FROM PRODUTO WHERE UNIDADE IS NOT NULL AND TRIM(UNIDADE) <> ''");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.unidade(descricao, nome, fator_conversao, "
                + "datahora_alteracao, ativo) VALUES (?, '', 1.000, NOW(), 1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String u = octets(rs, "UNIDADE").toUpperCase();
                if (u.isEmpty() || mapa.containsKey(u)) continue;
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
            throw new MigracaoException(getNome(), "Erro lendo UNIDADE: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(CHAVE_MAPA, mapa);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    /** As unidades de fábrica do LC entram no mapa para o produto achar ligação. */
    private Map<String, Integer> carregarExistentes(Connection my) throws MigracaoException {
        Map<String, Integer> m = new HashMap<String, Integer>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, descricao FROM lc_sistemas.unidade");
            while (rs.next()) {
                String d = NeoUtil.txt(rs.getString(2)).toUpperCase();
                if (!d.isEmpty()) m.put(d, Integer.valueOf(rs.getInt(1)));
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo unidade: " + e.getMessage(), e);
        } finally { close(rs); close(st); }
        return m;
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.unidade WHERE id > " + UNIDADE_FIXAS, "rollback unidade");
    }
}

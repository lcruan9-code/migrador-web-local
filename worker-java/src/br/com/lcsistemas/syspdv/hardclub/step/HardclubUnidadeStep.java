package br.com.lcsistemas.syspdv.hardclub.step;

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
 * HARDCLUB {@code unidades} → {@code lc_sistemas.unidade}, reaproveitando as 36 do LC.
 *
 * <p>As 10 da origem (CX, DZ, KG, KT, MT, PT, RL, TB, UN, VD) são casadas pela sigla com as
 * que o LC já traz; só a que faltar é criada. 14 produtos têm {@code COD_UNIDADE} lixo
 * ({@code "."} em 9, {@code "]"} em 5) — fora do cadastro, esses ficam sem unidade (NULL)
 * e o AjustePosMigracao põe a padrão. Não se cria unidade "." no LC.
 */
public class HardclubUnidadeStep extends StepBase {

    private static final int UNIDADE_FIXAS = 36;
    static final String CHAVE_MAPA = "mapaUnidadeHardclub";

    @Override public String getNome() { return "UnidadeStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection or = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.unidade WHERE id > " + UNIDADE_FIXAS);
        execIgnore(my, "ALTER TABLE lc_sistemas.unidade AUTO_INCREMENT = " + (UNIDADE_FIXAS + 1),
                   "reset AI unidade");

        Map<String, Integer> mapa = carregarExistentes(my);
        int jaExistiam = mapa.size();
        int ins = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = or.createStatement();
            rs = st.executeQuery("SELECT DISTINCT TRIM(COD_UNIDADE) AS SIGLA, DES_UNIDADE FROM "
                + HcUtil.schema(ctx, or) + ".unidades ORDER BY SIGLA");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.unidade(descricao, nome, fator_conversao, "
                + "datahora_alteracao, ativo) VALUES (?, ?, 1.000, NOW(), 1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String sigla = HcUtil.txt(rs.getString("SIGLA")).toUpperCase();
                // Sigla sem letra ("." e "]") não é unidade.
                if (!sigla.matches(".*[A-Z].*") || mapa.containsKey(sigla)) continue;
                try {
                    pst.setString(1, fit(sigla, 10));
                    pst.setString(2, fit(HcUtil.txt(rs.getString("DES_UNIDADE")).toUpperCase(), 30));
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(sigla, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "unidade " + sigla + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo unidades: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[HardclubUnidadeStep] " + jaExistiam + " unidades ja existiam no LC, "
            + ins + " criadas.");
        ctx.put(CHAVE_MAPA, mapa);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    private Map<String, Integer> carregarExistentes(Connection my) {
        Map<String, Integer> mapa = new HashMap<String, Integer>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, descricao FROM lc_sistemas.unidade ORDER BY id");
            while (rs.next()) {
                String chave = HcUtil.txt(rs.getString(2)).toUpperCase();
                if (!chave.isEmpty() && !mapa.containsKey(chave)) {
                    mapa.put(chave, Integer.valueOf(rs.getInt(1)));
                }
            }
        } catch (SQLException e) {
            LOG.warning("[HardclubUnidadeStep] lendo unidade: " + e.getMessage());
        } finally { close(rs); close(st); }
        return mapa;
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.unidade WHERE id > " + UNIDADE_FIXAS, "rollback unidade");
    }
}

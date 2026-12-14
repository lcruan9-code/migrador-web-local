package br.com.lcsistemas.syspdv.rcafarma.step;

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
 * RCA FARMA {@code dbo.ProdutoUnidade} -> {@code lc_sistemas.unidade}, reaproveitando as
 * 36 que o LC ja' traz.
 *
 * <p>MEDIDO: a origem tem 9 unidades (UN, KG, MT, LT, M3, M2, MIL, CX, PAC). Casadas pela
 * sigla com as do LC, so' a que faltar e' criada — senao o operador acabaria com "UN"
 * repetido na lista do cadastro.
 *
 * <p>O mapa publicado e' {@code idProdutoUnidade -> unidade.id}, porque e' por esse id
 * (char(10)) que {@code dbo.Produto} aponta para a unidade, nao pela sigla.
 */
public class RcaFarmaUnidadeStep extends StepBase {

    private static final int UNIDADE_FIXAS = 36;
    static final String CHAVE_MAPA = "mapaUnidadeRcaFarma";

    @Override public String getNome() { return "UnidadeStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection or = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.unidade WHERE id > " + UNIDADE_FIXAS);
        execIgnore(my, "ALTER TABLE lc_sistemas.unidade AUTO_INCREMENT = " + (UNIDADE_FIXAS + 1),
                   "reset AI unidade");

        Map<String, Integer> porSigla = carregarExistentes(my);
        int jaExistiam = porSigla.size();
        Map<String, Integer> mapa = new HashMap<String, Integer>();

        int ins = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = or.createStatement();
            rs = st.executeQuery("SELECT idProdutoUnidade, Descricao, Unidade FROM "
                + RcaUtil.SCHEMA + ".ProdutoUnidade ORDER BY idProdutoUnidade");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.unidade(descricao, nome, fator_conversao, "
                + "datahora_alteracao, ativo) VALUES (?, ?, 1.000, NOW(), 1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String id    = RcaUtil.txt(rs.getString("idProdutoUnidade"));
                String sigla = RcaUtil.txt(rs.getString("Unidade")).toUpperCase();
                String nome  = RcaUtil.txt(rs.getString("Descricao")).toUpperCase();
                if (id.isEmpty() || sigla.isEmpty()) { contarIgnorados(ctx, 1); continue; }

                Integer idLc = porSigla.get(sigla);
                if (idLc == null) {
                    try {
                        pst.setString(1, fit(sigla, 10));
                        pst.setString(2, fit(nome, 30));
                        pst.executeUpdate();
                        ResultSet gk = pst.getGeneratedKeys();
                        if (gk.next()) idLc = Integer.valueOf(gk.getInt(1));
                        close(gk);
                        if (idLc != null) porSigla.put(sigla, idLc);
                        ins++;
                    } catch (SQLException e) {
                        guardarAmostraErro(ctx, "unidade " + sigla + " -> " + e.getMessage());
                        err++;
                    }
                }
                if (idLc != null) mapa.put(id, idLc);
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo dbo.ProdutoUnidade: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[RcaFarmaUnidadeStep] " + jaExistiam + " unidades ja' existiam no LC, "
            + ins + " criadas, " + mapa.size() + " da origem mapeadas.");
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
                String chave = RcaUtil.txt(rs.getString(2)).toUpperCase();
                if (!chave.isEmpty() && !mapa.containsKey(chave)) {
                    mapa.put(chave, Integer.valueOf(rs.getInt(1)));
                }
            }
        } catch (SQLException e) {
            LOG.warning("[RcaFarmaUnidadeStep] lendo unidade: " + e.getMessage());
        } finally { close(rs); close(st); }
        return mapa;
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.unidade WHERE id > " + UNIDADE_FIXAS,
            "rollback RcaFarmaUnidadeStep");
    }
}

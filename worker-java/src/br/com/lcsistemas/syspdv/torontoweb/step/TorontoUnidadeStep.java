package br.com.lcsistemas.syspdv.torontoweb.step;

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
 * TORONTO WEB (MySQL {@code unidade}) → {@code lc_sistemas.unidade}.
 *
 * <p>A sigla está em {@code mnemonico} e a chave é {@code sr_recno} — é por
 * {@code produto.IDUnidade = unidade.sr_recno} que o produto aponta.
 *
 * <p><b>MEDIDO em 16/12/2026:</b> 92 unidades na origem, mas só <b>28 em uso</b> pelos
 * 1.079 produtos, nenhuma sem correspondência e nenhum produto com {@code IDUnidade} nulo.
 * Por isso só migramos as usadas: as outras 64 são lixo do cadastro e entupiriam a tela.
 *
 * <p>As 36 unidades que o LC já traz de fábrica ficam: o que já existe por sigla é
 * REAPROVEITADO, não duplicado.
 */
public class TorontoUnidadeStep extends StepBase {

    /** Quantas unidades o LC traz de fábrica — abaixo disto não se apaga. */
    private static final int FIXAS = 36;

    @Override public String getNome() { return "UnidadeStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection or = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.unidade WHERE id > " + FIXAS);
        execIgnore(my, "ALTER TABLE lc_sistemas.unidade AUTO_INCREMENT = "
            + (FIXAS + 1), "reset AI unidade");

        Map<String, Integer> jaExiste = unidadesDoDestino(my);
        Map<Integer, Integer> mapa = new HashMap<Integer, Integer>();

        int ins = 0, reusadas = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = or.createStatement();
            // Só as unidades que algum produto usa de verdade.
            rs = st.executeQuery(
                "SELECT u.sr_recno, u.mnemonico, u.Descricao"
              + " FROM unidade u"
              + " WHERE u.sr_recno IN (SELECT DISTINCT p.IDUnidade FROM produto p"
              + "                      WHERE p.IDUnidade IS NOT NULL)");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.unidade(descricao, nome, fator_conversao,"
              + " datahora_alteracao, ativo) VALUES (?,?,1.000,CURRENT_TIMESTAMP,1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                int origem = rs.getInt(1);
                String sigla = TorontoUtil.s(rs.getString(2)).toUpperCase();
                String nome  = TorontoUtil.s(rs.getString(3));
                if (sigla.isEmpty()) { ign++; continue; }

                Integer existente = jaExiste.get(sigla);
                if (existente != null) {
                    mapa.put(Integer.valueOf(origem), existente);
                    reusadas++;
                    continue;
                }
                try {
                    pst.setString(1, fit(sigla, 10));
                    pst.setString(2, fit(nome, 50));
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) {
                        Integer novo = Integer.valueOf(gk.getInt(1));
                        mapa.put(Integer.valueOf(origem), novo);
                        jaExiste.put(sigla, novo);
                    }
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[" + getNome() + "] sigla=" + sigla + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "unidade " + sigla + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo unidade: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put("mapaUnidadeToronto", mapa);
        LOG.info("[" + getNome() + "] inseridas=" + ins + " reaproveitadas=" + reusadas
               + " (mapa com " + mapa.size() + " unidades)");
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** As unidades que já estão no destino, por sigla em maiúscula. */
    private Map<String, Integer> unidadesDoDestino(Connection my) throws MigracaoException {
        Map<String, Integer> m = new HashMap<String, Integer>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, descricao FROM lc_sistemas.unidade");
            while (rs.next()) {
                String d = TorontoUtil.s(rs.getString(2)).toUpperCase();
                if (!d.isEmpty()) m.put(d, Integer.valueOf(rs.getInt(1)));
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo unidades do destino: "
                + e.getMessage(), e);
        } finally { close(rs); close(st); }
        return m;
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.unidade WHERE id > " + FIXAS, "rollback TorontoUnidadeStep");
    }
}

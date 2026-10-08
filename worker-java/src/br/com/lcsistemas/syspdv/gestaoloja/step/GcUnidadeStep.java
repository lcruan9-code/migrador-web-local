package br.com.lcsistemas.syspdv.gestaoloja.step;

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
 * GESTÃO LOJA / GC ({@code unidade}) &rarr; {@code lc_sistemas.unidade}.
 *
 * <p>SCRIPT: a sigla ({@code abrev_und}) vira a descrição do LC; aqui o nome por extenso
 * ({@code nom_und}) também entra, porque a origem tem ("UN"/"UNIDADE", "CX"/"CAIXA"). Só entra
 * o que o LC ainda não tem — das 19 da base de referência, quase todas já existem na
 * instalação, e o produto aponta para elas.
 *
 * <p>Deixa {@code ctx["mapaUnidadeGc"]} ligando o {@code cod_und} da origem ao id no LC.
 */
public class GcUnidadeStep extends StepBase {

    /** Unidades que o LC já traz na instalação. */
    private static final int UNIDADE_FIXAS = 36;
    static final String CHAVE_MAPA = "mapaUnidadeGc";

    @Override public String getNome() { return "UnidadeStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.unidade WHERE id > " + UNIDADE_FIXAS);
        execIgnore(my, "ALTER TABLE lc_sistemas.unidade AUTO_INCREMENT = " + (UNIDADE_FIXAS + 1),
                   "reset AI unidade");

        Map<String, Integer> existentes = carregarExistentes(my);
        Map<Integer, Integer> porCodigo = new HashMap<Integer, Integer>();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery("SELECT cod_und, abrev_und, nom_und FROM "
                + GcUtil.SCHEMA + ".unidade");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.unidade(descricao, nome, fator_conversao, "
                + "datahora_alteracao, ativo) VALUES (?, ?, 1.000, NOW(), 1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                int cod = rs.getInt("cod_und");
                String sigla = GcUtil.txt(rs.getString("abrev_und"));
                if (sigla.isEmpty()) { ign++; continue; }

                Integer jaTem = existentes.get(sigla.toUpperCase());
                if (jaTem != null) { porCodigo.put(Integer.valueOf(cod), jaTem); continue; }
                try {
                    pst.setString(1, fit(sigla, 10));
                    pst.setString(2, fit(GcUtil.txt(rs.getString("nom_und")), 30));
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) {
                        Integer id = Integer.valueOf(gk.getInt(1));
                        existentes.put(sigla.toUpperCase(), id);
                        porCodigo.put(Integer.valueOf(cod), id);
                    }
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "unidade " + sigla + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo unidade: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(CHAVE_MAPA, porCodigo);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** As unidades que o LC já tem — o produto aponta para elas em vez de duplicar. */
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
            LOG.warning("[GcUnidadeStep] lendo unidade: " + e.getMessage());
        } finally { close(rs); close(st); }
        return mapa;
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.unidade WHERE id > " + UNIDADE_FIXAS, "rollback unidade");
    }
}

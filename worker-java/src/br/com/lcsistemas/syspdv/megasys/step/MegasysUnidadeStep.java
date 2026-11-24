package br.com.lcsistemas.syspdv.megasys.step;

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
 * MEGASYS ({@code UNIDADES}) &rarr; {@code lc_sistemas.unidade}.
 *
 * <p>As 36 unidades que o LC já traz de fábrica são <b>reaproveitadas</b> (casando por
 * {@code descricao} em maiúsculas); só entra o que não existe lá.
 *
 * <p>Na base de referência a tabela tem <b>uma linha só</b> — {@code UND_CODIGO} 1 = 'UN' — e
 * {@code PRODUTOS.PRO_UNID} é 1 nos 10.825 produtos. Ou seja: nada é inserido aqui, o step
 * existe para montar o mapa que o produto usa. A tabela {@code PRODUTOS_UNIDADES} (unidade
 * alternativa com código de barras próprio) também tem 1 linha e fica de fora.
 *
 * <p>Deixa {@code ctx["mapaUnidadeMegasys"]} ({@code UND_CODIGO → unidade.id}).
 */
public class MegasysUnidadeStep extends StepBase {

    private static final int UNIDADES_FIXAS = 36;

    public static final String CHAVE_MAPA = MegasysUtil.MAPA_UNIDADE;

    @Override public String getNome() { return "UnidadeStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.unidade WHERE id > " + UNIDADES_FIXAS);
        execIgnore(my, "ALTER TABLE lc_sistemas.unidade AUTO_INCREMENT = " + (UNIDADES_FIXAS + 1),
                   "reset AI unidade");

        Map<String, Integer> jaExistem = carregarExistentes(my);
        Map<String, Integer> mapa = new HashMap<String, Integer>();

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT UND_CODIGO, UND_NOME, UND_DESCRICAO FROM UNIDADES");
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.unidade(descricao, nome, fator_conversao, "
                + "datahora_alteracao, ativo) VALUES (?, ?, 1.000, NOW(), '1')",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String codigo = MegasysUtil.txt(rs, "UND_CODIGO");
                String sigla = MegasysUtil.upper(rs, "UND_NOME");
                if (sigla.isEmpty() || codigo.isEmpty()) { ign++; continue; }

                Integer jaTem = jaExistem.get(sigla);
                if (jaTem != null) { mapa.put(codigo, jaTem); ign++; continue; }

                try {
                    pst.setString(1, fit(sigla, 10));
                    pst.setString(2, fit(MegasysUtil.txt(rs, "UND_DESCRICAO"), 30));
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) {
                        Integer novo = Integer.valueOf(gk.getInt(1));
                        mapa.put(codigo, novo);
                        jaExistem.put(sigla, novo);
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
            throw new MigracaoException(getNome(), "Erro lendo UNIDADES: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[MegasysUnidadeStep] " + mapa.size() + " unidade(s) mapeada(s), " + ins
            + " inserida(s), " + ign + " reaproveitada(s)/ignorada(s).");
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

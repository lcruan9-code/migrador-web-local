package br.com.lcsistemas.syspdv.supernet.step;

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
 * SUPERNET ({@code supernet_grupos}) &rarr; {@code lc_sistemas.categoria}.
 *
 * <p>A cadeia é a do script do setor: {@code supernet_produtos.grupo} &rarr;
 * {@code supernet_grupos.grupo} &rarr; {@code nomegrupo}. A comissão vem junto, com zero no
 * lugar do nulo.
 *
 * <p><b>Nesta base de referência o step entrega zero, e isso está certo:</b>
 * {@code supernet_grupos} tem 0 linhas e {@code supernet_produtos.grupo} tem um único valor
 * distinto, {@code ''} — o lojista nunca usou categoria. Os 6.269 produtos entram sem categoria
 * e o cliente classifica depois, no LC. O step existe porque a estrutura existe: no próximo
 * cliente SUPERNET que tiver grupos cadastrados, ele migra sem precisar de código novo.
 *
 * <p>Por isso o log imprime quantos produtos apontam para um grupo que não existe na tabela de
 * grupos (contrato §4): é o aviso de que a cadeia quebrou, em vez de um zero silencioso.
 */
public class SupernetCategoriaStep extends StepBase {

    static final String CHAVE_MAPA = "mapaCategoriaSupernet";

    @Override public String getNome() { return "CategoriaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.categoria WHERE id > 1");

        int ins = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(
                "SELECT nomegrupo, MAX(COALESCE(comissao, 0)) AS comissao FROM supernet_grupos "
                + "WHERE " + SnUtil.VIVO + " AND length(trim(COALESCE(nomegrupo, ''))) >= 1 "
                + "GROUP BY nomegrupo ORDER BY nomegrupo");
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.categoria(nome, comissao, pode_gourmet, "
                + "datahora_alteracao, ativo) VALUES (?, ?, 'SIM', CURRENT_TIMESTAMP, 1)");

            Set<String> vistos = new HashSet<String>();
            while (rs.next()) {
                String nome = fit(rs.getString("nomegrupo"), 45);
                if (nome.isEmpty() || !vistos.add(nome.toUpperCase())) continue;
                pst.setString(1, nome);
                pst.setDouble(2, SnUtil.clamp(numBR(rs, "comissao")));
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo supernet_grupos: "
                + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        Map<String, Integer> porNome = new HashMap<String, Integer>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, nome FROM lc_sistemas.categoria");
            while (rm.next()) {
                String n = rm.getString(2);
                if (n != null) porNome.put(n.trim().toUpperCase(), Integer.valueOf(rm.getInt(1)));
            }
        } catch (SQLException e) {
            LOG.warning("[SupernetCategoriaStep] porNome: " + e.getMessage());
        } finally { close(rm); close(sm); }

        // grupo do produto (varchar 4) -> id da categoria no LC
        Map<String, Integer> mapa = new HashMap<String, Integer>();
        Statement sg = null; ResultSet rg = null;
        try {
            sg = pg.createStatement();
            rg = sg.executeQuery("SELECT grupo, nomegrupo FROM supernet_grupos WHERE "
                + SnUtil.VIVO);
            while (rg.next()) {
                String grupo = SnUtil.chave(rg.getString(1));
                Integer id   = porNome.get(fit(rg.getString(2), 45).toUpperCase());
                if (!grupo.isEmpty() && id != null) mapa.put(grupo, id);
            }
        } catch (SQLException e) {
            LOG.warning("[SupernetCategoriaStep] mapa grupo: " + e.getMessage());
        } finally { close(rg); close(sg); }

        ctx.put(CHAVE_MAPA, mapa);
        LOG.info("[SupernetCategoriaStep] inseridas=" + ins + " grupos mapeados=" + mapa.size()
            + "; produtos com grupo fora da tabela de grupos=" + semGrupo(pg, mapa));
        contarInseridos(ctx, ins);
    }

    /** Quantos produtos vivos têm grupo preenchido que o mapa não conhece. */
    private int semGrupo(Connection pg, Map<String, Integer> mapa) {
        Statement st = null; ResultSet rs = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(
                "SELECT grupo, COUNT(*) FROM supernet_produtos WHERE " + SnUtil.VIVO
                + " AND length(trim(COALESCE(grupo, ''))) >= 1 GROUP BY grupo");
            int fora = 0;
            while (rs.next()) {
                if (!mapa.containsKey(SnUtil.chave(rs.getString(1)))) fora += rs.getInt(2);
            }
            return fora;
        } catch (SQLException e) {
            return -1;
        } finally { close(rs); close(st); }
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.categoria WHERE id > 1",
            "rollback SupernetCategoriaStep");
    }
}

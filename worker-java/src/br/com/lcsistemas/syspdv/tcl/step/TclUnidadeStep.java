package br.com.lcsistemas.syspdv.tcl.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.*;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * TCL ERP ({@code tclerp.unidade_produto}) → {@code lc_sistemas.unidade}.
 *
 * <p>A SIGLA da origem vira a {@code descricao} do LC (é por ela que o produto acha a unidade)
 * e a DESCRICAO vira o {@code nome}. São 24 unidades na base medida em 18/11/2026.
 *
 * <p>O mapa que sai daqui é por <b>id da origem</b>, não por texto: o produto aponta
 * {@code ID_UNIDADE_PRODUTO}, e casar por texto só acrescentaria uma chance de errar.
 */
public class TclUnidadeStep extends StepBase {

    @Override public String getNome() { return "UnidadeStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my     = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.unidade WHERE id > 36");
        execIgnore(my, "ALTER TABLE lc_sistemas.unidade AUTO_INCREMENT = 37", "reset AI unidade");

        // As 36 fixas do LC: reaproveitar em vez de duplicar 'UN', 'KG' e companhia.
        Map<String, Integer> porDescricao = new HashMap<String, Integer>();
        Statement sf = null; ResultSet rf = null;
        try {
            sf = my.createStatement();
            rf = sf.executeQuery("SELECT id, descricao FROM lc_sistemas.unidade");
            while (rf.next()) {
                String d = rf.getString(2);
                if (d != null) porDescricao.put(d.trim().toUpperCase(), rf.getInt(1));
            }
        } catch (SQLException e) {
            LOG.warning("[TclUnidadeStep] fixas: " + e.getMessage());
        } finally { close(rf); close(sf); }

        Map<Integer, Integer> mapa = new HashMap<Integer, Integer>();
        Set<String> novas = new HashSet<String>();
        int ins = 0, ign = 0;

        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery("SELECT ID, SIGLA, DESCRICAO FROM tclerp.unidade_produto");
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.unidade(descricao, nome, fator_conversao, "
                + "datahora_alteracao, ativo) VALUES (?,?,1.000,CURRENT_TIMESTAMP,'1')",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                int    id    = rs.getInt("ID");
                String sigla = fit(octets(rs, "SIGLA"), 10).trim().toUpperCase();
                String nome  = fit(octets(rs, "DESCRICAO"), 30);
                if (sigla.isEmpty()) { ign++; continue; }

                Integer jaTem = porDescricao.get(sigla);
                if (jaTem != null) { mapa.put(id, jaTem); ign++; continue; }
                if (!novas.add(sigla)) { ign++; continue; }

                pst.setString(1, sigla);
                pst.setString(2, nome);
                pst.executeUpdate();
                ResultSet gk = pst.getGeneratedKeys();
                if (gk.next()) {
                    int novoId = gk.getInt(1);
                    mapa.put(id, novoId);
                    porDescricao.put(sigla, novoId);
                }
                close(gk);
                ins++;
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo unidade_produto: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put("mapaUnidadeTcl", mapa);
        LOG.info("[TclUnidadeStep] unidades da origem mapeadas: " + mapa.size());
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.unidade WHERE id > 36",
            "rollback TclUnidadeStep");
    }
}

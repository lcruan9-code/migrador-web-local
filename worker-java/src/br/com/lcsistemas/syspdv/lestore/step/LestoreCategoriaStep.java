package br.com.lcsistemas.syspdv.lestore.step;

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
 * LE STORE (Postgres {@code public.categoria}) &rarr; {@code lc_sistemas.categoria}.
 *
 * <p>{@code cat_002} é o nome. O script do setor exclui a categoria {@code 'PADRAO'} — é a que o
 * LE STORE cria sozinho na instalação, e o LC já tem a sua (contrato §2: a categoria 1 é fixa).
 *
 * <p>Deixa {@code mapaCategoriaLestore} ({@code cat_001} &rarr; {@code categoria.id}) para o
 * produto.
 */
public class LestoreCategoriaStep extends StepBase {

    static final String CHAVE_MAPA = "mapaCategoriaLestore";

    /** Nome genérico que não vira categoria no LC. */
    private static final String PADRAO = "PADRAO";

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
                "SELECT DISTINCT cat_002 FROM categoria WHERE length(trim(cat_002)) >= 1");
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.categoria(nome, comissao, pode_gourmet, "
                + "datahora_alteracao, ativo) VALUES (?, 0, 'SIM', CURRENT_TIMESTAMP, 1)");
            Set<String> vistos = new HashSet<String>();
            while (rs.next()) {
                String nome = fit(rs.getString(1), 45);
                String chave = nome.toUpperCase();
                if (nome.isEmpty() || PADRAO.equals(chave) || !vistos.add(chave)) continue;
                pst.setString(1, nome);
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo categoria: " + e.getMessage(), e);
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
            LOG.warning("[LestoreCategoriaStep] porNome: " + e.getMessage());
        } finally { close(rm); close(sm); }

        Map<Integer, Integer> mapa = new HashMap<Integer, Integer>();
        Statement sg = null; ResultSet rg = null;
        try {
            sg = pg.createStatement();
            rg = sg.executeQuery("SELECT cat_001, cat_002 FROM categoria WHERE cat_002 IS NOT NULL");
            while (rg.next()) {
                Integer cat = toIntOrNull(rg.getString(1));
                Integer id  = porNome.get(fit(rg.getString(2), 45).toUpperCase());
                if (cat != null && id != null) mapa.put(cat, id);
            }
        } catch (SQLException e) {
            LOG.warning("[LestoreCategoriaStep] mapa categoria: " + e.getMessage());
        } finally { close(rg); close(sg); }

        ctx.put(CHAVE_MAPA, mapa);
        LOG.info("[LestoreCategoriaStep] inseridas=" + ins + " mapeadas=" + mapa.size());
        contarInseridos(ctx, ins);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.categoria WHERE id > 1",
            "rollback LestoreCategoriaStep");
    }
}

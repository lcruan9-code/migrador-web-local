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
 * LE STORE (Postgres {@code public.materiais.marca}) &rarr; {@code lc_sistemas.fabricante}.
 *
 * <p>Não há tabela de marcas: o nome está em texto livre dentro do produto
 * ({@code materiais.marca}, varchar 40). O mapa é por nome em maiúsculas — é assim que o script
 * do setor religa o produto ao fabricante.
 */
public class LestoreFabricanteStep extends StepBase {

    static final String CHAVE_MAPA = "mapaFabricanteLestore";

    @Override public String getNome() { return "FabricanteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fabricante WHERE id > 1");

        int ins = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(
                "SELECT DISTINCT upper(trim(marca)) FROM materiais "
                + "WHERE marca IS NOT NULL AND length(trim(marca)) >= 1");
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fabricante(nome, datahora_alteracao, ativo) "
                + "VALUES (?, CURRENT_TIMESTAMP, '1')");
            Set<String> vistos = new HashSet<String>();
            while (rs.next()) {
                String nome = fit(rs.getString(1), 150);
                if (nome.isEmpty() || !vistos.add(nome)) continue;
                pst.setString(1, nome);
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo materiais.marca: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, nome FROM lc_sistemas.fabricante");
            while (rm.next()) {
                String n = rm.getString(2);
                if (n != null) mapa.put(n.trim().toUpperCase(), Integer.valueOf(rm.getInt(1)));
            }
        } catch (SQLException e) {
            LOG.warning("[LestoreFabricanteStep] mapa: " + e.getMessage());
        } finally { close(rm); close(sm); }

        ctx.put(CHAVE_MAPA, mapa);
        LOG.info("[LestoreFabricanteStep] inseridos=" + ins);
        contarInseridos(ctx, ins);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fabricante WHERE id > 1",
            "rollback LestoreFabricanteStep");
    }
}

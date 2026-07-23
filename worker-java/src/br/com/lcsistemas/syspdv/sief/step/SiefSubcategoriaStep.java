package br.com.lcsistemas.syspdv.sief.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * SIEF PRODUTOS.COMPLEMENTO (distinct UPPER, exceto '1'/'9999'/'0') → lc_sistemas.subcategoria.
 * Espelha o bloco SUBCATEGORIA do SCRIPT.txt.
 *
 * <p>Colunas do INSERT conferidas em banco_novo.sql: subcategoria
 * (id_categoria, nome, datahora_alteracao, ativo). id_categoria = 1 (PADRAO).
 *
 * <p>Guarda {@code mapaSubcategoriaSief} (UPPER(COMPLEMENTO) → subcategoria.id) para o ProdutoStep.
 */
public class SiefSubcategoriaStep extends SiefStepBase {

    @Override public String getNome() { return "SubcategoriaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.subcategoria WHERE id > 1");

        Set<String> nomes = new LinkedHashSet<>();
        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT DISTINCT COMPLEMENTO FROM PRODUTOS");
            while (rs.next()) {
                String d = sCol(rs, "COMPLEMENTO").toUpperCase();
                if (d.length() >= 1 && !d.equals("1") && !d.equals("9999") && !d.equals("0"))
                    nomes.add(d);
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo PRODUTOS.COMPLEMENTO: " + e.getMessage(), e);
        } finally { close(rs); close(st); }

        int ins = 0, err = 0;
        PreparedStatement pst = null;
        try {
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.subcategoria(id_categoria, nome, datahora_alteracao, ativo) " +
                "VALUES (1, ?, ?, 1)");
            String agora = agora();
            for (String n : nomes) {
                try { pst.setString(1, fit(n, 45)); pst.setString(2, agora); pst.executeUpdate(); ins++; }
                catch (SQLException e) { err++; guardarAmostraErro(ctx, "subcategoria " + n + " → " + e.getMessage()); }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro inserindo subcategoria: " + e.getMessage(), e);
        } finally { close(pst); }

        // Mapa UPPER(nome) → id_subcategoria para o ProdutoStep resolver via COMPLEMENTO
        Map<String, Integer> mapa = new HashMap<>();
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, nome FROM lc_sistemas.subcategoria");
            while (rs.next()) {
                String nome = s(rs.getString(2)).toUpperCase();
                if (!nome.isEmpty()) mapa.put(nome, rs.getInt(1));
            }
        } catch (SQLException e) {
            LOG.warning("[SiefSubcategoriaStep] Erro montando mapa: " + e.getMessage());
        } finally { close(rs); close(st); }

        ctx.put("mapaSubcategoriaSief", mapa);
        LOG.info("[SiefSubcategoriaStep] mapaSubcategoriaSief: " + mapa.size() + " entradas");
        contarInseridos(ctx, ins); contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.subcategoria WHERE id > 1", "rollback SubcategoriaStep");
    }
}

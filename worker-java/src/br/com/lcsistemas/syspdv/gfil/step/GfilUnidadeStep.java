package br.com.lcsistemas.syspdv.gfil.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * GFIL PRODUTOS.UN_VENDAS (distinct) → lc_sistemas.unidade.
 * Espelha o bloco UNIDADE do .txt: 'N'/null vira 'UN'; só insere as unidades que
 * ainda não existem no seed (id <= 36); fator_conversao vem de FAT_CONVERSAO.
 */
public class GfilUnidadeStep extends GfilStepBase {

    @Override public String getNome() { return "UnidadeStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.unidade WHERE id > 36");

        // Unidades já existentes no destino (seed) — comparação case-insensitive
        Set<String> existentes = new HashSet<>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT descricao FROM lc_sistemas.unidade");
            while (rs.next()) existentes.add(s(rs.getString(1)).toUpperCase());
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo unidade destino: " + e.getMessage(), e);
        } finally { close(rs); close(st); }

        // Distinct UN_VENDAS (com default) + um FAT_CONVERSAO por unidade
        Map<String, Double> unidades = new LinkedHashMap<>();
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT UN_VENDAS, FAT_CONVERSAO FROM PRODUTOS");
            while (rs.next()) {
                String u = sCol(rs, "UN_VENDAS");
                if (u.isEmpty() || u.equalsIgnoreCase("N")) u = "UN";
                String key = u.toUpperCase();
                if (!unidades.containsKey(key)) unidades.put(key, clampD(rs.getDouble("FAT_CONVERSAO")));
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo PRODUTOS.UN_VENDAS: " + e.getMessage(), e);
        } finally { close(rs); close(st); }

        int ins = 0, ign = 0, err = 0;
        PreparedStatement pst = null;
        try {
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.unidade(descricao, nome, fator_conversao, datahora_alteracao, ativo) " +
                "VALUES (?, '', ?, ?, 1)");
            String agora = agora();
            for (Map.Entry<String, Double> e : unidades.entrySet()) {
                if (existentes.contains(e.getKey())) { ign++; continue; }
                try {
                    pst.setString(1, e.getKey());
                    pst.setDouble(2, e.getValue());
                    pst.setString(3, agora);
                    pst.executeUpdate(); ins++;
                } catch (SQLException ex) { err++; guardarAmostraErro(ctx, "unidade " + e.getKey() + " → " + ex.getMessage()); }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro inserindo unidade: " + e.getMessage(), e);
        } finally { close(pst); }

        contarInseridos(ctx, ins); contarIgnorados(ctx, ign); contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.unidade WHERE id > 36", "rollback UnidadeStep");
    }
}

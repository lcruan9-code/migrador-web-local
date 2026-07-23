package br.com.lcsistemas.syspdv.sief.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * SIEF PRODUTOS.UNIDADE (distinct) → lc_sistemas.unidade.
 * Espelha o bloco UNIDADE do SCRIPT.txt.
 *
 * <p>REGRA GLOBAL: {@code unidade.descricao} é SEMPRE truncado a 6 chars no INSERT.
 * Só insere unidades que ainda não existem no seed (id <= 36), comparação case-insensitive.
 */
public class SiefUnidadeStep extends SiefStepBase {

    /** Limite global para unidade.descricao (regra do projeto). */
    private static final int MAX_DESCRICAO = 6;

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

        // Distinct UNIDADE da origem, já truncado a 6 chars e em UPPER
        Set<String> unidades = new LinkedHashSet<>();
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT DISTINCT UNIDADE FROM PRODUTOS");
            while (rs.next()) {
                String u = fit(sCol(rs, "UNIDADE"), MAX_DESCRICAO).toUpperCase();
                if (!u.isEmpty()) unidades.add(u);
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo PRODUTOS.UNIDADE: " + e.getMessage(), e);
        } finally { close(rs); close(st); }

        int ins = 0, ign = 0, err = 0;
        PreparedStatement pst = null;
        try {
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.unidade(descricao, nome, fator_conversao, datahora_alteracao, ativo) " +
                "VALUES (?, '', 1, ?, 1)");
            String agora = agora();
            for (String u : unidades) {
                if (existentes.contains(u)) { ign++; continue; }
                try {
                    pst.setString(1, fit(u, MAX_DESCRICAO));
                    pst.setString(2, agora);
                    pst.executeUpdate(); ins++;
                } catch (SQLException ex) { err++; guardarAmostraErro(ctx, "unidade " + u + " → " + ex.getMessage()); }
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

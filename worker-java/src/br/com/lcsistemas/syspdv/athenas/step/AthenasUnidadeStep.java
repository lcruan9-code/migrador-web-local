package br.com.lcsistemas.syspdv.athenas.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * ATHENAS C000025.unidade (distinct) → lc_sistemas.unidade.
 * Espelha o bloco UNIDADE do script: valores-lixo viram '' (descartados); insere apenas
 * as unidades novas (que não existem no seed). REGRA DO WORKER: descricao SEMPRE
 * truncada a 6 chars no INSERT ({@code fit(unidade, 6)}); nome='', fator_conversao=1.
 *
 * <p>O ProdutoStep resolve id_unidade pelo mapa descricao(UPPER)→id lido do destino.
 */
public class AthenasUnidadeStep extends AthenasStepBase {

    /** Valores-lixo de unidade que o script trata como '' (descarte). */
    private static final Set<String> LIXO = new HashSet<>(Arrays.asList(
        "%", "01", "1", "11", "13", "15", "16", "18", "19", "20",
        "21", "22", "23", "24", "28", "30", "3K", "60"));

    /** Limpa unidade: valores-lixo → "" (truncada a 6 quando válida fica a cargo do INSERT). */
    static String limparUnidade(String raw) {
        String u = s(raw).toUpperCase();
        if (u.isEmpty() || LIXO.contains(u)) return "";
        return u;
    }

    @Override public String getNome() { return "UnidadeStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.unidade WHERE id > 36");

        // Unidades já existentes no destino (seed) — comparação case-insensitive, já truncadas a 6.
        Set<String> existentes = new HashSet<>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT descricao FROM lc_sistemas.unidade");
            while (rs.next()) existentes.add(fit(s(rs.getString(1)).toUpperCase(), 6));
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo unidade destino: " + e.getMessage(), e);
        } finally { close(rs); close(st); }

        Set<String> unidades = new LinkedHashSet<>();
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT unidade FROM C000025");
            while (rs.next()) {
                String u = limparUnidade(sCol(rs, "unidade"));
                if (u.length() >= 1) unidades.add(fit(u, 6));
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo C000025.unidade: " + e.getMessage(), e);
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
                try { pst.setString(1, u); pst.setString(2, agora); pst.executeUpdate(); ins++; }
                catch (SQLException ex) { err++; guardarAmostraErro(ctx, "unidade " + u + " → " + ex.getMessage()); }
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

package br.com.lcsistemas.syspdv.resulth.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * RESULTH PRODUTO.UNIDADESAIDA (distinct, exceto as 36 unidades fixas) → lc_sistemas.unidade.
 * Espelha o bloco UNIDADE do .txt: mantém as 36 fixas (delete id>36) e insere só as novas,
 * com o FATORCONVERSAO do produto.
 */
public class ResulthUnidadeStep extends ResulthStepBase {

    @Override public String getNome() { return "UnidadeStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.unidade WHERE id > 36");

        // Unidades já existentes (as fixas) — não reinserir (chave = UPPER(descricao))
        Set<String> existentes = new LinkedHashSet<>();
        Statement st0 = null; ResultSet r0 = null;
        try {
            st0 = my.createStatement();
            r0 = st0.executeQuery("SELECT descricao FROM lc_sistemas.unidade");
            while (r0.next()) { String d = s(r0.getString(1)); if (!d.isEmpty()) existentes.add(d.toUpperCase()); }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo unidades existentes: " + e.getMessage(), e);
        } finally { close(r0); close(st0); }

        // Coleta unidades novas da origem (descricao original + fator do 1º produto visto)
        Map<String, double[]> novas = new LinkedHashMap<>(); // UPPER(desc) → [fator] ; guarda desc original em parallel
        Map<String, String>   orig  = new LinkedHashMap<>(); // UPPER(desc) → descricao original
        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT UNIDADESAIDA, FATORCONVERSAO FROM PRODUTO WHERE CHAR_LENGTH(TRIM(UNIDADESAIDA)) >= 1");
            while (rs.next()) {
                String u = sCol(rs, "UNIDADESAIDA");
                if (u.isEmpty()) continue;
                String key = u.toUpperCase();
                if (existentes.contains(key) || novas.containsKey(key)) continue;
                novas.put(key, new double[]{ clampD(rs.getDouble("FATORCONVERSAO")) });
                orig.put(key, u);
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo PRODUTO.UNIDADESAIDA: " + e.getMessage(), e);
        } finally { close(rs); close(st); }

        int ins = 0, err = 0;
        PreparedStatement pst = null;
        try {
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.unidade(descricao, nome, fator_conversao, datahora_alteracao, ativo) " +
                "VALUES (?, '', ?, ?, 1)");
            Timestamp agora = agoraTs();
            for (Map.Entry<String, double[]> e : novas.entrySet()) {
                try {
                    pst.setString(1, fit(orig.get(e.getKey()), 10));
                    pst.setDouble(2, e.getValue()[0]);
                    pst.setTimestamp(3, agora);
                    pst.executeUpdate(); ins++;
                } catch (SQLException ex) { err++; guardarAmostraErro(ctx, "unidade " + e.getKey() + " → " + ex.getMessage()); }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro inserindo unidade: " + e.getMessage(), e);
        } finally { close(pst); }

        contarInseridos(ctx, ins); contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.unidade WHERE id > 36", "rollback UnidadeStep");
    }
}

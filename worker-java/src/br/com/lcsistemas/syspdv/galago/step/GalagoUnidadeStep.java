package br.com.lcsistemas.syspdv.galago.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * GALAGO PRODUTOS.UNIDADE (distinct, exceto as 36 unidades fixas) → lc_sistemas.unidade.
 * Espelha o bloco UNIDADE do .txt: {@code UPDATE produtos SET unidade='UN' WHERE unidade IN
 * ('',',','0','1','96')} (correção de origem) seguido do INSERT das unidades novas
 * (fator_conversao fixo 1.00, como no .txt — o .txt não lê nenhum fator da origem aqui).
 */
public class GalagoUnidadeStep extends GalagoStepBase {

    @Override public String getNome() { return "UnidadeStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.unidade WHERE id > 36");

        Set<String> existentes = new LinkedHashSet<>();
        try (Statement st0 = my.createStatement();
             ResultSet r0 = st0.executeQuery("SELECT descricao FROM lc_sistemas.unidade")) {
            while (r0.next()) { String d = s(r0.getString(1)); if (!d.isEmpty()) existentes.add(d.toUpperCase()); }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo unidades existentes: " + e.getMessage(), e);
        }

        // Correção de origem do .txt: unidade vazia/lixo → "UN"
        Set<String> LIXO = new LinkedHashSet<>();
        LIXO.add(""); LIXO.add(","); LIXO.add("0"); LIXO.add("1"); LIXO.add("96");

        Map<String, String> orig = new LinkedHashMap<>(); // UPPER(desc) → descricao original
        try (Statement st = fb.createStatement();
             ResultSet rs = st.executeQuery("SELECT UNIDADE FROM PRODUTOS GROUP BY UNIDADE")) {
            while (rs.next()) {
                String u = sCol(rs, "UNIDADE");
                if (LIXO.contains(u)) u = "UN"; // corrige como o .txt faz na origem
                if (u.isEmpty()) continue;
                String key = u.toUpperCase();
                if (existentes.contains(key) || orig.containsKey(key)) continue;
                orig.put(key, u);
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo PRODUTOS.UNIDADE: " + e.getMessage(), e);
        }

        int ins = 0, err = 0;
        try (PreparedStatement pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.unidade(descricao, nome, fator_conversao, datahora_alteracao, ativo) " +
                "VALUES (?, '', 1.00, ?, 1)")) {
            Timestamp agora = agoraTs();
            for (Map.Entry<String, String> e : orig.entrySet()) {
                try {
                    pst.setString(1, fit(e.getValue(), 10));
                    pst.setTimestamp(2, agora);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException ex) {
                    err++;
                    guardarAmostraErro(ctx, "unidade " + e.getKey() + " → " + ex.getMessage());
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro inserindo unidade: " + e.getMessage(), e);
        }

        contarInseridos(ctx, ins); contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.unidade WHERE id > 36", "rollback UnidadeStep");
    }
}

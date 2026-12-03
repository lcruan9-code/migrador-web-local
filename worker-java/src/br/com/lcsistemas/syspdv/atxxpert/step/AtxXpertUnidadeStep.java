package br.com.lcsistemas.syspdv.atxxpert.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * ATX XPERT (SQL Server dbo.PRODUTOS.UNIDADE) → lc_sistemas.unidade
 *
 * <p>A origem <b>não tem tabela de unidade</b>: o campo é um {@code varchar(4)} dentro do
 * próprio produto. MEDIDO em 03/12/2026 na base CONVENIENCIA POSTO SANTA CECILIA (534
 * produtos): só 4 valores distintos — {@code UN} (520), {@code UND} (10), {@code KG} (2) e
 * {@code "UN "} com espaço à direita (2). Por isso o trim é obrigatório: sem ele, "UN " vira
 * uma 37ª unidade duplicando a fixa nº 1 e dois produtos apontam para a cópia.
 *
 * <p>{@code UN} e {@code KG} já existem entre as 36 fixas do LC (CONTRATO §2) e são
 * reaproveitadas; só {@code UND} é cadastrada. O AUTO_INCREMENT volta para <b>37</b> — o
 * script do setor manda voltar para 1, o que colidiria com as fixas.
 */
public class AtxXpertUnidadeStep extends StepBase {

    @Override public String getNome() { return "UnidadeStep"; }

    /**
     * Normaliza a sigla digitada no cadastro: trim + maiúscula. Vazio vira {@code UN}, que é a
     * unidade padrão do LC (id 1) — um produto sem unidade não pode ser vendido.
     */
    static String saneia(String raw) {
        if (raw == null) return "UN";
        String d = raw.trim().toUpperCase();
        if (d.isEmpty() || d.length() > 6 || !d.matches(".*[A-Z].*")) return "UN";
        return d;
    }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.unidade WHERE id > 36");
        execIgnore(my, "ALTER TABLE lc_sistemas.unidade AUTO_INCREMENT = 37", "reset AI unidade");

        Set<String> jaExistem = new HashSet<>();
        Statement sf = null; ResultSet rf = null;
        try {
            sf = my.createStatement();
            rf = sf.executeQuery("SELECT descricao FROM lc_sistemas.unidade");
            while (rf.next()) { String d = rf.getString(1); if (d != null) jaExistem.add(d.trim().toUpperCase()); }
        } catch (SQLException e) { LOG.warning("[AtxXpertUnidadeStep] fixas: " + e.getMessage()); }
        finally { close(rf); close(sf); }

        // sigla saneada → quantos produtos a usam (só para o log de conferência)
        Map<String, Integer> distribuicao = new LinkedHashMap<>();
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        int ins = 0;
        try {
            st = ms.createStatement();
            rs = st.executeQuery(
                "SELECT UNIDADE, COUNT(*) AS n FROM dbo.PRODUTOS GROUP BY UNIDADE");
            while (rs.next()) {
                String sigla = saneia(rs.getString(1));
                Integer atual = distribuicao.get(sigla);
                distribuicao.put(sigla, (atual == null ? 0 : atual) + rs.getInt(2));
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo PRODUTOS.UNIDADE: " + e.getMessage(), e);
        } finally { close(rs); close(st); }

        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.unidade(descricao, nome, fator_conversao, datahora_alteracao, ativo) " +
                "VALUES (?, '', 1.0, CURRENT_TIMESTAMP, 1)");
            for (String sigla : distribuicao.keySet()) {
                if (jaExistem.contains(sigla)) continue;
                pst.setString(1, fit(sigla, 10));
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro inserindo unidade: " + e.getMessage(), e);
        } finally { close(pst); }

        for (Map.Entry<String, Integer> e : distribuicao.entrySet())
            LOG.info("[AtxXpertUnidadeStep] unidade '" + e.getKey() + "' em " + e.getValue() + " produto(s)");

        // sigla saneada → unidade.id (consumido pelo ProdutoStep)
        Map<String, Integer> mapa = new HashMap<>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, descricao FROM lc_sistemas.unidade");
            while (rm.next()) {
                String d = rm.getString(2);
                if (d != null) mapa.put(d.trim().toUpperCase(), rm.getInt(1));
            }
        } catch (SQLException e) { LOG.warning("[AtxXpertUnidadeStep] mapa: " + e.getMessage()); }
        finally { close(rm); close(sm); }

        ctx.put("mapaUnidadeAtxXpert", mapa);
        contarInseridos(ctx, ins);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.unidade WHERE id > 36",
            "rollback AtxXpertUnidadeStep");
    }
}

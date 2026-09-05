package br.com.lcsistemas.syspdv.interage.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * INTERAGE (Firebird TABPRO.unidade/qtdemb + TABPRO.unemb/qtdemb) → lc_sistemas.unidade
 *
 * <p>"2 - SCRIPT MAIS COMPLETO.txt" (linhas 124-165): duas famílias de unidade — a "normal"
 * (coluna UNIDADE, embalagem de venda) e a "de atacado" (coluna UNEMB, embalagem fechada),
 * ambas casadas por {@code (descricao, qtdemb)}. CORREÇÃO: valores claramente inválidos
 * (",", "]", "P" e a lista numérica/símbolos do .txt) viram "UN"; {@code qtdemb > 1000000}
 * vira 1.0 (proteção contra lixo de digitação). Monta {@code ctx["mapaUnidadeInterage"]}:
 * chave {@code DESCRICAO|fator(4 casas)} → unidade.id, usado pelo {@link InterageProdutoStep}
 * para resolver tanto {@code id_unidade} (via unidade/qtdemb) quanto
 * {@code id_unidadeatacado2} (via unemb/qtdemb).
 */
public class InterageUnidadeStep extends StepBase {

    private static final Set<String> INVALIDAS = new HashSet<>(java.util.Arrays.asList(
        ",", "]", "P",
        "12", "20", "27", "01", "30", "0", "1", "2", "6", "78", ".", "8",
        "N", "02", "15", "7U", "A", "U", ",U", ".U", "00", "0U", "3,"));

    @Override public String getNome() { return "UnidadeStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.unidade WHERE id > 36");
        execIgnore(my, "ALTER TABLE lc_sistemas.unidade AUTO_INCREMENT = 37", "reset AI unidade");

        int ins = 0, err = 0;
        Set<String> vistos = new HashSet<>();
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.unidade(descricao, nome, fator_conversao, datahora_alteracao, ativo) " +
                "VALUES (?, ?, ?, CURRENT_TIMESTAMP, '1')",
                Statement.RETURN_GENERATED_KEYS);

            // Passo 1: unidades normais (TABPRO.unidade / qtdemb)
            st = fb.createStatement();
            rs = st.executeQuery("SELECT DISTINCT UNIDADE, QTDEMB FROM TABPRO WHERE CHAR_LENGTH(TRIM(UNIDADE)) >= 1");
            ins += inserir(rs, pst, ctx, vistos, my);
            close(rs); close(st);

            // Passo 2: unidades de atacado (TABPRO.unemb / qtdemb)
            st = fb.createStatement();
            rs = st.executeQuery("SELECT DISTINCT UNEMB, QTDEMB FROM TABPRO WHERE CHAR_LENGTH(TRIM(UNEMB)) >= 1");
            ins += inserir(rs, pst, ctx, vistos, my);

            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo TABPRO (unidade/unemb): " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        Map<String, Integer> mapa = new HashMap<>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, descricao, fator_conversao FROM lc_sistemas.unidade");
            while (rm.next()) {
                String d = rm.getString(2);
                double f = rm.getDouble(3);
                if (d != null) mapa.put(chave(d, f), rm.getInt(1));
            }
        } catch (SQLException e) { LOG.warning("[InterageUnidadeStep] mapa: " + e.getMessage()); }
        finally { close(rm); close(sm); }

        ctx.put("mapaUnidadeInterage", mapa);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    private int inserir(ResultSet rs, PreparedStatement pst, MigracaoContext ctx,
                         Set<String> vistos, Connection my) throws SQLException {
        int ins = 0;
        while (rs.next()) {
            String desc = corrigir(rs.getString(1));
            double fator = normalizarFator(numBR(rs, "QTDEMB"));
            if (desc.isEmpty()) continue;
            String chave = chave(desc, fator);
            if (!vistos.add(chave)) continue;
            try {
                pst.setString(1, fit(desc, 10));
                pst.setString(2, fit(desc + " " + fator, 30));
                pst.setDouble(3, fator);
                pst.executeUpdate();
                ins++;
            } catch (SQLException e) {
                LOG.warning("[InterageUnidadeStep] descricao=" + desc + ": " + e.getMessage());
                guardarAmostraErro(ctx, "unidade descricao=" + desc + " → " + e.getMessage());
            }
        }
        return ins;
    }

    /** Replica a UPDATE de correção do .txt: valores da lista inválida → 'UN'; senão trim/upper. */
    static String corrigir(String raw) {
        if (raw == null) return "";
        String v = raw.trim();
        if (v.isEmpty()) return "";
        String upper = v.toUpperCase();
        if (INVALIDAS.contains(v) || INVALIDAS.contains(upper)) return "UN";
        return upper;
    }

    static String chave(String descricao, double fator) {
        return descricao.trim().toUpperCase() + "|" + String.format(java.util.Locale.ROOT, "%.4f", fator);
    }

    /** Normaliza QTDEMB do mesmo jeito nos dois lados (insert e lookup): 0 → 1.0; &gt;1.000.000 → 1.0 (lixo de digitação). */
    static double normalizarFator(double qtdemb) {
        if (qtdemb == 0.0) return 1.0;
        if (qtdemb > 1000000.0) return 1.0;
        return qtdemb;
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.unidade WHERE id > 36", "rollback InterageUnidadeStep");
    }
}

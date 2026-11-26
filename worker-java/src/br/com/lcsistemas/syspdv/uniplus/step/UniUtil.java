package br.com.lcsistemas.syspdv.uniplus.step;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/** Texto, números e as limpezas de cadastro do UNIPLUS (origem PostgreSQL). */
final class UniUtil {

    private UniUtil() { }

    static final String MAPA_UNIDADE    = "mapaUnidadeUniplus";
    static final String MAPA_CATEGORIA  = "mapaCategoriaUniplus";
    static final String MAPA_FORNECEDOR = "mapaFornecedorUniplus";
    static final String MAPA_CLIENTE    = "mapaClienteUniplus";

    /**
     * SCRIPT: {@code nome not in('Geral','Diversos','Padrao')} na categoria.
     *
     * <p><b>Comparação por IGUALDADE, nunca por {@code LIKE}.</b> Medido em 26/11/2026 na base de
     * referência: a hierarquia tem "ACESSÓRIOS EM GERAL" (185 produtos) e "DOCES EM GERAL" (16).
     * Um {@code LIKE '%GERAL%'} jogaria fora <b>201 produtos</b> de categoria boa.
     */
    static final Set<String> GENERICOS = new HashSet<String>(Arrays.asList(
        "GERAL", "DIVERSOS", "PADRAO", "PADRÃO", "TESTE", "NAO INFORMADO", "NÃO INFORMADO"));

    static String txt(ResultSet rs, String col) {
        try {
            String v = rs.getString(col);
            return v == null ? "" : v.trim();
        } catch (SQLException e) {
            return "";
        }
    }

    static String upper(ResultSet rs, String col) { return txt(rs, col).toUpperCase(); }

    static boolean generico(String v) {
        String u = v == null ? "" : v.trim().toUpperCase();
        return u.isEmpty() || GENERICOS.contains(u);
    }

    /** Só os dígitos — CNPJ/CPF, CEP e telefone vêm com máscara. */
    static String digitos(String v) { return v == null ? "" : v.replaceAll("[^0-9]", ""); }

    /** Data da origem em {@code yyyy-MM-dd}; null quando vazia, zerada ou absurda. */
    static String data(ResultSet rs, String col) {
        try {
            java.sql.Date d = rs.getDate(col);
            if (d == null) return null;
            int ano = d.toLocalDate().getYear();
            return (ano < 1900 || ano > 2100) ? null : d.toString();
        } catch (SQLException e) {
            return null;
        }
    }

    /** Valor que não estoura a coluna do LC. */
    static double clamp(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return 0;
        if (v > 99999999.9999 || v < -99999999.9999) return 0;
        return v;
    }

    /** Inteiro da origem, com NULL virando 0. */
    static int inteiro(ResultSet rs, String col) {
        try {
            int v = rs.getInt(col);
            return rs.wasNull() ? 0 : v;
        } catch (SQLException e) {
            return 0;
        }
    }

    /**
     * NCM de 8 dígitos. SCRIPT: {@code set ncm = if(length(ncm)=7, concat('0',ncm), ncm)} antes de
     * exigir 8 — um NCM que perdeu o zero à esquerda é recuperável, e o {@code ncm > 0} do script
     * é o que barra o NCM de enchimento.
     */
    static String ncm(String raw) {
        String so = raw == null ? "" : raw.replaceAll("[^0-9]", "");
        if (so.length() == 7) so = "0" + so;
        return (so.length() == 8 && !"00000000".equals(so)) ? so : "";
    }

    /** CEST de 7 dígitos, com a mesma correção de zero à esquerda do SCRIPT (6 → 7). */
    static String cest(String raw) {
        String so = raw == null ? "" : raw.replaceAll("[^0-9]", "");
        if (so.length() == 6) so = "0" + so;
        return (so.length() == 7 && !"0000000".equals(so)) ? so : "";
    }
}

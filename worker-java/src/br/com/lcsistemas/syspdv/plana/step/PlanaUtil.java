package br.com.lcsistemas.syspdv.plana.step;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/** Texto, números e as limpezas de cadastro do PLANA (Morpheus). */
final class PlanaUtil {

    private PlanaUtil() { }

    static final String MAPA_UNIDADE    = "mapaUnidadePlana";
    static final String MAPA_CATEGORIA  = "mapaCategoriaPlana";
    static final String MAPA_FORNECEDOR = "mapaFornecedorPlana";
    static final String MAPA_CLIENTE    = "mapaClientePlana";

    /** SCRIPT: {@code nome not in('Padrao','Geral','Diversos','Teste')}. */
    static final Set<String> GENERICOS = new HashSet<String>(Arrays.asList(
        "PADRAO", "PADRÃO", "GERAL", "DIVERSOS", "TESTE", "NAO INFORMADO", "NÃO INFORMADO"));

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

    /** Só os dígitos — CPF/CNPJ, CEP e telefone vêm formatados no Morpheus. */
    static String digitos(String v) { return v == null ? "" : v.replaceAll("[^0-9]", ""); }

    /** Data da origem em {@code yyyy-MM-dd}; null quando vazia ou zerada. */
    static String data(ResultSet rs, String col) {
        try {
            java.sql.Date d = rs.getDate(col);
            if (d == null) return null;
            int ano = d.toLocalDate().getYear();
            return (ano < 1900 || ano > 2100) ? null : d.toString();
        } catch (SQLException e) {
            return null;                 // 0000-00-00 e lixo chegam como erro de conversão
        }
    }

    /** Valor que não estoura a coluna do LC. */
    static double clamp(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return 0;
        if (v > 99999999.9999 || v < -99999999.9999) return 0;
        return v;
    }
}

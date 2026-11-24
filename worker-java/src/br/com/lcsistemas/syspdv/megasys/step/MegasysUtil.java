package br.com.lcsistemas.syspdv.megasys.step;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * Texto, números e as limpezas de cadastro do MEGASYS (Santana Software).
 *
 * <p><b>Sem conserto de charset, de propósito.</b> O banco é WIN1252 e tem bytes UTF-8
 * misturados dentro — medido em 24/11/2026 na base DROGA MELO: em {@code CEST_DESCRICAO} são 783
 * de 1.027 linhas com byte 0xC3, e em {@code NCM_DESCRICAO} 1.337 de 10.434. Mas essas duas
 * tabelas <b>não</b> são migradas (ver {@link MegasysProdutoStep}), e nos cadastros que vão para
 * o LC o problema praticamente não existe: <b>1</b> nome de produto em 10.825 e <b>4</b> nomes de
 * cliente em 577 têm byte 0xC3 (GRUPO e MARCA: zero). Heurística de "desfazer mojibake" acerta
 * essas 5 linhas e arrisca estragar texto que está correto — não compensa.
 */
final class MegasysUtil {

    private MegasysUtil() { }

    static final String MAPA_UNIDADE    = "mapaUnidadeMegasys";
    static final String MAPA_CATEGORIA  = "mapaCategoriaMegasys";
    static final String MAPA_FABRICANTE = "mapaFabricanteMegasys";
    static final String MAPA_FORNECEDOR = "mapaFornecedorMegasys";
    static final String MAPA_CLIENTE    = "mapaClienteMegasys";

    /** Nome de cadastro que não vale a pena levar para o LC. */
    static final Set<String> GENERICOS = new HashSet<String>(Arrays.asList(
        "PADRAO", "PADRÃO", "GERAL", "DIVERSOS", "TESTE", "NAO INFORMADO", "NÃO INFORMADO",
        "SEM GRUPO", "SEM MARCA"));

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

    /** Só os dígitos — CPF/CNPJ, CEP e telefone vêm formatados no MEGASYS. */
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

    /** Inteiro da origem, com NULL virando 0 — {@code PRO_GRUPO} e companhia vêm nulos. */
    static int inteiro(ResultSet rs, String col) {
        try {
            int v = rs.getInt(col);
            return rs.wasNull() ? 0 : v;
        } catch (SQLException e) {
            return 0;
        }
    }
}

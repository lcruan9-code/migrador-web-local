package br.com.lcsistemas.syspdv.sysala.step;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * Texto, números e limpezas de cadastro do SYS ALA (origem PostgreSQL 9.3).
 *
 * <p><b>Atenção ao dialeto:</b> o banco é <b>PostgreSQL 9.3</b>. A cláusula {@code FILTER} em
 * agregado só existe a partir da 9.4 — todo SQL deste pacote usa {@code CASE WHEN} no lugar.
 * Medido na base de referência em 27/11/2026: {@code FILTER} dá erro de sintaxe.
 */
final class SysAlaUtil {

    private SysAlaUtil() { }

    static final String MAPA_UNIDADE    = "mapaUnidadeSysAla";
    static final String MAPA_CATEGORIA  = "mapaCategoriaSysAla";
    static final String MAPA_FORNECEDOR = "mapaFornecedorSysAla";
    static final String MAPA_CLIENTE    = "mapaClienteSysAla";

    /** O 'S'/'N' que o SYS ALA usa em toda coluna de flag. */
    static final String SIM = "S";

    /**
     * Nome de categoria que não classifica nada e não merece virar categoria no destino.
     *
     * <p><b>Comparação por IGUALDADE, nunca por {@code LIKE}</b> — regra da casa, aprendida no
     * UNIPLUS, onde um {@code LIKE '%GERAL%'} jogaria fora 201 produtos de categoria boa
     * ("ACESSÓRIOS EM GERAL", "DOCES EM GERAL").
     */
    static final Set<String> GENERICOS = new HashSet<String>(Arrays.asList(
        "GERAL", "DIVERSOS", "PADRAO", "PADRÃO", "TESTE", "NAO INFORMADO", "NÃO INFORMADO"));

    /**
     * Cliente de balcão, que não migra (contrato §5 — o LC já tem o dele).
     *
     * <p>Na base de referência existe exatamente um: "CONSUMIDOR", {@code cli_codigo} 1, sem
     * CPF nem CNPJ. <b>Os títulos em aberto dele somem junto</b> — é por isso que o
     * {@code SysAlaReceberStep} loga quantos saíram por esse motivo.
     */
    static final Set<String> BALCAO = new HashSet<String>(Arrays.asList(
        "CONSUMIDOR", "CONSUMIDOR FINAL", "CLIENTE PADRAO", "CLIENTE PADRÃO",
        "A VISTA", "À VISTA", "DIVERSOS", "BALCAO", "BALCÃO"));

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

    static boolean balcao(String nome) {
        return nome != null && BALCAO.contains(nome.trim().toUpperCase());
    }

    /** Só os dígitos — CPF/CNPJ, CEP e telefone vêm com máscara no SYS ALA. */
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

    /** Valor que não estoura {@code double(12,4)} do destino. */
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

    /** Double da origem já protegido, com NULL virando 0. */
    static double real(ResultSet rs, String col) {
        try {
            double v = rs.getDouble(col);
            return rs.wasNull() ? 0 : clamp(v);
        } catch (SQLException e) {
            return 0;
        }
    }

    /** NCM de 8 dígitos, recuperando o zero à esquerda que o legado costuma perder. */
    static String ncm(String raw) {
        String so = raw == null ? "" : raw.replaceAll("[^0-9]", "");
        if (so.length() == 7) so = "0" + so;
        return (so.length() == 8 && !"00000000".equals(so)) ? so : "";
    }

    /** CEST de 7 dígitos, com a mesma correção de zero à esquerda (6 &rarr; 7). */
    static String cest(String raw) {
        String so = raw == null ? "" : raw.replaceAll("[^0-9]", "");
        if (so.length() == 6) so = "0" + so;
        return (so.length() == 7 && !"0000000".equals(so)) ? so : "";
    }

    /**
     * CST/CSOSN como o destino guarda: só dígitos, sem zero à esquerda sobrando.
     *
     * <p>O SYS ALA grava em {@code character(3)}, então o valor chega preenchido com espaço
     * (e às vezes com zero à esquerda: "040" para o CST 40). O destino tem o código sem
     * preenchimento.
     */
    static String cst(String raw) {
        String so = raw == null ? "" : raw.replaceAll("[^0-9]", "");
        if (so.isEmpty()) return "";
        // CSOSN tem 3 dígitos (101..900); CST tem 2 (00..90). 3 dígitos começando por 0 é CST.
        if (so.length() == 3 && so.charAt(0) == '0') so = so.substring(1);
        return so;
    }
}

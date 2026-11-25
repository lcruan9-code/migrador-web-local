package br.com.lcsistemas.syspdv.erpretaguarda.step;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/** Texto, números e as limpezas de cadastro do ERP RETAGUARDA. */
final class ErpRetUtil {

    private ErpRetUtil() { }

    static final String MAPA_UNIDADE    = "mapaUnidadeErpRet";
    static final String MAPA_CATEGORIA  = "mapaCategoriaErpRet";
    static final String MAPA_FORNECEDOR = "mapaFornecedorErpRet";
    static final String MAPA_CLIENTE    = "mapaClienteErpRet";

    /**
     * SCRIPT: {@code descricao not in('Geral','Diversos','padrao')} na categoria.
     * Comparação em maiúsculas, que não depende de como o cliente digitou.
     */
    static final Set<String> GENERICOS = new HashSet<String>(Arrays.asList(
        "GERAL", "DIVERSOS", "PADRAO", "PADRÃO", "TESTE", "NAO INFORMADO", "NÃO INFORMADO",
        "SEM GRUPO"));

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

    /** Só os dígitos — CNPJ/CPF, CEP e telefone podem vir com máscara. */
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
     * A normalização de unidade do SCRIPT, que trocava por 'UN' o lixo que o cadastro acumulou:
     * {@code '0','789','1UN','.','%','','UN.','UN1','210',',UN','UND'}.
     *
     * <p>Aqui a regra é a mesma, só que por forma em vez de por lista fechada — a lista do script
     * é dos clientes que ele atendeu, e o próximo cliente traz lixo novo. Vira 'UN' tudo que não
     * tem letra nenhuma (número, ponto, vírgula, porcentagem) e o que é 'UN' com sujeira em volta.
     */
    static String unidade(String raw) {
        String v = raw == null ? "" : raw.trim().toUpperCase();
        if (v.isEmpty()) return "UN";
        String letras = v.replaceAll("[^A-Z]", "");
        if (letras.isEmpty()) return "UN";                 // '0', '789', '210', '.', '%', ','
        if ("UN".equals(letras) || "UND".equals(letras)) return "UN";  // 'UN.', 'UN1', ',UN', 'UND'
        return letras.length() > 10 ? letras.substring(0, 10) : letras;
    }
}

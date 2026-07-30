package br.com.lcsistemas.syspdv.sql;

import br.com.lcsistemas.syspdv.config.MigracaoConfig;
import java.io.*;
import java.nio.charset.Charset;
import java.nio.file.Path;
import java.sql.*;
import java.util.*;

/** Serializa lc_sistemas (H2) no formato XML do LC WEB. Additive: só roda se gerarLcWeb. */
public class XmlFileWriter {
    private static final Charset ISO = Charset.forName("ISO-8859-1");
    // Ordem EXATA das seções conforme a amostra:
    private static final String[][] SECOES = {
        // {wrapper, registro, tabelaH2 (ou "" p/ referência/estático)}
        {"Categorias","categoria","categoria"},
        {"Subcategorias","subcategoria","subcategoria"},
        {"Fabricantes","fabricante","fabricante"},
        {"Unidades","unidade","unidade"},
        {"Fornecedores","fornecedor","fornecedor"},
        {"NCMs","ncm","ncm"},
        {"CESTs","cest","cest"},
        {"CFOPs","cfop","cfop"},
        {"CSTs","cst","cst"},
        {"GruposTributacao","grupoTributacao","grupotributacao"},
        {"Produtos","produto","produto"},
        {"EstoqueSaldo","estoqueSaldo","estoquesaldo"},
        {"Cliente","cliente","cliente"},
        {"LocalEstoque","localEstoque","localestoque"},
        {"Empresa","empresa","empresa"},
        {"Pagamento","pagameno","pagamento"},   // typo real "pagameno" preservado (EstruturaExportacao.java)
        {"Receber","receber","receber"},        // LC WEB inclui financeiro (podeFinanceiro=true)
        {"Pagar","pagar","pagar"},
    };

    // Renome de coluna -> elemento, por tabela (typos/nomes divergentes do H2 vs. formato LC WEB).
    private static final Map<String, Map<String, String>> RENOME = new HashMap<>();
    static {
        Map<String, String> cst = new HashMap<>();
        cst.put("codigotributario", "codigo_tributario");
        cst.put("codigofiscal", "codigo_fiscal");
        RENOME.put("cst", cst);
    }

    private static String nomeEl(String tabela, String col) {
        Map<String, String> m = RENOME.get(tabela);
        return (m != null && m.containsKey(col)) ? m.get(col) : col;
    }

    private final Path out;
    private final MigracaoConfig cfg;
    public XmlFileWriter(Path out, MigracaoConfig cfg) { this.out = out; this.cfg = cfg; }

    public void writeFromConnection(Connection h2) throws IOException, SQLException {
        try (BufferedWriter w = new BufferedWriter(new OutputStreamWriter(
                new FileOutputStream(out.toFile()), ISO))) {
            w.write("<?xml version=\"1.0\" encoding=\"ISO-8859-1\" standalone=\"yes\"?>\n");
            w.write("<Tabelas>\n");
            w.write("    <timezone>America/Sao_Paulo</timezone>\n");
            for (String[] s : SECOES) writeSecao(w, h2, s[0], s[1], s[2]);
            w.write("</Tabelas>\n");
        }
    }

    /** Genérico: SELECT * da tabela; para cada linha emite <registro> com colunas em ordem alfabética. */
    private void writeSecao(BufferedWriter w, Connection h2, String wrapper, String registro, String tabela)
            throws IOException, SQLException {
        // Caso especial: Empresa não é uma tabela genérica — emite o CNPJ de destino do config.
        // PENDENCIA: nome exato do subelemento de CNPJ dentro de <empresa> ainda não confirmado
        // contra o importador LC WEB (a amostra veio vazia); <cnpj> é o palpite documentado (Task 9).
        if (wrapper.equals("Empresa")) {
            w.write("    <" + wrapper + ">\n");
            String cnpj = cfg.getCnpjDestino() != null && !cfg.getCnpjDestino().isEmpty()
                ? cfg.getCnpjDestino() : cfg.getEmpresaCnpj();
            w.write("        <empresa>\n");
            w.write("            <cnpj>" + esc(cnpj) + "</cnpj>\n"); // PENDENCIA: confirmar nome do subelemento
            w.write("        </empresa>\n");
            w.write("    </" + wrapper + ">\n");
            return;
        }
        w.write("    <" + wrapper + ">\n");
        if (!tabela.isEmpty()) {
            String sql = "SELECT * FROM lc_sistemas." + tabela;
            try (Statement st = h2.createStatement(); ResultSet rs = st.executeQuery(sql)) {
                ResultSetMetaData md = rs.getMetaData();
                // pares [elemento, coluna], ordenados alfabeticamente pelo NOME DE ELEMENTO final
                // (após aplicar renome), não pelo nome cru da coluna.
                List<String[]> campos = new ArrayList<>();
                for (int i = 1; i <= md.getColumnCount(); i++) {
                    String col = md.getColumnLabel(i).toLowerCase();
                    campos.add(new String[]{ nomeEl(tabela, col), col });
                }
                campos.sort((x, y) -> x[0].compareTo(y[0]));
                while (rs.next()) {
                    w.write("        <" + registro + ">\n");
                    for (String[] f : campos) {
                        String el = f[0];
                        String col = f[1];
                        w.write("            <" + el + ">" + esc(fmt(rs, col)) + "</" + el + ">\n");
                    }
                    w.write("        </" + registro + ">\n");
                }
            }
        }
        w.write("    </" + wrapper + ">\n");
    }

    /** Formata o valor conforme o tipo (datetime/date/decimal/inteiro/string). */
    private static String fmt(ResultSet rs, String col) throws SQLException {
        Object v = rs.getObject(col);
        if (v == null) return "";
        if (v instanceof java.sql.Timestamp) return new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss.S").format((java.util.Date) v);
        if (v instanceof java.sql.Date)      return v.toString();
        if (v instanceof Number) {
            double d = ((Number) v).doubleValue();
            if (v instanceof Integer || v instanceof Long || v instanceof Short) return String.valueOf(((Number) v).longValue());
            // decimais: "0.0" style
            if (d == Math.floor(d) && !Double.isInfinite(d)) return String.valueOf(d); // 1.0, 0.0
            return String.valueOf(d);
        }
        return String.valueOf(v);
    }

    private static String esc(String s) {
        if (s == null) return "";
        return s.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;");
    }
}

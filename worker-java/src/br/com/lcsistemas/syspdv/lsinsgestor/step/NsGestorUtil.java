package br.com.lcsistemas.syspdv.lsinsgestor.step;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.text.Normalizer;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * LSI NS GESTOR — as regras que não dependem de banco, num lugar só.
 *
 * <h3>A ponte de pessoa</h3>
 *
 * <p>O título financeiro desta origem não aponta para cliente nem para fornecedor: aponta
 * para {@code IDCLIENTEFORNECEDOR}, uma tabela-ponte em que cada linha é <b>cliente OU
 * fornecedor</b>. Por isso toda chave de pessoa neste pacote é um texto com prefixo —
 * {@code "C:12"} para o cliente 12, {@code "F:5"} para o fornecedor 5 — e a mesma chave
 * serve para procurar nos dois mapas de destino.
 *
 * <p><b>Isto é o que o script do setor erra.</b> Ele faz {@code id_cliente = id_pessoa}
 * direto, mas na base de referência só 2 dos 369 lançamentos a receber em aberto têm
 * {@code ID_PESSOA} igual ao id do cliente: nos outros o título ia para a ficha de outra
 * pessoa.
 */
final class NsGestorUtil {

    /** Prefixo da chave de pessoa quando ela é cliente na origem. */
    static final String CLIENTE = "C:";
    /** Prefixo da chave de pessoa quando ela é fornecedor na origem. */
    static final String FORNECEDOR = "F:";

    /**
     * O grupo e o subgrupo de id 1 são o "PADRÃO" que o próprio NS GESTOR cria. Não viram
     * categoria: o produto cai na categoria 1 do LC, que é a de fábrica.
     */
    static final int GRUPO_PADRAO = 1;

    /** Situações de parcela que contam como título em aberto: 1 EM ABERTO, 4 RENEGOCIADO. */
    static final String SITUACOES_ABERTAS = "1, 4";

    /**
     * Nomes de cadastro que são registro do sistema, não pessoa: o balcão
     * ("CLIENTE CONSUMIDOR", id 1) e o "FORNECEDOR PADRAO" (id 1).
     * Comparação por <b>nome inteiro</b>, nunca {@code contains}.
     */
    private static final Set<String> NOMES_DE_SISTEMA = new HashSet<String>(Arrays.asList(
        "CLIENTE CONSUMIDOR", "CONSUMIDOR", "CONSUMIDOR FINAL", "CLIENTE BALCAO",
        "BALCAO", "A VISTA", "GERAL", "DIVERSOS", "PADRAO",
        "FORNECEDOR PADRAO", "EMPRESA PADRAO", "CLIENTE PADRAO"));

    private NsGestorUtil() { }

    static String s(String v) { return v == null ? "" : v.trim(); }

    static String txt(ResultSet rs, String col) throws SQLException {
        return s(rs.getString(col));
    }

    /** A chave de pessoa usada nos dois mapas de destino. */
    static String chaveCliente(int idCliente)       { return CLIENTE + idCliente; }
    static String chaveFornecedor(int idFornecedor) { return FORNECEDOR + idFornecedor; }

    static String soDigitos(String v) {
        String t = s(v);
        StringBuilder sb = new StringBuilder(t.length());
        for (int i = 0; i < t.length(); i++) {
            char c = t.charAt(i);
            if (c >= '0' && c <= '9') sb.append(c);
        }
        return sb.toString();
    }

    private static boolean soZeros(String digitos) {
        for (int i = 0; i < digitos.length(); i++) {
            if (digitos.charAt(i) != '0') return false;
        }
        return true;
    }

    /**
     * CPF ou CNPJ, só quando o tamanho faz sentido. O balcão desta base vem com 14 zeros,
     * que não é documento.
     */
    static String documento(String v) {
        String d = soDigitos(v);
        if (d.length() != 11 && d.length() != 14) return "";
        return soZeros(d) ? "" : d;
    }

    /**
     * O código de barras do LC é {@code varchar(15)}. Cortar um GTIN faz o produto
     * responder pelo código de outro, então o que não couber entra vazio.
     */
    static String codigoBarras(String v) {
        String t = soDigitos(v);
        return (t.isEmpty() || t.length() > 15) ? "" : t;
    }

    /**
     * O IBGE do município só vale com 7 dígitos.
     *
     * <p>Na tabela {@code CIDADE} desta base, 14 das 18 linhas têm 7 dígitos, 3 estão
     * vazias e MANACAPURU tem <b>8</b> ({@code 13026013}), que não é código de IBGE
     * nenhum. Chutar um de 7 inventaria um município: essas caem na cidade padrão do
     * portal.
     */
    static Integer ibge(String v) {
        String d = soDigitos(v);
        if (d.length() != 7) return null;
        try {
            int n = Integer.parseInt(d);
            return n > 0 ? Integer.valueOf(n) : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** MAIÚSCULA sem acento, para comparar nome com nome. */
    static String nome(String v) {
        String t = Normalizer.normalize(s(v), Normalizer.Form.NFD)
                             .replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
        return t.replaceAll("\\s+", " ").trim().toUpperCase();
    }

    /** O balcão e o "fornecedor padrão" não são cadastro de verdade (contrato, seção 5). */
    static boolean ehRegistroDeSistema(String razao, String fantasia) {
        return NOMES_DE_SISTEMA.contains(nome(razao))
            || NOMES_DE_SISTEMA.contains(nome(fantasia));
    }

    /**
     * O código tributário vem <b>só do regime do portal</b>.
     *
     * <p>Esta origem não tem CST aproveitável: {@code PRODUTO.CST} e {@code CSOSN} são
     * {@code CHAR(4)} com o valor {@code '0'} em 34 produtos e NULL em 82, e as tabelas
     * {@code LEI_FISCAL_CST} e {@code CSTICMS_PRODUTO} estão vazias. O
     * {@code substring(csosn, 2, 3)} do script do setor devolve espaço — por isso os
     * produtos saem sem CST nas migrações feitas à mão.
     */
    static String codigoTributario(boolean simples) {
        return simples ? "102" : "00";
    }

    /** Substituição tributária: é o que leva o CFOP para 355 (contrato, seção 5). */
    static boolean ehSubstituicao(String codigoTributario) {
        String c = s(codigoTributario);
        return "500".equals(c) || "60".equals(c);
    }

    /** O de-para código→id da tabela do regime: {@code B} para Simples, {@code A} para Normal. */
    static Map<String, Integer> cstsDoRegime(Connection my, boolean simples) throws SQLException {
        String tabela = simples ? "B" : "A";
        Map<String, Integer> m = new HashMap<String, Integer>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, codigotributario, tabela FROM lc_sistemas.cst");
            while (rs.next()) {
                String t = rs.getString(3);
                if (t == null || !tabela.equalsIgnoreCase(t.trim())) continue;
                String codigo = rs.getString(2);
                if (codigo != null && !codigo.trim().isEmpty()) {
                    m.put(codigo.trim(), Integer.valueOf(rs.getInt(1)));
                }
            }
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException ignored) { }
            if (st != null) try { st.close(); } catch (SQLException ignored) { }
        }
        return m;
    }

    /** Guarda o {@code double(12,4)} do destino de um valor absurdo da origem. */
    static double clamp(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return 0.0;
        if (v >  99999999.9999) return  99999999.9999;
        if (v < -99999999.9999) return -99999999.9999;
        return v;
    }
}

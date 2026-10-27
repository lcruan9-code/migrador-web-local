package br.com.lcsistemas.syspdv.bst.step;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.text.Normalizer;
import java.util.Map;

/**
 * As regras do BST SYSTEM que não dependem de banco.
 *
 * <p>Ficam aqui, e não espalhadas pelos steps, porque são o que o teste consegue provar sem
 * subir origem nenhuma — e porque três delas já morderam outros sistemas da casa.
 */
final class BstUtil {

    /** O schema onde o {@code GerenciadorAccess} descarrega as tabelas do .mdb. */
    static final String ORIGEM = "bst";

    /** O código de balança tem 7 dígitos: o 1º é o prefixo da etiqueta, os 6 são o produto. */
    static final int TAMANHO_BALANCA = 7;

    /** NCM e CEST "preenchidos de zero" são o jeito da origem dizer que não tem. */
    static final String NCM_VAZIO  = "00000000";
    static final String CEST_VAZIO = "0000000";

    private BstUtil() { }

    static String txt(ResultSet rs, String col) throws SQLException {
        String v = rs.getString(col);
        return v == null ? "" : v.trim();
    }

    static String upper(ResultSet rs, String col) throws SQLException {
        return txt(rs, col).toUpperCase();
    }

    /** Só o número: a origem grava NCM e CEST com ponto, hífen e barra. */
    static String soDigitos(String v) {
        if (v == null) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < v.length(); i++) {
            char c = v.charAt(i);
            if (Character.isDigit(c)) sb.append(c);
        }
        return sb.toString();
    }

    /** NCM válido: 8 dígitos e não o placeholder de zeros. 717 das 1.159 linhas são zero. */
    static String normNcm(String v) {
        String d = soDigitos(v);
        return d.length() == 8 && !NCM_VAZIO.equals(d) ? d : "";
    }

    /** CEST válido: 7 dígitos e não o placeholder de zeros. 855 das 1.159 linhas são zero. */
    static String normCest(String v) {
        String d = soDigitos(v);
        return d.length() == 7 && !CEST_VAZIO.equals(d) ? d : "";
    }

    /**
     * Código de barras: só o que tem tamanho de GTIN entra.
     *
     * <p>O {@code codun} é o código interno e o de barras ao mesmo tempo. Nesta base ele tem
     * 13 dígitos em 1.088 linhas, 12 em 12 e 8 em 22; as outras (1, 6, 7 e 11 caracteres) são
     * numeração da loja e não cabem no campo de barras.
     */
    static String normBarras(String v) {
        String d = soDigitos(v);
        int n = d.length();
        return (n == 8 || n == 12 || n == 13 || n == 14) ? d : "";
    }

    /** Produto de balança: o {@code codun} de 7 posições é a etiqueta pesada. */
    static boolean ehDaBalanca(String codun) {
        return codun != null && codun.trim().length() == TAMANHO_BALANCA;
    }

    /** O código do produto de balança é a etiqueta sem o prefixo (regra literal do script). */
    static String codigoDaBalanca(String codun) {
        String c = codun == null ? "" : codun.trim();
        return c.length() > 1 ? c.substring(1) : c;
    }

    /**
     * Diz se o nome é nome de produto de verdade.
     *
     * <p>A origem deixa registro de serviço com nome de pontuação — nesta base há um cujo
     * nome é só {@code ":"}, no {@code codun} '0'. O script do setor só conta caracteres, e
     * por isso esse entra; aqui exige-se pelo menos uma letra ou um dígito.
     */
    static boolean temNome(String nome) {
        if (nome == null) return false;
        for (int i = 0; i < nome.length(); i++) {
            if (Character.isLetterOrDigit(nome.charAt(i))) return true;
        }
        return false;
    }

    /** Sem acento, sem caixa e sem espaço nas pontas — para comparar nome com nome. */
    static String chave(String v) {
        if (v == null) return "";
        String s = Normalizer.normalize(v.trim(), Normalizer.Form.NFD)
                             .replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
        return s.toUpperCase();
    }

    /**
     * O cadastro genérico da origem não vira cadastro no LC.
     *
     * <p>Nesta base o único fornecedor é "Diversos", um lugar para pendurar produto sem
     * fornecedor de verdade. Migrar isso cria um fornecedor fantasma no cliente.
     */
    static boolean generico(String nome, String[] genericos) {
        String k = chave(nome);
        if (k.isEmpty()) return true;
        for (int i = 0; i < genericos.length; i++) {
            if (chave(genericos[i]).equals(k)) return true;
        }
        return false;
    }

    /**
     * O balcão da origem não entra: o LC já traz o seu consumidor de fábrica.
     *
     * <p>A comparação é de palavra inteira. Com {@code startsWith} a "CONSUMIDORA DE
     * ALIMENTOS LTDA" virava balcão — já aconteceu em outro sistema.
     */
    static boolean ehBalcao(String nome) {
        String k = chave(nome);
        if (k.isEmpty()) return true;
        return k.equals("CONSUMIDOR") || k.equals("CONSUMIDOR FINAL")
            || k.equals("CLIENTE BALCAO") || k.equals("BALCAO") || k.equals("A VISTA");
    }

    /**
     * O CSOSN do produto, pelo de-para do script do setor.
     *
     * <p>A origem guarda o código na coluna {@code ST}: nesta base, vazio em 687 produtos e
     * {@code 500} em 472. O que não existir na tabela do regime cai em 102.
     */
    static String csosnDoScript(String st, Map<String, Integer> csosnsDoLc) {
        String v = st == null ? "" : st.trim();
        if (v.isEmpty()) return "102";
        if (v.equals("60")) return "500";
        if (v.equals("41")) return "400";
        return csosnsDoLc.containsKey(v) ? v : "102";
    }

    /**
     * No regime NORMAL o código ainda atravessa o de-para CSOSN → CST.
     *
     * <p>O script do setor só escreve o caminho do Simples (tabela B). A casa exige que o
     * regime escolhido no portal mande: aqui o CSOSN resolvido vira o CST equivalente da
     * tabela A.
     */
    static String cstNormalDoCsosn(String csosn) {
        String v = csosn == null ? "" : csosn.trim();
        if (v.equals("500")) return "60";
        if (v.equals("400")) return "41";
        if (v.equals("300")) return "41";
        if (v.equals("900")) return "90";
        return "00";
    }

    /** Substituição tributária: é o que leva CFOP 355 em vez de 289. */
    static boolean ehSubstituicao(String codigoTributario) {
        String v = codigoTributario == null ? "" : codigoTributario.trim();
        return v.equals("500") || v.equals("60");
    }

    /** PIS/COFINS com dois dígitos: a origem grava "4" onde o LC quer "04". */
    static String cstPisCofins(String v) {
        String d = soDigitos(v);
        if (d.isEmpty()) return "";
        return d.length() == 1 ? "0" + d : d.substring(0, 2);
    }

    /** Os códigos da tabela do regime: B para o Simples, A para o Normal. */
    static Map<String, Integer> cstsDoRegime(Connection my, boolean simples) throws SQLException {
        String tabela = simples ? "B" : "A";
        Map<String, Integer> m = new java.util.HashMap<String, Integer>();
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

    /** Diz se a tabela existe no schema de origem — o .mdb do cliente varia. */
    static boolean temTabela(Connection origem, String tabela) {
        Statement st = null;
        ResultSet rs = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT COUNT(*) FROM INFORMATION_SCHEMA.TABLES WHERE UPPER(TABLE_SCHEMA) = '"
                + ORIGEM.toUpperCase() + "' AND UPPER(TABLE_NAME) = '" + tabela.toUpperCase() + "'");
            return rs.next() && rs.getInt(1) > 0;
        } catch (SQLException e) {
            return false;
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException ignored) { }
            if (st != null) try { st.close(); } catch (SQLException ignored) { }
        }
    }
}

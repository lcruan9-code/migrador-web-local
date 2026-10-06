package br.com.lcsistemas.syspdv.jc.step;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/** Texto, datas e as correções de digitação do JC Sistemas. */
final class JcUtil {

    private JcUtil() { }

    static String txt(String v) { return v == null ? "" : latin1(v.trim()); }

    /**
     * Tira o que o destino nao consegue guardar.
     *
     * <p>As colunas de texto do LC sao <b>latin1</b>. O banco do JC e' nvarchar e chega a
     * guardar o <b>caractere de substituicao</b> (U+FFFD) — o losango com interrogacao que
     * aparece quando um acento ja' se perdeu la' dentro: "MARIA DAS GRA?AS", "S?O FRANCISCO".
     * Ele nao existe em latin1, e o MySQL responde "Incorrect string value" e <b>recusa a linha
     * inteira</b>: no banco de referencia eram 29 clientes perdidos por causa de um caractere
     * no nome, no endereco ou no bairro.
     *
     * <p>O acento original nao da' para recuperar (ele ja' nao esta' na origem), entao o
     * caractere simplesmente sai — o cadastro entra com "MARIA DAS GRAAS", que o operador acha
     * e corrige, em vez de nao entrar. Mesma regra do saneamento de tamanho: ajusta o valor,
     * nunca rejeita o registro.
     */
    static String latin1(String v) {
        StringBuilder sb = null;
        for (int i = 0; i < v.length(); i++) {
            char c = v.charAt(i);
            // latin1 e' exatamente U+0000..U+00FF: acento portugues passa, o resto nao cabe.
            if (c <= LATIN1_ULTIMO) { if (sb != null) sb.append(c); continue; }
            if (sb == null) sb = new StringBuilder(v.length()).append(v, 0, i);
        }
        return sb == null ? v : sb.toString();
    }

    /** Ultimo ponto de codigo que o latin1 representa. */
    private static final char LATIN1_ULTIMO = 0x00FF;

    static String hoje()      { return new SimpleDateFormat("yyyy-MM-dd").format(new java.util.Date()); }
    static String agora()     { return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new java.util.Date()); }
    static String horaAgora() { return new SimpleDateFormat("HH:mm:ss").format(new java.util.Date()); }

    static String data(ResultSet rs, String coluna) {
        try {
            java.sql.Date d = rs.getDate(coluna);
            return d == null ? null : d.toString();
        } catch (SQLException e) {
            return null;
        }
    }

    /** A data da origem com a hora de agora; sem data, agora. */
    static String dataHora(ResultSet rs, String coluna) {
        String d = data(rs, coluna);
        return d == null ? agora() : d + " " + horaAgora();
    }

    /**
     * SCRIPT (bloco CORREÇÃO): a unidade do JC está cheia de digitação errada — número, letra
     * solta, espaço no meio. Tudo o que está nesta lista vira UN, e a segunda lista vira CX.
     * O que não está em nenhuma das duas entra como veio.
     */
    private static final Set<String> VIRA_UN = new HashSet<String>(Arrays.asList(
        ",UN", "0", "178", "1UN", "G", "UU", "UI", "M", "N", "U", "201", "U N", "36", "789",
        "02", "1", "10", "100", "10G", "12", "2", "20", "200", "28", "280", "3", "300", "360",
        "4", "5", "50", "6", "60", "8", "IN", "INI", "UNI", "UNID"));

    private static final Set<String> VIRA_CX = new HashSet<String>(Arrays.asList(
        "CX", "VX", "C", "CCX"));

    /** Unidade já corrigida e em maiúscula; vazio quando não dá para aproveitar. */
    static String unidade(String raw) {
        String u = txt(raw).toUpperCase();
        if (u.isEmpty()) return "";
        if (VIRA_UN.contains(u)) return "UN";
        if (VIRA_CX.contains(u)) return "CX";
        return u;
    }

    /** SCRIPT: NCM sem vírgula, completado com zero à esquerda até 8. */
    static String ncm(String raw) {
        String v = txt(raw).replaceAll("[^0-9]", "");
        if (v.length() == 6) v = "00" + v;
        else if (v.length() == 7) v = "0" + v;
        return (v.length() == 8 && !"00000000".equals(v)) ? v : "";
    }

    /** SCRIPT: CEST sem vírgula nem ponto, completado com zero à esquerda até 7. */
    static String cest(String raw) {
        String v = txt(raw).replaceAll("[^0-9]", "");
        if (v.length() == 5) v = "00" + v;
        else if (v.length() == 6) v = "0" + v;
        return (v.length() == 7 && !"0000000".equals(v)) ? v : "";
    }

    /**
     * O CST/CSOSN da origem ({@code PRODUTOS.DARF}) é um <b>float</b>: chega como "102.0".
     * Aqui vira só o dígito, sem a parte decimal e sem zero à esquerda.
     */
    static String darf(String raw) {
        String v = txt(raw);
        int ponto = v.indexOf('.');
        if (ponto >= 0) v = v.substring(0, ponto);
        int virgula = v.indexOf(',');
        if (virgula >= 0) v = v.substring(0, virgula);
        v = v.replaceAll("[^0-9]", "");
        int i = 0;
        while (i < v.length() && v.charAt(i) == '0') i++;
        return v.substring(i);
    }

    /* ── O schema do JC muda de cliente para cliente ──────────────────────────
     *
     * A versao antiga guarda informacao fiscal em colunas de nome enganoso do produto —
     * NCM em PROPRZCON, CEST em FREQCOMP, CST/CSOSN em DARF —, e a nova tem as colunas com o
     * nome certo (NCM, CEST, CSOSN, CST) mais o fabricante em MARCA no lugar de CODLAB.
     * Nenhum cliente tem as duas: pedir a coluna errada derruba a migracao inteira com
     * "Invalid column name", no meio do caminho.
     *
     * Por isso o SELECT se monta a partir do que a tabela realmente tem, e o nome antigo vem
     * primeiro — e' o que o script do setor mapeou e o que ja' migrou cliente. */

    /** O que falta vira NULL com tipo: sem o CAST o driver nao sabe o tipo da coluna. */
    private static final String NULO = "CAST(NULL AS VARCHAR(50))";

    /**
     * Projecao adaptativa: {@code "<primeira coluna que existe> AS <alias>"}.
     *
     * @param cols      colunas da tabela, em MAIUSCULAS (de {@code StepBase.probeColumns})
     * @param alias     nome pelo qual o step le o valor, igual em todas as versoes
     * @param candidatas nomes possiveis, do mais antigo (ja' validado) para o mais novo
     */
    static String proj(Set<String> cols, String alias, String... candidatas) {
        for (String c : candidatas)
            if (cols != null && cols.contains(c.toUpperCase())) return c + " AS " + alias;
        return NULO + " AS " + alias;
    }

    /** Colunas onde cada versao do JC guarda o NCM do produto. */
    static final String[] COL_NCM  = { "PROPRZCON", "NCM" };
    /** Colunas onde cada versao do JC guarda o CEST do produto. */
    static final String[] COL_CEST = { "FREQCOMP", "CEST" };
    /** Colunas onde cada versao do JC guarda o codigo do fabricante (tabela Marca). */
    static final String[] COL_FAB  = { "CODLAB", "MARCA" };
    /** Colunas de data de cadastro do produto. */
    static final String[] COL_DATA = { "DTREACOM", "DATAENTRADA", "DATAALTERACAO" };
}

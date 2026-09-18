package br.com.lcsistemas.syspdv.interage.step;

import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Base dos steps do INTERAGE — sistema ISOLADO em pacote próprio.
 * Só o framework compartilhado é reutilizado ({@link StepBase} e os steps de ajuste).
 *
 * <p><b>Fonte de verdade:</b> {@code Script\INTERAGE\3 - Scrip INTERAGE.txt}. O script roda
 * sobre uma staging MySQL (schema {@code interage_010}) montada a partir do Firebird do
 * cliente; aqui a leitura é <b>direta do Firebird</b>, então:
 * <ul>
 *   <li>todo filtro de texto vira {@code UPPER(TRIM(COL)) = 'VALOR'} — comparação no Firebird
 *       é sensível a maiúsculas e {@code CHAR} vem preenchido com espaços (memória §3.1);</li>
 *   <li>os {@code ALTER TABLE … ADD COLUMN id_*} + {@code UPDATE … JOIN} que o script faz na
 *       staging viram <b>mapas em memória</b> no {@code ctx} — a origem é somente leitura;</li>
 *   <li>os {@code UPDATE} de correção que o script aplica antes/depois do INSERT viram
 *       tratamento dentro do step (memória §3.4), nunca opcionais.</li>
 * </ul>
 *
 * <p><b>Tipos da origem (verificados no banco real):</b> {@code CODPRO}, {@code CODCLI} e
 * {@code CODGRU} são <b>VARCHAR</b>, não inteiros — as chaves dos mapas são {@code String} e
 * qualquer conversão passa por {@code toIntOrNull}. {@code CODFAB}/{@code FABPRO} e
 * {@code CODFOR}/{@code FORPRO01} são {@code INTEGER}.
 */
public abstract class InterageStepBase extends StepBase {

    /** Carimbo do script na observação de cliente. O typo "INTEGARE" é literal do .txt. */
    protected static final String CARIMBO_CLIENTE = "MIGRACAO INTEGARE";
    /** Histórico do financeiro, literal do .txt. */
    protected static final String CARIMBO_FINANCEIRO = "MIGRACAO INTERAGE";

    // ── Leitura tolerante da origem ───────────────────────────────────────────

    protected static String s(String v) { return v == null ? "" : v.trim(); }

    /** Texto de uma coluna; nunca null, sempre trim. */
    protected static String txt(ResultSet rs, String col) {
        try { return s(rs.getString(col)); } catch (SQLException e) { return ""; }
    }

    protected static String digits(String v) {
        return v == null ? "" : v.replaceAll("[^0-9]", "");
    }

    /** {@code TRIM(LEADING 0 FROM x)} do script — "0" quando só havia zeros. */
    protected static String semZerosEsquerda(String v) {
        String t = s(v).replaceFirst("^0+", "");
        return t.isEmpty() ? "0" : t;
    }

    protected static Timestamp agoraTs() { return new Timestamp(System.currentTimeMillis()); }

    // ── Escrita defensiva no destino ──────────────────────────────────────────

    protected static void setIntOrNull(PreparedStatement pst, int idx, Integer v) throws SQLException {
        if (v == null) pst.setNull(idx, Types.INTEGER); else pst.setInt(idx, v.intValue());
    }

    protected static void setDataOrNull(PreparedStatement pst, int idx, Date v) throws SQLException {
        if (v == null) pst.setNull(idx, Types.DATE); else pst.setDate(idx, v);
    }

    protected static void setTsOrNull(PreparedStatement pst, int idx, Timestamp v) throws SQLException {
        if (v == null) pst.setNull(idx, Types.TIMESTAMP); else pst.setTimestamp(idx, v);
    }

    /** Carrega mapa texto→id do destino (o equivalente dos {@code UPDATE … JOIN} do script). */
    protected static void loadStrInt(Connection c, String sql, Map<String, Integer> dest, boolean upperKey)
            throws SQLException {
        Statement st = null; ResultSet rs = null;
        try {
            st = c.createStatement();
            rs = st.executeQuery(sql);
            while (rs.next()) {
                String k = s(rs.getString(1));
                if (k.isEmpty()) continue;
                dest.put(upperKey ? k.toUpperCase() : k, Integer.valueOf(rs.getInt(2)));
            }
        } finally { close(rs); close(st); }
    }

    // ── Unidade: correção do .txt e chave de dedup ────────────────────────────

    /**
     * Correção de unidade do script (bloco "CORRIGIR UNIDADE"):
     * {@code ','}, {@code ']'}, {@code 'P'} e a lista
     * {@code 0 1 2 6 78 . 8 N 02 15 7U} viram {@code 'UN'}.
     */
    private static final java.util.Set<String> UNIDADES_INVALIDAS =
        new java.util.HashSet<String>(java.util.Arrays.asList(
            ",", "]", "P", "0", "1", "2", "6", "78", ".", "8", "N", "02", "15", "7U"));

    protected static String corrigirUnidade(String raw) {
        String v = s(raw);
        if (v.isEmpty()) return "";
        String up = v.toUpperCase();
        if (UNIDADES_INVALIDAS.contains(v) || UNIDADES_INVALIDAS.contains(up)) return "UN";
        return up;
    }

    /**
     * QTDEMB normalizado do MESMO jeito no INSERT e no lookup — se divergir, o produto perde
     * a unidade em silêncio. Zero vira 1 (fator de conversão 0 quebraria o cálculo no LC).
     */
    protected static double normalizarQtdEmb(double qtdemb) {
        if (qtdemb <= 0.0) return 1.0;
        return qtdemb;
    }

    /** Chave de dedup/lookup da unidade: {@code DESCRICAO|fator(4 casas)}. */
    protected static String chaveUnidade(String descricao, double fator) {
        return s(descricao).toUpperCase() + "|" + String.format(Locale.ROOT, "%.4f", fator);
    }

    /** {@code concat(unidade,' ',qtdemb)} do script — inteiro sem casas quando o fator é inteiro. */
    protected static String nomeUnidade(String descricao, double fator) {
        String f = (fator == Math.rint(fator) && !Double.isInfinite(fator))
            ? String.valueOf((long) fator)
            : String.format(Locale.ROOT, "%.3f", fator);
        return s(descricao) + " " + f;
    }

    // ── CEST: limpeza do .txt ─────────────────────────────────────────────────

    /**
     * Limpeza de CEST do script, na ordem do .txt: remove {@code . ' , 6t [ ~ " g} e as
     * palavras {@code outros} e {@code cacau}. Depois disso o resto tem de ser numérico, então
     * qualquer caractere que sobrou fora de dígito também sai (defensivo — o .txt lista só o
     * lixo que aquele cliente tinha, e o próximo cliente traz outro).
     *
     * <p>Descarte (menos de 6 caracteres) fica com quem chama: o script filtra
     * {@code length(cest) >= 6} no INSERT.
     */
    protected static String limparCest(String raw) {
        String v = s(raw);
        if (v.isEmpty()) return "";
        v = v.replace(".", "").replace("'", "").replace(",", "");
        v = replaceIgnoreCase(v, "6t");
        v = v.replace("[", "").replace("~", "");
        v = replaceIgnoreCase(v, "outros");
        v = v.replace("\"", "");
        v = replaceIgnoreCase(v, "g");
        v = replaceIgnoreCase(v, "cacau");
        return digits(v);
    }

    private static String replaceIgnoreCase(String v, String alvo) {
        return v.replaceAll("(?i)" + java.util.regex.Pattern.quote(alvo), "");
    }

    // ── Observações no formato do .txt ────────────────────────────────────────

    /**
     * OBS do cliente no formato do script — é o que o gabarito mostra gravado.
     * Os telefones vão <b>também</b> para as colunas próprias
     * ({@code telefone}/{@code tel_comercial}/{@code fax}): regra fixa da casa (memória §4),
     * telefone de cliente nunca fica só na observação.
     */
    /**
     * Primeiro dos campos de telefone que sobra com digitos, ja' limpo.
     *
     * <p>Existe porque a origem tem mais campos de telefone do que o destino tem colunas, e o
     * mapeamento fixo (FONE1 para telefone, FONE2 para o comercial) deixava o cadastro SEM
     * telefone sempre que o cliente so' tinha o segundo preenchido. O numero ficava visivel na
     * obs e invisivel no campo — que e' onde o usuario do LC procura.
     *
     * <p>Aqui vale o que a origem gravou: campo dedicado de telefone com qualquer digito e'
     * aceito, porque quem digitou ali quis dizer telefone.
     */
    protected static String primeiroFone(int maxLen, String... candidatos) {
        for (String c : candidatos) {
            String t = limparTelefone(c, maxLen);
            if (!t.isEmpty()) return t;
        }
        return "";
    }

    /** Minimo de digitos para um texto livre ser aceito como telefone (fixo sem DDD). */
    private static final int DIGITOS_MINIMOS_TEXTO_LIVRE = 8;

    /**
     * Telefone escondido num campo de TEXTO LIVRE (o CONTATO, que guarda "MARIA 99999-1234").
     *
     * <p>Exige {@value #DIGITOS_MINIMOS_TEXTO_LIVRE} digitos — um fixo sem DDD. Sem esse piso,
     * um contato chamado "JOAO 2" viraria o telefone "2" no cadastro do cliente: pior que o
     * campo vazio, porque parece preenchido.
     */
    protected static String foneDeTextoLivre(String texto, int maxLen) {
        String digitos = limparTelefone(texto, maxLen);
        return digitos.length() >= DIGITOS_MINIMOS_TEXTO_LIVRE ? digitos : "";
    }

    protected static String obsCliente(String fone1, String fone2, String fax, String contato) {
        return "FONE-1 :" + s(fone1)
             + "\nFONE-2 :" + s(fone2)
             + "\nFAX :" + s(fax)
             + "\nCONTATO :" + s(contato)
             + "\n" + CARIMBO_CLIENTE;
    }

    /** OBS do fornecedor no formato do script (cidade/UF + os dois fones). */
    protected static String obsFornecedor(String cidade, String uf, String fone1, String fone2) {
        return "CIDADE: " + s(cidade) + " - " + s(uf)
             + "\nFONE1: " + s(fone1)
             + "\nFONE2: " + s(fone2);
    }

    // ── Cidade/estado por NOME + UF ───────────────────────────────────────────

    /**
     * TABCLI/TABFOR guardam o <b>nome</b> da cidade e a UF em texto. O script resolve com
     * {@code join lc_sistemas.cidades cc on cc.nome = c.cidade join lc_sistemas.estados e on
     * e.uf = c.uf where cc.iduf = e.iduf} e, para quem não casa, faz
     * {@code set id_cidade = 217 / id_estado = 14} (Abaetetuba/PA, a cidade daquela revenda).
     *
     * <p>Aqui o default é o par que o operador escolheu no portal — nunca hardcode — mas a
     * regra é a mesma de sempre: <b>quem não casa vai para o padrão, não desaparece</b>
     * (memória §3.5).
     *
     * @return mapa com as chaves {@code "NOME|UF"} e {@code "NOME"} → {@code [id_cidade, id_estado]}
     */
    protected static Map<String, int[]> carregarCidadesPorNome(Connection my) throws SQLException {
        Map<String, int[]> mapa = new HashMap<String, int[]>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery(
                "SELECT c.nome, e.uf, c.id, e.id FROM lc_sistemas.cidades c "
                + "INNER JOIN lc_sistemas.estados e ON e.iduf = c.iduf");
            while (rs.next()) {
                String nome = s(rs.getString(1)).toUpperCase();
                String uf   = s(rs.getString(2)).toUpperCase();
                if (nome.isEmpty()) continue;
                int[] par = new int[]{ rs.getInt(3), rs.getInt(4) };
                mapa.put(nome + "|" + uf, par);
                if (!mapa.containsKey(nome)) mapa.put(nome, par);  // sem UF: primeira ocorrência
            }
        } finally { close(rs); close(st); }
        return mapa;
    }

    /** Resolve por nome+UF, depois só por nome; cai no default do portal se não achar. */
    protected static int[] resolverCidade(Map<String, int[]> mapa, String cidade, String uf,
                                          int cidadeDefault, int estadoDefault) {
        String n = s(cidade).toUpperCase();
        String u = s(uf).toUpperCase();
        if (!n.isEmpty()) {
            int[] par = mapa.get(n + "|" + u);
            if (par == null) par = mapa.get(n);
            if (par != null) return par;
        }
        return new int[]{ cidadeDefault, estadoDefault };
    }

    // ── Parcela ───────────────────────────────────────────────────────────────

    /**
     * {@code CONCAT(SUBSTRING_INDEX(trim(leading 0 from parcela),'/',1), '/',
     * SUBSTRING_INDEX(trim(leading 0 from parcela),'/',-1))} do script.
     * Ex.: {@code '02/04'} → {@code '2/04'} (é o que o gabarito mostra).
     */
    protected static String formatarParcela(String raw) {
        String p = s(raw);
        if (p.isEmpty() || p.indexOf('/') < 0) return "1/1";
        String semZeros = p.replaceFirst("^0+", "");
        int barra = semZeros.indexOf('/');
        if (barra < 0) return "1/1";
        String num = semZeros.substring(0, barra);
        String den = semZeros.substring(semZeros.lastIndexOf('/') + 1);
        if (num.isEmpty()) num = "1";
        if (den.isEmpty()) den = "1";
        return num + "/" + den;
    }

    protected static void close(AutoCloseable c) {
        if (c != null) try { c.close(); } catch (Exception ignore) {}
    }
}

package br.com.lcsistemas.syspdv.cplus.step;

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
import java.util.Map;

/**
 * Base dos steps do C-PLUS — sistema ISOLADO em pacote próprio.
 * Só o framework compartilhado é reutilizado ({@link StepBase} e os steps de ajuste).
 *
 * <p><b>Fonte de verdade:</b> {@code Script\CPLUS\2 - SCRIPT VERSÃO NOVA CPLUS.txt}. A pasta tem
 * três variantes; esta é a que casa com o banco entregue — usa {@code PRODUTOESTOQUE},
 * {@code PRODUTOPRECO}, {@code CALCULOICMS} e {@code CLASSIFICACAOFISCAL}, que existem, enquanto a
 * "VERSÃO ANTIGA" fala de {@code produtos}/{@code clientes} no plural, que não existem aqui.
 *
 * <p>O script roda sobre uma staging MySQL (schema {@code cplus}); aqui a leitura é <b>direta do
 * Firebird</b>, então:
 * <ul>
 *   <li>filtro de texto vira {@code UPPER(TRIM(COL))} — no Firebird a comparação é sensível a
 *       maiúsculas e {@code CHAR} vem preenchido com espaços à direita (memória §3.1);</li>
 *   <li>os {@code ALTER TABLE … ADD COLUMN id_*} + {@code UPDATE … JOIN} da staging viram
 *       <b>mapas em memória</b> — a origem é somente leitura;</li>
 *   <li>os {@code UPDATE} de correção do script viram tratamento dentro do step (memória §3.4).</li>
 * </ul>
 *
 * <p><b>Tipos da origem (verificados no CPlus.FDB):</b> as chaves são {@code CHAR} de largura
 * fixa — {@code CODPROD}/{@code CODFABRICANTE}/{@code CODCALCULOICMS}/{@code CODCLASSIFICACAOFISCAL}
 * {@code CHAR(9)}, {@code CODCLI} {@code CHAR(8)}, {@code CODFORN} {@code CHAR(4)} — e vêm com
 * espaços. Toda chave de mapa passa por {@code trim()}. {@code CODSEC} é o único {@code INTEGER}.
 *
 * <p><b>Não existe no banco:</b> {@code PRODUTO.NCM} e {@code PRODUTO.CEST} são colunas que o
 * script <i>cria</i> na staging — o NCM real vem de {@code CLASSIFICACAOFISCAL}, e <b>CEST não
 * existe em lugar nenhum</b> nesta origem (o script também não insere CEST). {@code ESTOQUE}
 * também é tabela que o script cria na staging para somar {@code PRODUTOESTOQUE} por produto;
 * aqui essa soma é feita em memória.
 */
public abstract class CplusStepBase extends StepBase {

    /** Carimbo do script. O "CPLUZ" com Z é literal do .txt, no financeiro. */
    protected static final String CARIMBO = "MIGRACAO CPLUS";
    protected static final String CARIMBO_FINANCEIRO = "MIGRACAO CPLUZ";

    /** Nomes que o script exclui de fabricante e seção por serem placeholders da origem. */
    private static final java.util.Set<String> NOMES_PLACEHOLDER =
        new java.util.HashSet<String>(java.util.Arrays.asList("GERAL", "DIVERSOS", "PADRAO", "PADRÃO"));

    protected static boolean ehPlaceholder(String nome) {
        return NOMES_PLACEHOLDER.contains(s(nome).toUpperCase());
    }

    // ── Leitura tolerante da origem ───────────────────────────────────────────

    protected static String s(String v) { return v == null ? "" : v.trim(); }

    /** Texto de uma coluna; nunca null, sempre trim (essencial: as chaves são CHAR). */
    protected static String txt(ResultSet rs, String col) {
        try { return s(rs.getString(col)); } catch (SQLException e) { return ""; }
    }

    protected static double num(ResultSet rs, String col) {
        try {
            double v = rs.getDouble(col);
            return (Double.isNaN(v) || Double.isInfinite(v)) ? 0.0 : v;
        } catch (SQLException e) { return 0.0; }
    }

    protected static Date data(ResultSet rs, String col) {
        try { return rs.getDate(col); } catch (SQLException e) { return null; }
    }

    protected static String digits(String v) { return v == null ? "" : v.replaceAll("[^0-9]", ""); }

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

    /** Mapa texto→id do destino (o equivalente dos {@code UPDATE … JOIN} do script). */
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

    /** Mapa código-da-origem → texto, lido de uma tabela de apoio do Firebird. */
    protected static Map<String, String> loadStrStr(Connection fb, String sql) throws SQLException {
        Map<String, String> out = new HashMap<String, String>();
        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(sql);
            while (rs.next()) {
                String k = s(rs.getString(1));
                if (!k.isEmpty()) out.put(k, s(rs.getString(2)));
            }
        } finally { close(rs); close(st); }
        return out;
    }

    // ── CST a partir do nome do cálculo de ICMS ───────────────────────────────

    /**
     * O C-PLUS não guarda CST no produto: guarda um {@code CODCALCULOICMS} que aponta para
     * {@code CALCULOICMS.NOMECALCULOICMS}, um texto livre. O script deduz o código pelo texto,
     * em dois blocos — um de CSOSN e um de CST — e o segundo sobrescreve o primeiro.
     *
     * <p>Aqui os dois blocos são preservados e a escolha é pelo <b>regime do job</b>, que é a
     * regra fixa da casa (memória §3.6): SIMPLES usa CSOSN, NORMAL usa CST. Rodar os dois em
     * sequência, como o texto do script faz, jogaria todo cliente do Simples na tabela de CST.
     *
     * <pre>
     * nome contém "Padr"     → SIMPLES '102' · NORMAL '00'
     * nome contém "subst"    → SIMPLES '500' · NORMAL '60'
     * nome contém "Não Trib" → SIMPLES '400' · NORMAL '41'
     * qualquer outro         → sem CST (o produto fica sem tributação, como no script)
     * </pre>
     *
     * <p>Comparação sem acento e sem caixa porque o texto é digitado pelo operador da origem —
     * "Não Tributado", "NAO TRIBUTADO" e "não trib." têm de cair no mesmo lugar.
     */
    protected static String cstDoCalculoIcms(String nomeCalculoIcms, boolean simples) {
        String n = semAcento(s(nomeCalculoIcms)).toUpperCase();
        if (n.isEmpty()) return "";
        if (n.contains("PADR"))     return simples ? "102" : "00";
        if (n.contains("SUBST"))    return simples ? "500" : "60";
        if (n.contains("NAO TRIB")) return simples ? "400" : "41";
        return "";
    }

    protected static String semAcento(String v) {
        return java.text.Normalizer.normalize(v, java.text.Normalizer.Form.NFD)
            .replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
    }

    /** {@code CASE id_cst WHEN 9 THEN 355 WHEN 22 THEN 355 ELSE 289 END} do script. */
    protected static Integer cfopDoCst(Integer idCst) {
        if (idCst == null) return null;
        int v = idCst.intValue();
        return Integer.valueOf((v == 9 || v == 22) ? 355 : 289);
    }

    // ── Cidade por NOME (esta origem não tem UF no cadastro) ──────────────────

    /**
     * {@code CLIENTE} e {@code FORNECEDOR} do C-PLUS guardam <b>só o nome da cidade</b> — não
     * existe coluna de UF nesses cadastros (verificado no banco). O script resolve com
     * {@code join lc_sistemas.cidades c on c.nome = f.cidade} e deixa um {@code default} para
     * quem não casar (no arquivo dele, Matinhos/PR).
     *
     * <p>Aqui o default é o par que o operador escolheu no portal — nunca hardcode — e vale a
     * regra de sempre: <b>quem não casa vai para o padrão, não desaparece</b> (memória §3.5).
     *
     * <p>Cidade homônima em estados diferentes cai na primeira ocorrência, que é exatamente o
     * que o join do script faz. Sem UF na origem não há como desempatar.
     */
    protected static Map<String, int[]> carregarCidadesPorNome(Connection my) throws SQLException {
        Map<String, int[]> mapa = new HashMap<String, int[]>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery(
                "SELECT c.nome, c.id, e.id FROM lc_sistemas.cidades c "
                + "INNER JOIN lc_sistemas.estados e ON e.iduf = c.iduf");
            while (rs.next()) {
                String nome = s(rs.getString(1)).toUpperCase();
                if (nome.isEmpty() || mapa.containsKey(nome)) continue;
                mapa.put(nome, new int[]{ rs.getInt(2), rs.getInt(3) });
            }
        } finally { close(rs); close(st); }
        return mapa;
    }

    protected static int[] resolverCidade(Map<String, int[]> mapa, String cidade,
                                          int cidadeDefault, int estadoDefault) {
        int[] par = mapa.get(s(cidade).toUpperCase());
        return par != null ? par : new int[]{ cidadeDefault, estadoDefault };
    }

    // ── Observações no formato do .txt ────────────────────────────────────────

    /**
     * OBS do cliente no formato do script. Os telefones vão <b>também</b> para as colunas
     * próprias ({@code telefone}/{@code tel_comercial}/{@code fax}) — regra fixa da casa
     * (memória §4): telefone de cliente nunca fica só na observação.
     */
    protected static String obsCliente(String telefone, String fax, String contato) {
        return "TELEFONE: " + s(telefone) + "\nFAX: " + s(fax) + "\nCONTATO: " + s(contato);
    }

    /** OBS do fornecedor no formato do script (com o carimbo datado que o .txt monta). */
    protected static String obsFornecedor(String telefone, String fax) {
        return "TELEFONE: " + s(telefone) + "\nFAX: " + s(fax)
             + "\n" + CARIMBO + ": " + new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new java.util.Date());
    }

    protected static void close(AutoCloseable c) {
        if (c != null) try { c.close(); } catch (Exception ignore) {}
    }
}

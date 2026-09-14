package br.com.lcsistemas.syspdv.mercadinho.step;

import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.Map;

/**
 * Base dos steps do MERCADINHO — sistema ISOLADO em pacote próprio.
 * Só o framework compartilhado é reutilizado ({@link StepBase} e os steps de ajuste).
 *
 * <p><b>Fonte de verdade:</b> {@code Script\MERCADINHO\1 - SCRIPT.txt}. O script roda sobre uma
 * staging MySQL (schema {@code mercadinho}) criada pelo FullConvert; aqui a leitura é <b>direta do
 * Firebird 2.5</b>, então:
 * <ul>
 *   <li>os {@code ALTER TABLE mercadinho.produto ADD COLUMN id_*} + {@code UPDATE … JOIN} viram
 *       <b>mapas em memória</b> — a origem é somente leitura;</li>
 *   <li>comparação de texto vira {@code UPPER(TRIM(…))}: no MySQL a colação ignora caixa, no
 *       Firebird/Java não (memória §3.1). É o que impede a categoria {@code GERAL} — gravada em
 *       maiúsculas na origem — de escapar do filtro {@code not in('Diversos','Geral','Padrao')};</li>
 *   <li>os filtros do script ({@code length(trim(descricao))>=1}) viram {@code WHERE} + skip no
 *       laço (memória §3.4).</li>
 * </ul>
 *
 * <p><b>O que o script NÃO insere:</b> {@code ncm}, {@code cest}, {@code fabricante},
 * {@code cliente}, {@code fornecedor}, {@code receber} e {@code pagar}. Para essas tabelas ele só
 * faz {@code delete}/{@code alter} — nenhum {@code INSERT}. Elas terminam em <b>zero</b>, e isso é
 * o dado, não falha. Por isso este pacote tem apenas cadastros (categoria/unidade) e produto.
 *
 * <p><b>Armadilha medida no banco real:</b> o {@code INSERT} de produto do script usa
 * {@code id_fornecedor}, mas essa coluna não existe na origem — a real é {@code FK_FORNECEDOR}, e o
 * script nunca faz {@code ALTER}/{@code UPDATE} dela. Como nenhum fornecedor é migrado, o produto
 * grava {@code NULL} ali. Ler {@code id_fornecedor} da origem quebraria a query.
 */
public abstract class MercadinhoStepBase extends StepBase {

    /**
     * Nomes que o script exclui da categoria: {@code descricao not in('Diversos','Geral','Padrao')}.
     *
     * <p>Comparação por {@code UPPER(TRIM(…))} — sem essa normalização o grupo {@code GERAL}
     * (maiúsculo na origem) entraria como categoria, porque no MySQL a colação ignora caixa e em
     * Java não. A lista é a literal do script, <b>sem</b> remoção de acento: o que foi medido na
     * origem é exatamente este conjunto.
     */
    private static final java.util.Set<String> NOMES_EXCLUIDOS =
        new java.util.HashSet<String>(java.util.Arrays.asList("DIVERSOS", "GERAL", "PADRAO"));

    protected static boolean ehExcluido(String nome) {
        return NOMES_EXCLUIDOS.contains(s(nome).toUpperCase());
    }

    // ── Leitura tolerante da origem ───────────────────────────────────────────

    protected static String s(String v) { return v == null ? "" : v.trim(); }

    /** Texto de uma coluna; nunca null, sempre trim (CHAR do Firebird vem com espaços à direita). */
    protected static String txt(ResultSet rs, String col) {
        try { return s(rs.getString(col)); } catch (SQLException e) { return ""; }
    }

    protected static Date data(ResultSet rs, String col) {
        try { return rs.getDate(col); } catch (SQLException e) { return null; }
    }

    protected static Timestamp agoraTs() { return new Timestamp(System.currentTimeMillis()); }

    /**
     * Código lido da origem para ser <b>gravado</b> no destino (código do produto, código de
     * barras, NCM, prefixo de balança). Nunca {@code rs.getInt} — regra da casa (memória §4): o
     * valor vem como texto, porque o mesmo campo aparece como {@code INTEGER} num banco e
     * {@code VARCHAR}/{@code NUMERIC} noutro.
     *
     * <p>A única normalização é tirar a escala zerada que um {@code NUMERIC} devolve
     * ({@code "7.000"} → {@code "7"}). <b>Zero à esquerda é preservado</b>: em coluna de texto ele
     * é dado — um NCM {@code "01012100"} vira gênero {@code "01"}, e transformá-lo em número
     * devolveria {@code "10"}, que é outro gênero. Por isso esta função não passa por
     * {@code toIntOrNull} — quem faz isso é {@link #chave(String)}, que só produz chave de mapa.
     */
    protected static String codigoTexto(String v) {
        String t = s(v);
        if (t.isEmpty()) return "";
        if (t.matches("-?\\d+\\.0+")) return t.substring(0, t.indexOf('.'));
        return t;
    }

    /**
     * Forma canônica de um código usado só como <b>chave de mapa</b> — {@code GRUPO.CODIGO} de um
     * lado, {@code PRODUTO.GRUPO} do outro. Os dois lados passam por aqui, então {@code "7"},
     * {@code "007"} e {@code "7.000"} caem na mesma chave; é o que o {@code JOIN} do script faz no
     * MySQL, onde a comparação é numérica.
     *
     * <p>Valor que não é número (ou que não cabe num {@code int}) segue como texto em maiúsculas.
     */
    protected static String chave(String v) {
        String t = codigoTexto(v);
        if (t.isEmpty()) return "";
        Integer n = toIntOrNull(t);
        return n != null ? String.valueOf(n.intValue()) : t.toUpperCase();
    }

    // ── Escrita defensiva no destino ──────────────────────────────────────────

    protected static void setIntOrNull(PreparedStatement pst, int idx, Integer v) throws SQLException {
        if (v == null) pst.setNull(idx, Types.INTEGER); else pst.setInt(idx, v.intValue());
    }

    protected static void setDoubleOrNull(PreparedStatement pst, int idx, Double v) throws SQLException {
        if (v == null) pst.setNull(idx, Types.DOUBLE); else pst.setDouble(idx, v.doubleValue());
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
                String chave = upperKey ? k.toUpperCase() : k;
                if (!dest.containsKey(chave)) dest.put(chave, Integer.valueOf(rs.getInt(2)));
            }
        } finally { close(rs); close(st); }
    }

    /** {@code CASE id_cst WHEN 9 THEN 355 WHEN 22 THEN 355 ELSE 289 END} do script. */
    protected static Integer cfopDoCst(Integer idCst) {
        if (idCst == null) return null;
        int v = idCst.intValue();
        return Integer.valueOf((v == 9 || v == 22) ? 355 : 289);
    }

    protected static void close(AutoCloseable c) {
        if (c != null) try { c.close(); } catch (Exception ignore) {}
    }
}

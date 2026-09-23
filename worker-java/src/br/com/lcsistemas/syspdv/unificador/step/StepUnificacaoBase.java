package br.com.lcsistemas.syspdv.unificador.step;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Utilidades de SQL comuns aos steps do unificador.
 *
 * NÃO herda do {@code StepBase} dos sistemas de origem de propósito: aquele
 * resolve outro problema (ler de Firebird/SQL Server linha a linha, sanear texto,
 * mapear FK por nome). Aqui origem e destino têm o MESMO schema — um banco LC de
 * cada lado — e o trabalho é de conjunto, feito em SQL.
 */
public abstract class StepUnificacaoBase implements UnificadorStep {

    /** Nome de schema/tabela/coluna que pode ser interpolado em SQL sem risco. */
    protected static String ident(String nome) {
        if (nome == null || !nome.matches("[A-Za-z0-9_]{1,64}")) {
            throw new IllegalArgumentException("Identificador SQL invalido: " + nome);
        }
        return "`" + nome + "`";
    }

    protected static String tabela(String schema, String tab) {
        return ident(schema) + "." + ident(tab);
    }

    // ── Execução ────────────────────────────────────────────────────────────

    protected static int executar(UnificadorContexto ctx, String sql) throws SQLException {
        try (Statement st = ctx.getConn().createStatement()) {
            return st.executeUpdate(sql);
        }
    }

    protected static long umNumero(UnificadorContexto ctx, String sql) throws SQLException {
        try (Statement st = ctx.getConn().createStatement(); ResultSet rs = st.executeQuery(sql)) {
            return rs.next() ? rs.getLong(1) : 0L;
        }
    }

    protected static BigDecimal umValor(UnificadorContexto ctx, String sql) throws SQLException {
        try (Statement st = ctx.getConn().createStatement(); ResultSet rs = st.executeQuery(sql)) {
            if (!rs.next()) return BigDecimal.ZERO;
            BigDecimal v = rs.getBigDecimal(1);
            return (v == null) ? BigDecimal.ZERO : v;
        }
    }

    /** Existe a tabela no schema? Dump parcial é cenário legítimo. */
    /**
     * Garante que a tabela de destino existe na matriz, criando-a com a estrutura da filial.
     *
     * <p>Quando a matriz é um banco LC inteiro, todas existem. Quando ela é a SAÍDA de uma
     * migração, existe só o que aquela migração entregou: a loja principal pode não ter
     * {@code estoquesaldo} e a segunda ter. Sem esta garantia o step morre com
     * "Table 'matriz.estoquesaldo' doesn't exist" — e, pior, o dado da outra loja sumiria.
     *
     * <p>Se nem a filial tem a tabela, não há o que criar nem o que copiar: quem chamou
     * descobre isso na conferência de colunas, como antes.
     */
    protected static void garantirTabelaNoDestino(UnificadorContexto ctx, String tab)
            throws SQLException {
        if (temTabela(ctx, ctx.getSchemaMatriz(), tab)) return;
        if (!temTabela(ctx, ctx.getSchemaFilial(), tab)) return;

        String sql = "CREATE TABLE IF NOT EXISTS " + tabela(ctx.getSchemaMatriz(), tab)
                   + " LIKE " + tabela(ctx.getSchemaFilial(), tab);
        try (java.sql.Statement st = ctx.getConn().createStatement()) {
            st.executeUpdate(sql);
        }
        ctx.log("[Unificador] A matriz nao tinha a tabela " + tab
              + " — criada com a estrutura da filial para receber o dado dela.");
    }

    protected static boolean temTabela(UnificadorContexto ctx, String schema, String tab)
            throws SQLException {
        String sql = "SELECT COUNT(*) FROM information_schema.tables "
                   + "WHERE table_schema = ? AND table_name = ?";
        try (PreparedStatement ps = ctx.getConn().prepareStatement(sql)) {
            ps.setString(1, schema);
            ps.setString(2, tab);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getLong(1) > 0;
            }
        }
    }

    protected static boolean temColuna(UnificadorContexto ctx, String schema, String tab, String col)
            throws SQLException {
        String sql = "SELECT COUNT(*) FROM information_schema.columns "
                   + "WHERE table_schema = ? AND table_name = ? AND column_name = ?";
        try (PreparedStatement ps = ctx.getConn().prepareStatement(sql)) {
            ps.setString(1, schema);
            ps.setString(2, tab);
            ps.setString(3, col);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getLong(1) > 0;
            }
        }
    }

    /** Colunas de uma tabela, na ordem do schema. */
    protected static List<String> colunas(UnificadorContexto ctx, String schema, String tab)
            throws SQLException {
        List<String> cols = new ArrayList<String>();
        String sql = "SELECT column_name FROM information_schema.columns "
                   + "WHERE table_schema = ? AND table_name = ? ORDER BY ordinal_position";
        try (PreparedStatement ps = ctx.getConn().prepareStatement(sql)) {
            ps.setString(1, schema);
            ps.setString(2, tab);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) cols.add(rs.getString(1));
            }
        }
        return cols;
    }

    // ── INSERT ... SELECT copiando o registro inteiro ────────────────────────

    /**
     * Monta {@code INSERT INTO matriz.tab (…) SELECT … FROM filial.tab e …}.
     *
     * As colunas são lidas do {@code information_schema} e não escritas à mão: a
     * tabela {@code produto} do LC tem 140 delas, e uma lista manual erra a
     * contagem cedo ou tarde (o clássico "Column count does not match"). Copia
     * apenas a interseção das colunas dos dois schemas — dumps de versões
     * diferentes do LC não têm exatamente as mesmas colunas.
     *
     * @param overrides expressão SQL por coluna de destino (ex.: {@code id_empresa → "1"}).
     *                  Uma coluna sem override vira {@code e.<coluna>}.
     * @param apelido   apelido da tabela de origem no SELECT (normalmente "e")
     * @param onde      cláusula WHERE completa, sem a palavra WHERE
     */
    protected static String montarCopia(UnificadorContexto ctx, String tab,
                                        Map<String, String> overrides,
                                        String apelido, String onde) throws SQLException {
        garantirTabelaNoDestino(ctx, tab);
        List<String> destino = colunas(ctx, ctx.getSchemaMatriz(), tab);
        List<String> origem  = colunas(ctx, ctx.getSchemaFilial(), tab);

        Map<String, String> selecao = new LinkedHashMap<String, String>();
        for (String col : destino) {
            if ("id".equalsIgnoreCase(col)) continue;              // AUTO_INCREMENT do destino
            String expr = overrides.get(col.toLowerCase());
            if (expr != null)            selecao.put(col, expr);
            else if (contem(origem, col)) selecao.put(col, apelido + "." + ident(col));
        }
        if (selecao.isEmpty()) {
            throw new IllegalStateException("Nenhuma coluna em comum para copiar " + tab);
        }

        StringBuilder cols = new StringBuilder();
        StringBuilder vals = new StringBuilder();
        for (Map.Entry<String, String> e : selecao.entrySet()) {
            if (cols.length() > 0) { cols.append(", "); vals.append(", "); }
            cols.append(ident(e.getKey()));
            vals.append(e.getValue());
        }

        return "INSERT INTO " + tabela(ctx.getSchemaMatriz(), tab) + " (" + cols + ") "
             + "SELECT " + vals + " FROM " + tabela(ctx.getSchemaFilial(), tab) + " " + apelido
             + (onde == null || onde.trim().isEmpty() ? "" : " WHERE " + onde);
    }

    private static boolean contem(List<String> lista, String valor) {
        for (String s : lista) if (s.equalsIgnoreCase(valor)) return true;
        return false;
    }

    // ── Conferência ─────────────────────────────────────────────────────────

    /** Falha o step (e a rodada) quando o resultado não bate. */
    protected static void exigir(boolean condicao, String mensagem) throws ConferenciaException {
        if (!condicao) throw new ConferenciaException(mensagem);
    }

    protected static void exigirIgual(long esperado, long obtido, String oQue)
            throws ConferenciaException {
        exigir(esperado == obtido,
               oQue + ": esperado " + esperado + ", encontrado " + obtido + ".");
    }

    /** Tolerância da conferência de estoque, conforme a spec. */
    public static final BigDecimal TOLERANCIA = new BigDecimal("0.0001");

    /**
     * Confere QUANTIDADE (estoque), onde a diferença precisa ser praticamente nula.
     */
    protected static void exigirValorIgual(BigDecimal esperado, BigDecimal obtido, String oQue)
            throws ConferenciaException {
        BigDecimal a = (esperado == null) ? BigDecimal.ZERO : esperado;
        BigDecimal b = (obtido   == null) ? BigDecimal.ZERO : obtido;
        exigir(a.subtract(b).abs().compareTo(TOLERANCIA) <= 0,
               oQue + ": esperado " + a.toPlainString() + ", encontrado " + b.toPlainString() + ".");
    }

    /**
     * Confere DINHEIRO comparando os totais arredondados ao centavo, como faz o
     * script validado (<code>ROUND(SUM(valor_original), 2)</code> dos dois lados).
     *
     * Comparar dinheiro na precisão cheia acusa divergência que não existe: as
     * colunas de valor da origem e do destino nem sempre têm as mesmas casas
     * decimais, e a diferença de truncamento aparece a partir da terceira casa.
     * Na rodada real da MDV isso reprovou o passo por 0,0004 num total de
     * R$ 54.491,93 — nenhum centavo havia se perdido.
     */
    protected static void exigirDinheiroIgual(BigDecimal esperado, BigDecimal obtido, String oQue)
            throws ConferenciaException {
        BigDecimal a = ((esperado == null) ? BigDecimal.ZERO : esperado)
                .setScale(2, java.math.RoundingMode.HALF_UP);
        BigDecimal b = ((obtido == null) ? BigDecimal.ZERO : obtido)
                .setScale(2, java.math.RoundingMode.HALF_UP);
        exigir(a.compareTo(b) == 0,
               oQue + ": esperado " + a.toPlainString() + ", encontrado " + b.toPlainString() + ".");
    }
}

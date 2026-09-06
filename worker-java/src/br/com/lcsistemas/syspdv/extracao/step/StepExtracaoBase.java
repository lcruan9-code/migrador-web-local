package br.com.lcsistemas.syspdv.extracao.step;

import br.com.lcsistemas.syspdv.extracao.ExtracaoContexto;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Utilidades de SQL comuns aos steps da extração.
 *
 * Espelha o {@code StepUnificacaoBase} sem herdar dele de propósito: os dois se
 * parecem por fora, mas o unificador trabalha com DOIS schemas (matriz e filial) e
 * seus utilitários carregam essa premissa na assinatura. Aqui existe um schema só, e
 * amarrar a extração naquela hierarquia faria cada mudança futura num arriscar o
 * outro.
 */
public abstract class StepExtracaoBase implements ExtracaoStep {

    /** Plano de contas do LC para título de venda (receber). */
    protected static final int ID_PLANOCONTAS_RECEBER = 29;

    /** Plano de contas do LC para título de compra (pagar). */
    protected static final int ID_PLANOCONTAS_PAGAR = 109;

    /** Conta movimento padrão do LC — o caixa da empresa nova. */
    protected static final int ID_CONTAMOVIMENTO_PADRAO = 1;

    /**
     * Marca gravada na obs do produto e dos títulos, para saber de onde vieram.
     *
     * Também é a chave que amarra o {@code estoque} ao {@code ajusteestoque} recém
     * criado, por isso é calculada UMA vez por rodada e passada adiante — recalcular
     * a cada SQL mudaria o segundo e o INSERT do movimento não acharia o ajuste.
     */
    protected static String carimbo() {
        return "Extracao de Tabelas: "
             + new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new java.util.Date());
    }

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

    /** Texto que vai para dentro de um literal SQL. Aspa simples é o único perigo real. */
    protected static String literal(String texto) {
        return "'" + (texto == null ? "" : texto.replace("\\", "\\\\").replace("'", "''")) + "'";
    }

    // ── Execução ────────────────────────────────────────────────────────────

    protected static int executar(ExtracaoContexto ctx, String sql) throws SQLException {
        try (Statement st = ctx.getConn().createStatement()) {
            return st.executeUpdate(sql);
        }
    }

    protected static long umNumero(ExtracaoContexto ctx, String sql) throws SQLException {
        try (Statement st = ctx.getConn().createStatement(); ResultSet rs = st.executeQuery(sql)) {
            return rs.next() ? rs.getLong(1) : 0L;
        }
    }

    protected static BigDecimal umValor(ExtracaoContexto ctx, String sql) throws SQLException {
        try (Statement st = ctx.getConn().createStatement(); ResultSet rs = st.executeQuery(sql)) {
            if (!rs.next()) return BigDecimal.ZERO;
            BigDecimal v = rs.getBigDecimal(1);
            return (v == null) ? BigDecimal.ZERO : v;
        }
    }

    /** Existe a tabela no schema? Dump parcial é cenário legítimo. */
    protected static boolean temTabela(ExtracaoContexto ctx, String schema, String tab)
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

    protected static boolean temColuna(ExtracaoContexto ctx, String schema, String tab, String col)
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
    protected static List<String> colunas(ExtracaoContexto ctx, String schema, String tab)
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

    // ── Conferência ─────────────────────────────────────────────────────────

    /** Falha o step (e a rodada) quando o resultado não bate. */
    protected static void exigir(boolean condicao, String mensagem)
            throws ConferenciaExtracaoException {
        if (!condicao) throw new ConferenciaExtracaoException(mensagem);
    }

    protected static void exigirIgual(long esperado, long obtido, String oQue)
            throws ConferenciaExtracaoException {
        exigir(esperado == obtido,
               oQue + ": esperado " + esperado + ", encontrado " + obtido + ".");
    }

    /** Tolerância da conferência de estoque, a mesma do unificador. */
    public static final BigDecimal TOLERANCIA = new BigDecimal("0.0001");

    /** Confere QUANTIDADE (estoque), onde a diferença precisa ser praticamente nula. */
    protected static void exigirValorIgual(BigDecimal esperado, BigDecimal obtido, String oQue)
            throws ConferenciaExtracaoException {
        BigDecimal a = (esperado == null) ? BigDecimal.ZERO : esperado;
        BigDecimal b = (obtido   == null) ? BigDecimal.ZERO : obtido;
        exigir(a.subtract(b).abs().compareTo(TOLERANCIA) <= 0,
               oQue + ": esperado " + a.toPlainString() + ", encontrado " + b.toPlainString() + ".");
    }

    /**
     * Confere DINHEIRO comparando os totais arredondados ao centavo.
     *
     * Comparar dinheiro na precisão cheia acusa divergência que não existe: as
     * colunas de valor nem sempre têm as mesmas casas decimais, e a diferença de
     * truncamento aparece a partir da terceira casa. Na rodada real da MDV isso
     * reprovou um passo por 0,0004 num total de R$ 54.491,93 — nenhum centavo havia
     * se perdido.
     */
    protected static void exigirDinheiroIgual(BigDecimal esperado, BigDecimal obtido, String oQue)
            throws ConferenciaExtracaoException {
        BigDecimal a = ((esperado == null) ? BigDecimal.ZERO : esperado)
                .setScale(2, java.math.RoundingMode.HALF_UP);
        BigDecimal b = ((obtido == null) ? BigDecimal.ZERO : obtido)
                .setScale(2, java.math.RoundingMode.HALF_UP);
        exigir(a.compareTo(b) == 0,
               oQue + ": esperado " + a.toPlainString() + ", encontrado " + b.toPlainString() + ".");
    }
}

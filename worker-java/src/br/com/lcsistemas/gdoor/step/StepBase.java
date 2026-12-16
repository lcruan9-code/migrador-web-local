package br.com.lcsistemas.gdoor.step;

import br.com.lcsistemas.gdoor.core.MigracaoContext;
import br.com.lcsistemas.gdoor.core.MigracaoException;
import br.com.lcsistemas.gdoor.core.MigracaoStep;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.logging.Logger;

/**
 * Classe abstrata base para todos os Steps de migração.
 * Fornece helpers JDBC, constantes de IDs e outros utilitários comuns.
 */
public abstract class StepBase implements MigracaoStep {

    protected static final Logger LOG = Logger.getLogger(StepBase.class.getName());

    // ── IDs fixos no destino (lc_sistemas) ───────────────────────────────────
    protected static final int ID_EMPRESA           = 1;
    protected static final int ID_USUARIO           = 1;
    protected static final int ID_PAIS              = 34;
    protected static final int ID_COBRADOR          = 1;
    protected static final int ID_VENDEDOR          = 1;
    protected static final int ID_OPERADOR          = 1;
    // Pagar
    protected static final int ID_PAGAMENTO_PAGAR   = 46;
    protected static final int ID_PLANOCONTAS_PAGAR = 108;
    protected static final int ID_CONTAMOV_PAGAR    = 1;
    // Receber
    protected static final int ID_PAGAMENTO_REC     = 6;
    protected static final int ID_PLANOCONTAS_REC   = 29;
    protected static final int ID_CONTAMOV_REC      = 1;
    protected static final int ID_CONVENIO          = 1;

    // ── Implementação padrão de prepare/cleanup/rollback ─────────────────────

    @Override
    public void prepare(MigracaoContext ctx) throws MigracaoException {
        // Subclasses sobrescrevem se necessário
    }

    @Override
    public void cleanup(MigracaoContext ctx) {
        // Subclasses sobrescrevem se necessário
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        // Subclasses sobrescrevem se necessário
    }

    // ── Helpers JDBC ──────────────────────────────────────────────────────────

    /**
     * Executa um SQL DML/DDL no destino, lançando MigracaoException em caso de erro.
     */
    protected void exec(Connection conn, String sql) throws MigracaoException {
        Statement stmt = null;
        try {
            stmt = conn.createStatement();
            stmt.execute(sql);
        } catch (SQLException e) {
            throw new MigracaoException(getNome(),
                    "SQL falhou: " + e.getMessage() + "\n  SQL: " + abbrev(sql), e);
        } finally {
            close(stmt);
        }
    }

    /**
     * Executa um SQL DML, ignorando erro (best-effort — apenas loga).
     */
    protected void execIgnore(Connection conn, String sql, String descricao) {
        Statement stmt = null;
        try {
            stmt = conn.createStatement();
            stmt.execute(sql);
        } catch (SQLException e) {
            // Funcao inexistente e erro de sintaxe nunca sao uso legitimo do execIgnore:
            // sao defeito do nosso SQL. Ver DefeitoSql e o caso do TIME(NOW()).
            br.com.lcsistemas.syspdv.sql.DefeitoSql.registrar(e, getNome(), descricao, sql);
        } finally {
            close(stmt);
        }
    }

    /**
     * Executa um SQL e retorna o número de linhas afetadas.
     */
    protected int execUpdate(Connection conn, String sql) throws MigracaoException {
        Statement stmt = null;
        try {
            stmt = conn.createStatement();
            return stmt.executeUpdate(sql);
        } catch (SQLException e) {
            throw new MigracaoException(getNome(),
                    "SQL update falhou: " + e.getMessage() + "\n  SQL: " + abbrev(sql), e);
        } finally {
            close(stmt);
        }
    }

    /**
     * Executa um SELECT e retorna o primeiro valor inteiro da primeira linha/coluna.
     * Retorna 0 se não houver resultado.
     */
    protected int execScalarInt(Connection conn, String sql) throws MigracaoException {
        Statement stmt = null;
        ResultSet rs   = null;
        try {
            stmt = conn.createStatement();
            rs   = stmt.executeQuery(sql);
            if (rs.next()) return rs.getInt(1);
            return 0;
        } catch (SQLException e) {
            throw new MigracaoException(getNome(),
                    "SELECT scalar falhou: " + e.getMessage(), e);
        } finally {
            close(rs);
            close(stmt);
        }
    }

    /**
     * Adiciona uma coluna a uma tabela MySQL, ignorando erro se já existir.
     * O defaultVal pode ser null (sem DEFAULT).
     */
    protected void addTempColumn(Connection conn, String schema, String tabela,
                                  String coluna, String tipo, String defaultClause) {
        String def = (defaultClause != null && !defaultClause.isEmpty())
                     ? " DEFAULT " + defaultClause : "";
        String sql = "ALTER TABLE `" + schema + "`.`" + tabela + "` "
                   + "ADD COLUMN `" + coluna + "` " + tipo + def;
        execIgnore(conn, sql, "addTempColumn " + coluna);
    }

    /**
     * Remove uma coluna de uma tabela MySQL, ignorando erro se não existir.
     */
    protected void dropTempColumn(Connection conn, String schema, String tabela, String coluna) {
        String sql = "ALTER TABLE `" + schema + "`.`" + tabela + "` "
                   + "DROP COLUMN `" + coluna + "`";
        execIgnore(conn, sql, "dropTempColumn " + coluna);
    }

    /**
     * Registra estatística de inserção no contexto.
     */
    protected void contarInseridos(MigracaoContext ctx, int n) {
        // O step acabou: publica o que nao executou por SQL invalido. So' fala se houve.
        br.com.lcsistemas.syspdv.sql.DefeitoSql.resumir(getNome());
        MigracaoContext.StepStats s = ctx.getStats().get(getNome());
        if (s == null) { s = new MigracaoContext.StepStats(getNome()); ctx.getStats().put(getNome(), s); }
        s.inseridos += n;
    }

    protected void contarIgnorados(MigracaoContext ctx, int n) {
        MigracaoContext.StepStats s = ctx.getStats().get(getNome());
        if (s == null) { s = new MigracaoContext.StepStats(getNome()); ctx.getStats().put(getNome(), s); }
        s.ignorados += n;
    }

    protected void contarErros(MigracaoContext ctx, int n) {
        MigracaoContext.StepStats s = ctx.getStats().get(getNome());
        if (s == null) { s = new MigracaoContext.StepStats(getNome()); ctx.getStats().put(getNome(), s); }
        s.erros += n;
    }

    // ── Formatação de telefone (substitui mysql.formatar_telefone) ────────────

    /**
     * Extrai apenas os dígitos de uma string — espelha a function MySQL extrair_numeros().
     * Ex: "(0xx) 9-1234-5678" → "0912345678"
     */
    protected static String extrairNumeros(String texto) {
        if (texto == null) return "";
        return texto.replaceAll("[^0-9]", "");
    }

    /**
     * Remove marcadores literais de "DDD desconhecido" deixados pelo GDoor/Syspdv
     * antigos (ex: "(0xx)91234-5678", "(XX)9-1234-5678", "0xx75 1234").
     *
     * <p>Estes marcadores são placeholders que o sistema legado coloca quando o
     * operador não digita o DDD. Se os deixarmos passar, o {@link #extrairNumeros}
     * gera dígitos espúrios (ex: "075" vira prefixo errado).
     *
     * <p>Equivale ao chain de REPLACE manual que o usuário fazia no MySQL:
     * <pre>
     * REPLACE(REPLACE(REPLACE(tel,'(XX)9-',''),'XX',''),'0xx','')
     * </pre>
     */
    protected static String stripMarcadoresLegacy(String raw) {
        if (raw == null) return "";
        return raw
            .replaceAll("(?i)\\(\\s*XX\\s*\\)\\s*9-?", "")  // (XX)9-   ou  (xx)9
            .replaceAll("(?i)\\(\\s*0?xx\\s*\\)", "")        // (0xx) | (XX) | (xx)
            .replaceAll("(?i)0xx", "")                       // 0xx solto
            .replaceAll("(?i)xx", "");                       // xx solto
    }

    /**
     * Limpa um telefone com a mesma heurística do tratamento manual:
     * <ol>
     *   <li>Tira marcadores legacy "(0xx)", "XX", "(XX)9-", etc;</li>
     *   <li>Extrai apenas dígitos;</li>
     *   <li>Remove "0" inicial de discagem nacional antiga (quando length &gt; 10);</li>
     *   <li>Detecta e remove DDD duplicado (ex: "7575912345678" → "75912345678");</li>
     *   <li>Trunca ao tamanho máximo da coluna destino.</li>
     * </ol>
     *
     * <p>Preserva 0800 (não remove o "0" inicial e mantém o formato).
     */
    protected static String limparTelefone(String tel, int maxLen) {
        if (tel == null || tel.isEmpty()) return "";

        String semMarcadores = stripMarcadoresLegacy(tel);
        String digits        = extrairNumeros(semMarcadores);
        if (digits.isEmpty()) return "";

        // 0800: preserva
        if (digits.startsWith("0800")) {
            return digits.length() > maxLen ? digits.substring(0, maxLen) : digits;
        }

        // Remove "0" inicial (discagem nacional antiga) quando já tem DDD
        if (digits.startsWith("0") && digits.length() > 10) {
            digits = digits.substring(1);
        }

        // DDD duplicado: "7575912345678" → "75912345678"
        if (digits.length() >= 12 && digits.length() <= 13) {
            String d1 = digits.substring(0, 2);
            String d2 = digits.substring(2, 4);
            if (d1.equals(d2)) {
                digits = digits.substring(2);
            }
        }

        // Excesso → mantém apenas os últimos 11 dígitos (DDD + 9 + 8)
        if (digits.length() > 11) {
            digits = digits.substring(digits.length() - 11);
        }

        return digits.length() > maxLen ? digits.substring(0, maxLen) : digits;
    }

    /**
     * Limpa e formata um telefone para padrão brasileiro com DDD.
     * Se o número já tiver DDD, mantém. Se não, aplica o dddPadrao.
     */
    protected static String formatarTelefone(String raw, int dddPadrao) {
        if (raw == null || raw.trim().isEmpty()) return "";
        // Remove tudo que não é dígito
        String digits = extrairNumeros(raw);
        if (digits.isEmpty()) return "";
        // Se começar com 0 e tiver mais de 10 dígitos, remove o 0 inicial
        if (digits.startsWith("0") && digits.length() > 10) {
            digits = digits.substring(1);
        }
        // Se não tiver DDD (menos de 10 dígitos), prepend o DDD padrão
        if (digits.length() < 10) {
            digits = String.valueOf(dddPadrao) + digits;
        }
        // Formata: (xx) xxxxx-xxxx ou (xx) xxxx-xxxx
        if (digits.length() == 11) {
            return "(" + digits.substring(0, 2) + ") " + digits.substring(2, 7) + "-" + digits.substring(7);
        } else if (digits.length() == 10) {
            return "(" + digits.substring(0, 2) + ") " + digits.substring(2, 6) + "-" + digits.substring(6);
        }
        return digits; // Retorna como está se não encaixar
    }

    // ── Utilitários ───────────────────────────────────────────────────────────

    /** Abrevia um SQL longo para logging. */
    private static String abbrev(String sql) {
        return sql.length() > 200 ? sql.substring(0, 200) + "..." : sql;
    }

    /** Fecha um Statement silenciosamente. */
    protected static void close(Statement s) {
        if (s != null) try { s.close(); } catch (SQLException ignored) {}
    }

    /** Fecha um PreparedStatement silenciosamente. */
    protected static void close(PreparedStatement ps) {
        if (ps != null) try { ps.close(); } catch (SQLException ignored) {}
    }

    /** Fecha um ResultSet silenciosamente. */
    protected static void close(ResultSet rs) {
        if (rs != null) try { rs.close(); } catch (SQLException ignored) {}
    }

    /**
     * O tipo do fornecedor. Vazio vira "Outros" — e <b>"SEL" tambem</b>.
     *
     * <p><b>'SEL' nao e um tipo: e o placeholder "SELECIONE" do LC.</b> As duas linhas de
     * fabrica da tabela fornecedor (id 1 PADRAO, id 2 AJUSTE DE ESTOQUE) vem com
     * tipo_fornecedor = 'SEL' no banco_novo.sql. Como nao e NULL, todo ajuste escrito como
     * WHERE tipo_fornecedor IS NULL passava por cima e o valor chegava assim na entrega.
     * Conferido em 16/12/2026. Regra igual a do pacote syspdv.
     */
    public static String tipoFornecedor(Object atual) {
        String v = atual == null ? "" : atual.toString().trim();
        if (v.isEmpty() || "SEL".equalsIgnoreCase(v)) return "Outros";
        return v;
    }

    /** WHERE que pega NULL, vazio e o placeholder 'SEL'. Nunca use IS NULL sozinho. */
    public static final String TIPO_FORNECEDOR_VAZIO =
        "tipo_fornecedor IS NULL OR TRIM(tipo_fornecedor) = '' "
        + "OR UPPER(TRIM(tipo_fornecedor)) = 'SEL'";
}

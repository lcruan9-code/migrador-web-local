package br.com.lcsistemas.syspdv.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.sql.ReferenceData;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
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

    /** Charset WIN-1252 leniente para decodificar bytes vindos de {@code CAST(col AS ...
     *  CHARACTER SET OCTETS)} — nunca lança. */
    private static final java.nio.charset.Charset WIN1252 = java.nio.charset.Charset.forName("windows-1252");

    /**
     * Lê uma coluna que foi <b>castada para OCTETS na consulta</b>
     * ({@code CAST(col AS VARCHAR(n) CHARACTER SET OCTETS) AS col}) e decodifica os bytes
     * crus em WIN-1252 (com {@code trim}). Contorna o erro do Firebird "Cannot transliterate
     * character between character sets" (ISC 335544565) em dados legados com bytes fora do
     * WIN-1252. Retorna "" quando nulo. O CAST na SQL é obrigatório — é ele que evita a
     * transliteração no fetch; este método só decodifica o resultado binário.
     */
    protected String octets(ResultSet rs, String col) {
        try {
            byte[] b = rs.getBytes(col);
            return b == null ? "" : new String(b, WIN1252).trim();
        } catch (SQLException e) {
            return "";
        }
    }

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
            // Nem toda falha aqui e' problema: o execIgnore existe para o ALTER que ja' foi
            // feito, o DROP do que nao existe. Mas FUNCAO INEXISTENTE e ERRO DE SINTAXE nunca
            // sao uso legitimo — sao defeito do nosso SQL, e ate' 01/12/2026 saiam num
            // LOG.fine que ninguem ve'. Foi assim que `TIME(NOW())` deixou a ajusteestoque e a
            // estoque VAZIAS em todas as migracoes, sem erro no log. Ver DefeitoSql.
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

    // ── INSERT com saneamento de tamanho ──────────────────────────────────────

    /**
     * Prepara um INSERT no destino com saneamento automático de tamanho: todo
     * {@code setString} passa a caber na coluna, ajustando o valor (limpeza e,
     * em último caso, corte) em vez de deixar o banco rejeitar a linha inteira
     * com "Value too long for column". Cada ajuste é logado e contabilizado.
     *
     * <p>Trocar {@code prepareStatement} por este método é a forma padrão de
     * inserir: um campo secundário grande demais (RG, e-mail, observação) não
     * pode mais derrubar o cadastro inteiro.
     */
    protected PreparedStatement prepararInsert(Connection destino, String sql) throws SQLException {
        return SaneadorTamanho.envolver(destino, destino.prepareStatement(sql), sql, getNome());
    }

    /** Igual a {@link #prepararInsert(Connection, String)}, com chaves geradas. */
    protected PreparedStatement prepararInsert(Connection destino, String sql, int autoGeneratedKeys)
            throws SQLException {
        return SaneadorTamanho.envolver(destino, destino.prepareStatement(sql, autoGeneratedKeys), sql, getNome());
    }

    /**
     * Registra estatística de inserção no contexto.
     */
    protected void contarInseridos(MigracaoContext ctx, int n) {
        SaneadorTamanho.resumir(getNome());
        // Mesmo lugar, mesmo motivo: o step acabou, então o operador vê agora o que não
        // executou. Só fala se houve comando inválido.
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

    // ── Helpers defensivos de saneamento de dados ─────────────────────────────

    /**
     * Trunca a string para caber no tamanho máximo da coluna.
     * Aceita null (retorna "") e trim() automático.
     * Use para evitar "Data truncation" / "value too long for column" no MySQL/H2.
     */
    // ── Dialeto da origem ─────────────────────────────────────────────────────

    /**
     * true quando a origem deste job é SQL Server.
     *
     * <p><b>Por que existe:</b> o SYSPDV é vendido em duas versões — Firebird e SQL Server — com
     * as <b>mesmas tabelas e as mesmas colunas</b> (conferido contra um backup real do cliente em
     * 10/09/2026: as 77 colunas que estes steps leem existem nas duas, sem uma divergência). O que
     * difere é só o dialeto de algumas funções de texto.
     *
     * <p>Duplicar os 12 steps num pacote paralelo para tratar meia dúzia de funções seria pior do
     * que parece: o mapeamento é o mesmo, então toda correção passaria a ter de ser aplicada duas
     * vezes, e a segunda seria esquecida. A regra da casa de isolar sistema em pacote próprio
     * existe para que mexer no sistema A não quebre o B — aqui A e B são o <b>mesmo</b> sistema em
     * dois bancos, e é a duplicação que criaria a divergência que a regra quer evitar.
     *
     * <p><b>REGRA PARA AS PRÓXIMAS ALTERAÇÕES (definida pelo Ruan em 10/09/2026).</b> As duas
     * variantes evoluem <b>separadamente</b>: mexer no mapeamento da versão Firebird NÃO deve
     * alterar o da SQL Server, nem o contrário. Quem pede a alteração diz de qual variante ela é.
     *
     * <p>Como respeitar isso sem duplicar o pacote: divergência entra <b>no ponto exato</b> em que
     * ela existe, ramificando por este método — do mesmo jeito que {@link #tamTexto} e
     * {@link #trimSql} fazem com as funções de texto. Exemplo, se um dia só o SQL Server ganhar
     * uma coluna:
     *
     * <pre>
     * String col = origemSqlServer(ctx) ? "PRODESCNOVA" : "PRODES";
     * </pre>
     *
     * <p>Alterar SQL compartilhado sem essa ramificação muda as duas de uma vez, e é exatamente o
     * que a regra proíbe. Se algum dia as duas versões divergirem tanto que a maior parte dos
     * steps precise ramificar, aí sim o pacote separado passa a valer mais que este compartilhado
     * — a conta vira a favor dele, e não antes.
     */
    protected static boolean origemSqlServer(MigracaoContext ctx) {
        return ctx != null && ctx.getConfig() != null && ctx.getConfig().isOrigemSqlServer();
    }

    /** {@code CHAR_LENGTH(expr)} no Firebird, {@code LEN(expr)} no SQL Server. */
    protected static String tamTexto(MigracaoContext ctx, String expr) {
        return origemSqlServer(ctx) ? "LEN(" + expr + ")" : "CHAR_LENGTH(" + expr + ")";
    }

    /**
     * {@code TRIM(expr)} no Firebird; {@code LTRIM(RTRIM(expr))} no SQL Server.
     *
     * <p>O SQL Server só ganhou {@code TRIM()} na versão 2017. Cliente em 2014 ou 2016 existe, e
     * quebrar nele por causa de uma função nova seria trocar compatibilidade por nada —
     * {@code LTRIM(RTRIM())} roda em qualquer versão e dá o mesmo resultado.
     */
    protected static String trimSql(MigracaoContext ctx, String expr) {
        return origemSqlServer(ctx) ? "LTRIM(RTRIM(" + expr + "))" : "TRIM(" + expr + ")";
    }

    protected static String fit(String v, int maxLen) {
        if (v == null) return "";
        String t = cabeEmLatin1(v.trim());
        return t.length() > maxLen ? t.substring(0, maxLen) : t;
    }

    /** O último caractere que cabe em latin1 — as colunas de texto do LC são latin1. */
    private static final char LATIN1_ULTIMO = 0x00FF;

    /**
     * Tira o que não cabe numa coluna latin1 do destino.
     *
     * <p>As colunas de texto do LC são <b>latin1</b>, que é exatamente U+0000..U+00FF: todo
     * acento português passa, o resto não. Quando a origem traz um caractere acima disso — na
     * prática o <b>U+FFFD</b>, que sistemas legados gravam no lugar de um byte que não souberam
     * decodificar —, o MySQL recusa o INSERT inteiro com <i>"Incorrect string value"</i> e o
     * registro <b>se perde</b>, com o resto do cadastro intacto. É perda silenciosa: o step
     * conta o erro, mas o produto some do catálogo do cliente.
     *
     * <p>Medido duas vezes: 29 clientes perdidos no JC Sistemas (out/2026) e <b>202 produtos</b>
     * no SISCOMERCIO (14/10/2026, de 7.499). Como fica aqui, no {@code fit} que todo step usa
     * em toda coluna de texto, vale para todos os sistemas de uma vez.
     *
     * <p>Tirar o caractere é estritamente melhor que perder a linha: o LC não conseguiria
     * guardá-lo de jeito nenhum, e sem ele o cadastro entra.
     */
    static String cabeEmLatin1(String v) {
        StringBuilder sb = null;
        for (int i = 0; i < v.length(); i++) {
            char c = v.charAt(i);
            if (c <= LATIN1_ULTIMO) {
                if (sb != null) sb.append(c);
                continue;
            }
            if (sb == null) sb = new StringBuilder(v.length()).append(v, 0, i);
        }
        return sb == null ? v : sb.toString();
    }

    /**
     * Guarda amostra de mensagem de erro para diagnóstico — armazenado no
     * contexto sob a chave "amostraErros_{step}". A engine/adapter pode ler
     * essas amostras após o step e exibir no log do portal.
     */
    @SuppressWarnings("unchecked")
    protected void guardarAmostraErro(MigracaoContext ctx, String msg) {
        String key = "amostraErros_" + getNome();
        java.util.List<String> lista = (java.util.List<String>) ctx.get(key);
        if (lista == null) {
            lista = new java.util.ArrayList<>();
            ctx.put(key, lista);
        }
        if (lista.size() < 5) lista.add(msg);
    }

    // ── Formatação de telefone (substitui mysql.formatar_telefone) ────────────

    /**
     * Extrai apenas os dígitos de uma string — espelha a function MySQL extrair_numeros().
     * Ex: "(0xx) 9-1234-5678" → "0912345678"
     */
    /**
     * O indicador de inscrição estadual do cliente: 1 = contribuinte com IE, 9 = não
     * contribuinte, 2 = isento (que a origem informa e aqui não se mexe).
     *
     * <p><b>Vazio conta como ausente, não só NULL.</b> Há origem que copia o indicador como vem
     * e grava a string vazia (o IND_IE do ACMIL é assim), e o LC Web recusa a venda com o campo
     * em branco — era por isso que o suporte rodava
     * {@code update cliente set ie_indicador = 9 where ie_indicador = ''} à mão depois da
     * migração. Espaço em branco também conta como vazio.
     *
     * @param atual o que veio da origem (pode ser null)
     * @param ie    a inscrição estadual já saneada
     * @param tipo  "J" para pessoa jurídica
     */
    public static String indicadorIe(Object atual, String ie, String tipo) {
        if (ie != null && !ie.trim().isEmpty() && "J".equals(tipo)) return "1";
        String v = atual == null ? "" : atual.toString().trim();
        return v.isEmpty() ? "9" : v;
    }

    /**
     * O tipo do fornecedor. Vazio vira {@code "Outros"} — e <b>"SEL" tambem</b>.
     *
     * <p><b>'SEL' nao e um tipo: e o placeholder "SELECIONE" do LC.</b> As duas linhas que o
     * proprio LC traz de fabrica na tabela fornecedor (id 1 PADRAO e id 2 AJUSTE DE ESTOQUE)
     * vem com {@code tipo_fornecedor = 'SEL'} no banco_novo.sql — conferido em 16/12/2026 nos
     * dois schemas, o do repo e o v321_19_30_11. Como 'SEL' nao e NULL, todo ajuste escrito
     * como {@code WHERE tipo_fornecedor IS NULL} passava por cima dele e o valor chegava
     * assim na entrega.
     *
     * <p>Mesma armadilha do {@link #indicadorIe}: <b>vazio nao e NULL</b>. Aqui sao tres
     * estados que significam "nao preenchido" — NULL, string em branco e 'SEL'.
     *
     * @param atual o que esta no campo (pode ser null)
     */
    public static String tipoFornecedor(Object atual) {
        String v = atual == null ? "" : atual.toString().trim();
        if (v.isEmpty() || "SEL".equalsIgnoreCase(v)) return "Outros";
        return v;
    }

    /**
     * O WHERE que pega os tres estados de "tipo_fornecedor nao preenchido".
     * Use este, nunca {@code IS NULL} sozinho. Ver {@link #tipoFornecedor}.
     */
    public static final String TIPO_FORNECEDOR_VAZIO =
        "tipo_fornecedor IS NULL OR TRIM(tipo_fornecedor) = '' "
        + "OR UPPER(TRIM(tipo_fornecedor)) = 'SEL'";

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
     * gera dígitos espúrios (ex: "075" vira "75" virou prefixo errado).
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

    // ── Datas seguras ─────────────────────────────────────────────────────────

    /** Lê data sem lançar exceção para valores inválidos como '0000-00-00'. */
    protected static Date safeGetDate(ResultSet rs, int col) {
        try { return rs.getDate(col); } catch (SQLException ignored) { return null; }
    }

    protected static Date safeGetDate(ResultSet rs, String col) {
        try { return rs.getDate(col); } catch (SQLException ignored) { return null; }
    }

    /**
     * Lê coluna numérica que pode vir como TEXTO em formato pt-BR (ex.: SQL Server nvarchar
     * "1,000" = 1.0; "1.234,56" = 1234.56). Se não houver vírgula, o ponto é tratado como
     * decimal (formato invariante do driver). Nunca lança — retorna 0 em nulo/vazio/inválido.
     *
     * <p>Use no lugar de {@code rs.getDouble(col)} quando a origem guarda número como string,
     * evitando "NumberFormatException: For input string: 1,000" (ex.: RM SISTEMAS).
     */
    /**
     * Parse int seguro para chaves de mapa: retorna null se nulo/vazio/não-numérico ou se
     * NÃO couber num int (ex.: código que na verdade é um código de barras de 14+ dígitos).
     * Use ao ler um "código" da origem para popular mapas Integer sem estourar
     * {@code TypeConversionException: Error converting to int}.
     */
    protected static Integer toIntOrNull(String v) {
        if (v == null) return null;
        String t = v.trim();
        if (t.isEmpty()) return null;
        try {
            long l = Long.parseLong(t);
            if (l < Integer.MIN_VALUE || l > Integer.MAX_VALUE) return null;
            return (int) l;
        } catch (NumberFormatException e) { return null; }
    }

    protected static double numBR(ResultSet rs, String col) {
        try {
            return numBR(rs.getString(col));
        } catch (Exception e) { return 0.0; }
    }

    /**
     * Mesma leitura tolerante, para numero que ja' esta' em memoria como texto.
     *
     * Nem todo numero chega pela ResultSet: aliquota, percentual e afins vem de
     * mapas auxiliares montados antes do laco, e ali o valor e' String. Sem esta
     * porta, o codigo caia no atalho de mandar a String crua para uma coluna
     * DOUBLE — foi assim que o syspdv perdeu 42 de 42 produtos, com a aliquota
     * vazia ("") derrubando o INSERT inteiro por conversao de tipo.
     */
    protected static double numBR(String v) {
        try {
            if (v == null) return 0.0;
            v = v.trim();
            if (v.isEmpty()) return 0.0;
            if (v.indexOf(',') >= 0) v = v.replace(".", "").replace(",", ".");
            v = v.replaceAll("[^0-9.+-]", "");
            if (v.isEmpty() || "-".equals(v) || "+".equals(v) || ".".equals(v)) return 0.0;
            return Double.parseDouble(v);
        } catch (Exception e) { return 0.0; }
    }

    // ── Lookup de cidade/estado ───────────────────────────────────────────────

    /**
     * Carrega mapa ID_MUNICIPIO → {cod_ibge, nome, uf} da tabela TB_MUNICIPIO do Clipp.
     * Retorna mapa vazio se a tabela não existir.
     */
    protected static Map<Integer, String[]> carregarMunicipioClipp(Connection fb, String stepNome) {
        Map<Integer, String[]> mapa = new HashMap<>();
        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            try {
                rs = st.executeQuery("SELECT ID_MUNICIPIO, COD_IBGE, NOME, UF FROM TB_MUNICIPIO");
                while (rs.next()) mapa.put(rs.getInt(1),
                    new String[]{rs.getString(2), rs.getString(3), rs.getString(4)});
            } catch (SQLException e1) {
                close(rs);
                try {
                    rs = st.executeQuery("SELECT ID_MUNICIPIO, COD_IBGE, NOME FROM TB_MUNICIPIO");
                    while (rs.next()) mapa.put(rs.getInt(1),
                        new String[]{rs.getString(2), rs.getString(3), null});
                } catch (SQLException e2) {
                    // Clipp Store / Clip Pro chama a tabela de TB_CIDADE_SIS e o ID_CIDADE dela
                    // JÁ é o código IBGE — a ponte por TB_MUNICIPIO é de versões antigas, em que
                    // ID_CIDADE era um id interno. Sem a ponte, o ID_CIDADE do cliente é usado
                    // direto como IBGE, que é o certo aqui. Conferido no banco real: as 16 cidades
                    // dos 88 clientes saíram corretas (47 Piraúba, 8 Guarani, 7 Astolfo Dutra…).
                    close(rs);
                    if (existeTabela(fb, "TB_CIDADE_SIS")) {
                        LOG.info("[" + stepNome + "] sem TB_MUNICIPIO; esta versão usa TB_CIDADE_SIS, "
                            + "onde ID_CIDADE já é o código IBGE — resolvendo direto pelo IBGE.");
                    } else {
                        LOG.warning("[" + stepNome + "] TB_MUNICIPIO não encontrada: " + e2.getMessage());
                        LOG.warning("[" + stepNome + "] " + candidatosDeCidade(fb));
                    }
                }
            }
        } catch (SQLException e) {
            LOG.warning("[" + stepNome + "] Erro TB_MUNICIPIO: " + e.getMessage());
        } finally { close(rs); close(st); }
        LOG.info("[" + stepNome + "] TB_MUNICIPIO: " + mapa.size() + " registros");
        return mapa;
    }

    /**
     * Existe a tabela na origem Firebird? Consulta o catálogo em vez de tentar e falhar — a
     * diferença importa: um SELECT numa tabela ausente aborta a transação do step.
     *
     * <p>Público porque quem precisa decidir se um step vale a pena nem sempre é um step: o
     * adaptador do ClipPro monta a lista de steps a partir do que a base tem.
     */
    public static boolean existeTabela(Connection fb, String tabela) {
        PreparedStatement ps = null; ResultSet rs = null;
        try {
            ps = fb.prepareStatement(
                "SELECT 1 FROM RDB$RELATIONS WHERE RDB$SYSTEM_FLAG = 0 "
                + "AND TRIM(RDB$RELATION_NAME) = ?");
            ps.setString(1, tabela);
            rs = ps.executeQuery();
            return rs.next();
        } catch (SQLException e) {
            return false;
        } finally { close(rs); close(ps); }
    }

    /**
     * Quando a tabela de município esperada não existe, lista o que a origem TEM com cara de
     * cidade. Sem isso o job só diz "não encontrada", todo mundo cai na cidade padrão do portal e
     * ninguém descobre o nome certo — a próxima rodada já vem com a resposta no log.
     */
    public static String candidatosDeCidade(Connection fb) {
        StringBuilder sb = new StringBuilder();
        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT TRIM(RDB$RELATION_NAME) FROM RDB$RELATIONS "
                + "WHERE RDB$SYSTEM_FLAG = 0 AND ("
                + "  RDB$RELATION_NAME LIKE '%MUNIC%' OR RDB$RELATION_NAME LIKE '%CIDAD%' "
                + "  OR RDB$RELATION_NAME LIKE '%CITY%' OR RDB$RELATION_NAME LIKE '%IBGE%') "
                + "ORDER BY 1");
            while (rs.next()) {
                if (sb.length() > 0) sb.append(", ");
                sb.append(rs.getString(1));
            }
        } catch (SQLException e) {
            return "não foi possível listar tabelas de cidade da origem: " + e.getMessage();
        } finally { close(rs); close(st); }
        return sb.length() == 0
            ? "a origem não tem NENHUMA tabela com cara de cidade — cidade/estado vão para o padrão do portal"
            : "tabelas de cidade que a origem TEM: " + sb + " (mapear uma delas)";
    }

    /**
     * Carrega mapa IBGE → {id_cidade, id_estado} usando duas queries simples
     * (sem JOIN) — compatível com SqlFileConnection que não suporta INNER JOIN.
     */
    protected static Map<Integer, int[]> carregarMapaCidade(Connection my, String stepNome) {
        Map<String, Integer> idufToEstado = new HashMap<>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, iduf FROM lc_sistemas.estados");
            while (rs.next()) idufToEstado.put(rs.getString(2), rs.getInt(1));
        } catch (SQLException e) {
            LOG.warning("[" + stepNome + "] Erro estados: " + e.getMessage());
        } finally { close(rs); close(st); }

        Map<Integer, int[]> mapa = new HashMap<>();
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, codigocidade, iduf FROM lc_sistemas.cidades");
            while (rs.next()) {
                int    ibge  = rs.getInt(2);
                int    cidId = rs.getInt(1);
                String iduf  = rs.getString(3);
                Integer estId = idufToEstado.get(iduf);
                if (ibge > 0 && cidId > 0 && estId != null)
                    mapa.put(ibge, new int[]{cidId, estId});
            }
        } catch (SQLException e) {
            LOG.warning("[" + stepNome + "] Erro cidades: " + e.getMessage());
        } finally { close(rs); close(st); }

        LOG.info("[" + stepNome + "] Mapa cidades: " + mapa.size() + " entradas");
        return mapa;
    }

    /**
     * Resolve id_cidade/id_estado: tenta IBGE direto, depois por nome via ReferenceData,
     * fallback nos defaults do config.
     */
    protected static int[] resolverCidade(String cidadeRaw,
                                          Map<Integer, String[]> mapaClippMunicipio,
                                          Map<Integer, int[]>    mapaCidade,
                                          int cidadeDef, int estadoDef) {
        int ibge = 0;
        if (cidadeRaw != null) { try { ibge = Integer.parseInt(cidadeRaw.trim()); } catch (NumberFormatException ignored) {} }

        String nomeCidade = null, ufCidade = null;
        if (!mapaClippMunicipio.isEmpty() && mapaClippMunicipio.containsKey(ibge)) {
            String[] mun = mapaClippMunicipio.get(ibge);
            try { ibge = Integer.parseInt(mun[0] != null ? mun[0].trim() : "0"); } catch (NumberFormatException ignored) { ibge = 0; }
            nomeCidade = mun[1];
            ufCidade   = mun.length > 2 ? mun[2] : null;
        }

        int[] cid = (ibge > 0) ? mapaCidade.get(ibge) : null;

        if (cid == null && nomeCidade != null && !nomeCidade.trim().isEmpty()) {
            String nomeBusca = nomeCidade.trim().toUpperCase();
            int cidId = 0, estId = 0;
            if (ufCidade != null && !ufCidade.trim().isEmpty()) {
                int estIdTmp = ReferenceData.getEstadoId(ufCidade.trim());
                String iduf  = estadoIdParaIduf(estIdTmp);
                if (iduf != null) { cidId = ReferenceData.getCidadeId(iduf, nomeBusca); estId = estIdTmp; }
            }
            if (cidId == 0) {
                for (String[] e : ReferenceData.getEstados()) {
                    cidId = ReferenceData.getCidadeId(e[3], nomeBusca);
                    if (cidId > 0) { estId = Integer.parseInt(e[0]); break; }
                }
            }
            if (cidId > 0) return new int[]{cidId, estId};
        }

        if (cid != null) return cid;
        return new int[]{cidadeDef, estadoDef};
    }

    private static String estadoIdParaIduf(int estId) {
        for (String[] e : ReferenceData.getEstados())
            if (e[0].equals(String.valueOf(estId))) return e[3];
        return null;
    }

    // ── Introspecção de schema Firebird ──────────────────────────────────────

    /**
     * Retorna o conjunto de nomes de colunas (UPPERCASE) de uma tabela na origem.
     * Usa "SELECT * FROM tabela WHERE 1=0" — cross-db (Firebird/MySQL/Postgres/SQLServer),
     * só metadata, 0 linhas. Retorna conjunto vazio em caso de erro (tabela inexistente, etc.).
     */
    protected Set<String> probeColumns(Connection conn, String tabela) {
        Set<String> result = new LinkedHashSet<String>();
        Statement st = null; ResultSet rs = null;
        try {
            st = conn.createStatement();
            // WHERE 1=0: cross-db (antes era "SELECT FIRST 0 *", sintaxe Firebird que quebrava no MySQL/DIGISAT).
            rs = st.executeQuery("SELECT * FROM " + tabela + " WHERE 1=0");
            ResultSetMetaData m = rs.getMetaData();
            for (int i = 1; i <= m.getColumnCount(); i++)
                result.add(m.getColumnName(i).toUpperCase());
        } catch (SQLException ignored) {}
        finally { close(rs); close(st); }
        return result;
    }

    /**
     * SELECT adaptativo: retorna {@code "prefixo.coluna"} se a coluna existe em {@code cols}
     * (comparação case-insensitive), senão o literal {@code "NULL"}. Use quando o schema de
     * origem varia entre clientes/dumps (ex.: DIGISAT — dump MongoDB normalizado dinamicamente;
     * uma coluna só existe se algum documento tinha o campo). Combine com {@link #probeColumns}.
     */
    protected static String colExpr(Set<String> cols, String prefixo, String coluna) {
        return (cols != null && cols.contains(coluna.toUpperCase())) ? prefixo + "." + coluna : "NULL";
    }

    /**
     * Retorna o primeiro candidato (lowercase) que existe no conjunto de colunas.
     * Comparação case-insensitive. Retorna null se nenhum candidato existir.
     *
     * Uso: String col = pick(cols, "dataemissao", "datalancamento", "datalan");
     */
    protected static String pick(Set<String> cols, String... candidates) {
        for (String c : candidates)
            if (cols.contains(c.toUpperCase())) return c.toLowerCase();
        return null;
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
    // =========================================================================
    //  RESGATE DE TELEFONE DA OBSERVACAO — memoria e SQL
    // =========================================================================
    /**
     * Rotulos de telefone que os steps de origem gravam na observacao.
     *
     * <p>MEDIDO em 17/12/2026 sobre os 103 adaptadores: FONE (33 ocorrencias), CONTATO (23),
     * TELEFONE (14), FONE-1 (9), TEL (7), TEL-1, CELULAR, CEL, FAX, TEL3, FONE1, FONE-2 —
     * com e sem espaco antes dos dois pontos. As alternativas longas vem primeiro para
     * "TELEFONE" nao ser consumido por "TEL".
     */
    private static final String ROTULOS_TELEFONE =
        "TELEFONES|TELEFONE|CELULARES|CELULAR|WHATSAPP|WHATS|CONTATOS|CONTATO"
        + "|FONES|FONE|TELS|TEL|CEL|ZAP|FAX";
    /** O rotulo, e o valor ate' o fim da linha OU ate' o proximo rotulo (ha' obs com
     *  "FONE: 5133334444 CEL: 51999887766" numa linha so'). */
    private static final java.util.regex.Pattern ROTULO_TELEFONE = java.util.regex.Pattern.compile(
        "(?i)\\b(" + ROTULOS_TELEFONE + ")\\s*-?\\s*\\d?\\s*:\\s*"
        + "([^\\r\\n;|]*?)(?=\\s*\\b(?:" + ROTULOS_TELEFONE + ")\\s*-?\\s*\\d?\\s*:|[\\r\\n;|]|$)");

    /**
     * Telefones achados numa observacao: <code>[0]</code> fixo, <code>[1]</code> celular,
     * <code>[2]</code> fax — string vazia onde nao ha.
     *
     * <p>So entra o que PARECE telefone: 8 a 11 digitos depois do {@code limparTelefone}.
     * E' esse filtro que descarta "CONTATO: Joao da Silva" (nome, nao numero) e um CNPJ de
     * 14 digitos, sem precisar de lista de excecao.
     */
    protected static String[] telefonesDaObs(String obs) {
        String[] out = { "", "", "" };
        if (obs == null || obs.isEmpty()) return out;
        java.util.regex.Matcher m = ROTULO_TELEFONE.matcher(obs);
        while (m.find()) {
            String rotulo = m.group(1).toUpperCase(java.util.Locale.ROOT);
            // Os digitos se contam no valor CRU: o limparTelefone tira DDD duplicado e
            // prefixo, entao um CNPJ de 14 digitos sairia dele com 11 e passaria por
            // telefone (pego pelo AjusteTelefoneTest em 17/12/2026).
            int digitos = extrairNumeros(m.group(2)).length();
            if (digitos < 8 || digitos > 11) continue;
            String numero = limparTelefone(m.group(2), 14);
            if (numero.isEmpty()) continue;
            int alvo = rotulo.startsWith("FAX") ? 2
                     : (rotulo.startsWith("CEL") || rotulo.startsWith("WHATS") || rotulo.equals("ZAP")) ? 1
                     : 0;
            if (out[alvo].isEmpty()) out[alvo] = numero;
        }
        // O campo principal nunca fica vazio havendo numero: sem fixo, o celular sobe. Deixar
        // "Fone" em branco com o celular na coluna de tras repete o defeito que isto corrige.
        if (out[0].isEmpty() && !out[1].isEmpty()) { out[0] = out[1]; out[1] = ""; }
        return out;
    }

    /**
     * Poe na COLUNA PROPRIA o telefone que o step de origem deixou so' na observacao.
     *
     * <p>Por que aqui e nao em cada step: em 17/12/2026, 17 steps de fornecedor e 5 de
     * cliente liam telefone da origem e gravavam so' na obs (o .txt do setor faz isso, e o
     * step copiava). Corrigir os 22 INSERTs um a um renumera os binds em silencio — a
     * armadilha que ja derrubou migracao antes. Aqui a regra vale para TODOS os sistemas,
     * inclusive os que ainda nao existem, porque o AjusteGeral roda no fim de todos.
     *
     * <p>Nunca sobrescreve campo ja preenchido e NUNCA apaga a obs: ela e' complementar
     * (historico), nao substituta. Idempotente — rodar duas vezes nao muda nada.
     */
    protected void resgatarTelefoneMem(java.util.Map<String,Object> r, String campoPrincipal, String campoSecundario) {
        String principal  = txt(r.get(campoPrincipal));
        String secundario = txt(r.get(campoSecundario));
        if (!principal.isEmpty() && !secundario.isEmpty()) return;

        String[] tel = telefonesDaObs(txt(r.get("obs")));
        if (principal.isEmpty() && !tel[0].isEmpty()) r.put(campoPrincipal, tel[0]);
        if (secundario.isEmpty()) {
            String s = !tel[1].isEmpty() ? tel[1] : tel[2];
            if (!s.isEmpty()) r.put(campoSecundario, s);
        }
    }

    /** Versao SQL (destino MySQL/H2 real) do {@link #resgatarTelefoneMem}. */
    protected void resgatarTelefoneSql(Connection c, String tabela, String campoPrincipal, String campoSecundario) {
        java.sql.Statement st = null; java.sql.ResultSet rs = null;
        java.util.List<String[]> pend = new java.util.ArrayList<>();
        try {
            st = c.createStatement();
            rs = st.executeQuery("SELECT id, COALESCE(" + campoPrincipal + ",''), COALESCE("
                + campoSecundario + ",''), COALESCE(obs,'') FROM " + tabela
                // O WHERE e' so' para nao ler a tabela inteira: quem decide e' o Java abaixo.
                + " WHERE COALESCE(" + campoPrincipal + ",'') = '' OR COALESCE(" + campoSecundario + ",'') = ''");
            while (rs.next()) {
                String id = String.valueOf(rs.getInt(1));
                String principal = rs.getString(2), secundario = rs.getString(3), obs = rs.getString(4);
                String[] tel = telefonesDaObs(obs);
                String novoP = (principal == null || principal.isEmpty()) ? tel[0] : "";
                String novoS = "";
                if (secundario == null || secundario.isEmpty()) novoS = !tel[1].isEmpty() ? tel[1] : tel[2];
                if (novoP.isEmpty() && novoS.isEmpty()) continue;
                pend.add(new String[]{ id, novoP, novoS });
            }
        } catch (java.sql.SQLException e) {
            LOG.warning("[StepBase] resgatarTelefoneSql scan " + tabela + ": " + e.getMessage());
        } finally { close(rs); close(st); }

        // PreparedStatement, nao concatenacao: o valor ja' sai so' com digitos do
        // limparTelefone, mas montar UPDATE com aspas a mao e' como nasce bug de quoting.
        for (String[] u : pend) {
            StringBuilder sets = new StringBuilder();
            if (!u[1].isEmpty()) sets.append(campoPrincipal).append("=?");
            if (!u[2].isEmpty()) {
                if (sets.length() > 0) sets.append(", ");
                sets.append(campoSecundario).append("=?");
            }
            java.sql.PreparedStatement ps = null;
            try {
                ps = c.prepareStatement("UPDATE " + tabela + " SET " + sets + " WHERE id=?");
                int i = 1;
                if (!u[1].isEmpty()) ps.setString(i++, u[1]);
                if (!u[2].isEmpty()) ps.setString(i++, u[2]);
                ps.setInt(i, Integer.parseInt(u[0]));
                ps.executeUpdate();
            } catch (java.sql.SQLException e) {
                LOG.warning("[StepBase] resgatarTelefoneSql id=" + u[0] + ": " + e.getMessage());
            } finally { close(ps); }
        }
    }

    /** Valor de celula como texto, sem NPE. */
    private static String txt(Object v) { return v == null ? "" : String.valueOf(v); }

    // =========================================================================
    //  CORRETOR DE GTIN (porta do VALIDADOR_GTIN.jar) — memória e SQL
    // =========================================================================
    /**
     * Se {@code produto.codigo_barras} não é um GTIN válido ({@link GtinValidator}),
     * realoca o valor: codigo vazio → codigo; senão referencia vazia → referencia;
     * senão anexa em observacoes ("CODIGO MIGRADO: (...)"). Sempre limpa codigo_barras
     * (idempotente — rodar 2x não duplica). Versão in-memory.
     */
    protected void corrigirGtinMem(java.util.Map<String,Object> p) {
        String barras = txt(p.get("codigo_barras")).replace("'", "").replace(" ", "").trim();
        // Antes de julgar, tira os zeros de ENCHIMENTO que o sistema de origem gravava
        // para completar o campo (ver GtinValidator.normalizar):
        //   0095188878572 -> 095188878572 (UPC-A)   0000078942653 -> 78942653 (EAN-8)
        String norm = GtinValidator.normalizar(barras);
        if (!norm.equals(barras)) { p.put("codigo_barras", norm); barras = norm; }
        // Fica no campo so' o que o LC ACEITA ao salvar o produto: o GtinValidator.valido
        // e' o mesmo Util.ValidacaoGTIN do PI.jar — digitos + comprimento 8/12/13/14 + DV
        // GS1 + os 3 primeiros digitos na lista fixa do LC (conferido em 16/12/2026: 309
        // prefixos recusados dos dois lados, zero diferenca). O prefixo voltou a condenar
        // (decisao do Ruan, 16/12/2026): deixar no campo o que o LC recusa ao salvar so'
        // gera retorno de "Codigo de barras (Gtin) invalido" e retrabalho.
        if (barras.isEmpty() || GtinValidator.valido(barras)) return;
        // Ordem de destino (decisao do Ruan, 16/12/2026): REFERENCIA primeiro, depois
        // codigo, e so' entao a observacao.
        if (txt(p.get("referencia")).isEmpty()) {
            p.put("referencia", barras);
        } else if (txt(p.get("codigo")).isEmpty()) {
            p.put("codigo", barras);
        } else {
            p.put("observacoes", txt(p.get("observacoes")) + "\r\n" + "CODIGO MIGRADO: (" + barras + ")");
        }
        p.put("codigo_barras", "");
    }

    /** Versão SQL (destino MySQL/H2 real): varre a tabela e realoca por id. */
    // package-private (e nao private) pelo mesmo motivo do `aplicarSubs`: o teste chama o
    // metodo de producao em vez de reimplementar a cascata — uma copia no teste passaria
    // mesmo com o SQL de verdade quebrado, que e' exatamente o defeito a travar aqui.
    protected void corrigirGtinSql(Connection c, String tabela) {
        java.sql.Statement st = null; java.sql.ResultSet rs = null;
        java.util.List<Object[]> pend = new java.util.ArrayList<>();
        try {
            st = c.createStatement();
            rs = st.executeQuery("SELECT id, COALESCE(codigo,''), COALESCE(referencia,''), COALESCE(codigo_barras,'') FROM " + tabela);
            while (rs.next()) {
                int id = rs.getInt(1);
                String cod = rs.getString(2), ref = rs.getString(3), bar = rs.getString(4);
                String barras = bar == null ? "" : bar.replace("'", "").replace(" ", "").trim();
                // Zeros de enchimento saem antes do julgamento (ver GtinValidator.normalizar).
                String norm = GtinValidator.normalizar(barras);
                if (norm.equals(barras) && (barras.isEmpty() || GtinValidator.valido(barras))) continue;
                pend.add(new Object[]{ id, cod, ref, norm });
            }
        } catch (java.sql.SQLException e) {
            LOG.warning("[StepBase] corrigirGtinSql scan: " + e.getMessage());
        } finally { close(rs); close(st); }

        for (Object[] u : pend) {
            int id = (Integer) u[0];
            String cod = (String) u[1], ref = (String) u[2];
            String norm = (String) u[3];
            String barras = norm.replace("'", "''");
            String sql;
            if (norm.isEmpty()) {
                // era so zeros: nao havia codigo de barras nenhum
                sql = "UPDATE " + tabela + " SET codigo_barras='' WHERE id=" + id;
            } else if (GtinValidator.valido(norm)) {
                // so perdeu o enchimento: continua GTIN valido, fica no campo certo
                sql = "UPDATE " + tabela + " SET codigo_barras='" + barras + "' WHERE id=" + id;
            } else if (ref == null || ref.isEmpty()) {
                // REFERENCIA primeiro, depois codigo (decisao do Ruan, 16/12/2026).
                sql = "UPDATE " + tabela + " SET referencia='" + barras + "', codigo_barras='' WHERE id=" + id;
            } else if (cod == null || cod.isEmpty()) {
                sql = "UPDATE " + tabela + " SET codigo='" + barras + "', codigo_barras='' WHERE id=" + id;
            } else {
                // CHAR(13), CHAR(10) — duas chamadas de UM argumento. `CHAR(13,10)` e'
                // sintaxe do MySQL; no H2 (o destino real, ver CONTRATO_MIGRACAO.md §1) o
                // CHAR so' aceita um argumento e o comando era erro de sintaxe, engolido
                // pelo execIgnore: o produto ficava com a barra invalida no campo e nada
                // era escrito em observacoes. Esta forma funciona nos dois bancos.
                sql = "UPDATE " + tabela + " SET observacoes=CONCAT(COALESCE(observacoes,''), CHAR(13), CHAR(10), 'CODIGO MIGRADO: (" + barras + ")'), codigo_barras='' WHERE id=" + id;
            }
            execIgnore(c, sql, "corrigirGtinSql");
        }
    }

}

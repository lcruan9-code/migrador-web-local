package br.com.lcsistemas.host_hotline.step;

import br.com.lcsistemas.host_hotline.core.MigracaoContext;
import br.com.lcsistemas.host_hotline.core.MigracaoException;
import br.com.lcsistemas.host_hotline.core.MigracaoStep;
import br.com.lcsistemas.host_hotline.sql.ReferenceData;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;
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
     * Prepara um INSERT no destino com <b>saneamento de tamanho de campo</b>.
     *
     * <p>Use isto em TODO INSERT deste pacote, no lugar de
     * {@code destino.prepareStatement(...)}. O statement devolvido é o mesmo de sempre do ponto
     * de vista do step — continua-se chamando {@code setString(...)} —, mas cada valor é
     * ajustado para caber na coluna em vez de derrubar a linha inteira.
     *
     * <p><b>Por que isto existe:</b> "Value too long for column" rejeitava o registro completo
     * por causa de um campo secundário. No job 78f16de5 (HOST/HOTLINE, 25/11/2026) foram
     * <b>168 produtos perdidos</b> porque a {@code referencia} passava de 50 caracteres — o
     * nome do produto repetido no campo, coisa de 51 a 58 caracteres —, e o cliente voltou
     * cobrando os itens que faltavam. O saneamento já existia na árvore {@code syspdv} desde
     * 02/09/2026, mas este pacote tem {@code StepBase} próprio e ficou de fora.
     *
     * <p>O ajuste é uma escada (ver {@link br.com.lcsistemas.syspdv.step.SaneadorTamanho}):
     * espaço duplicado → separadores de documento → zeros à esquerda → corte. Nada é escondido:
     * a primeira ocorrência sai como WARNING e o total aparece no resumo do step.
     */
    protected PreparedStatement prepararInsert(Connection destino, String sql) throws SQLException {
        return br.com.lcsistemas.syspdv.step.SaneadorTamanho.envolver(
            destino, destino.prepareStatement(sql), sql, getNome());
    }

    /** Igual a {@link #prepararInsert(Connection, String)}, com chaves geradas. */
    protected PreparedStatement prepararInsert(Connection destino, String sql, int autoGeneratedKeys)
            throws SQLException {
        return br.com.lcsistemas.syspdv.step.SaneadorTamanho.envolver(
            destino, destino.prepareStatement(sql, autoGeneratedKeys), sql, getNome());
    }

    /**
     * Registra estatística de inserção no contexto.
     *
     * <p>É aqui que o resumo do saneamento ({@code Saneamento: N valor(es)...}) é emitido,
     * pelo mesmo motivo do pacote syspdv: o step termina e o operador vê o que foi ajustado.
     */
    protected void contarInseridos(MigracaoContext ctx, int n) {
        br.com.lcsistemas.syspdv.step.SaneadorTamanho.resumir(getNome());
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

    // ── Truncamento de VARCHAR (padrao LC) ────────────────────────────────────

    /**
     * Trunca uma string ao tamanho maximo da coluna destino (padrao LC).
     * Aceita null (retorna ""), faz trim e corta o excesso. Use em TODO VARCHAR
     * para evitar "Data truncation" no MySQL real.
     */
    protected static String fit(String v, int maxLen) {
        if (v == null) return "";
        String t = v.trim();
        return (t.length() > maxLen) ? t.substring(0, maxLen) : t;
    }

    // ── Datas seguras ─────────────────────────────────────────────────────────

    /** Lê data sem lançar exceção para valores inválidos como '0000-00-00'. */
    protected static Date safeGetDate(ResultSet rs, int col) {
        try { return rs.getDate(col); } catch (SQLException ignored) { return null; }
    }

    protected static Date safeGetDate(ResultSet rs, String col) {
        try { return rs.getDate(col); } catch (SQLException ignored) { return null; }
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
                    LOG.warning("[" + stepNome + "] TB_MUNICIPIO não encontrada: " + e2.getMessage());
                }
            }
        } catch (SQLException e) {
            LOG.warning("[" + stepNome + "] Erro TB_MUNICIPIO: " + e.getMessage());
        } finally { close(rs); close(st); }
        LOG.info("[" + stepNome + "] TB_MUNICIPIO: " + mapa.size() + " registros");
        return mapa;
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
    // =========================================================================
    //  RESGATE DE TELEFONE DA OBSERVACAO — memoria e SQL
    //  CÓPIA do syspdv/step/StepBase pelo isolamento do pacote host_hotline. Se a regra
    //  mudar lá, muda aqui: o LeitorBlingTest/AjusteTelefoneTest cobre as duas.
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
            LOG.warning("[host_hotline StepBase] resgatarTelefoneSql scan " + tabela + ": " + e.getMessage());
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
                LOG.warning("[host_hotline StepBase] resgatarTelefoneSql id=" + u[0] + ": " + e.getMessage());
            } finally { close(ps); }
        }
    }

    /** Valor de celula como texto, sem NPE. */
    private static String txt(Object v) { return v == null ? "" : String.valueOf(v); }


    /**
     * GTIN invalido sai do campo de codigo de barras e vai para o primeiro lugar livre,
     * na ordem catalogada: {@code codigo} vazio -> codigo; senao {@code referencia}
     * vazia -> referencia; senao anexa em {@code observacoes}. O campo de barras fica
     * sempre limpo, entao rodar duas vezes da' o mesmo resultado.
     *
     * <p>Este pacote e' isolado e tinha so' a normalizacao de zeros: GTIN invalido
     * FICAVA no campo, e Clipp e Gdoor5 (os 2 sistemas que passam por aqui) entregavam
     * codigo que nao escaneia no PDV. Mesma regra do AjusteGeralStep do syspdv, com o
     * GtinValidator compartilhado, que e' nucleo.
     */
    protected void corrigirGtinMem(java.util.Map<String, Object> p) {
        String barras = txt(p.get("codigo_barras"))
            .replace("'", "").replace(" ", "").trim();
        // Zeros de ENCHIMENTO da origem (ver br.com.lcsistemas.syspdv.step.GtinValidator.normalizar):
        //   0095188878572 -> 095188878572 (UPC-A)   0000078942653 -> 78942653 (EAN-8)
        String norm = br.com.lcsistemas.syspdv.step.GtinValidator.normalizar(barras);
        if (!norm.equals(barras)) { p.put("codigo_barras", norm); barras = norm; }
        // Fica no campo so' o que o LC ACEITA ao salvar o produto: o br.com.lcsistemas.syspdv.step.GtinValidator.valido
        // e' o mesmo Util.ValidacaoGTIN do PI.jar — digitos + comprimento 8/12/13/14 + DV
        // GS1 + os 3 primeiros digitos na lista fixa do LC (conferido em 16/12/2026: 309
        // prefixos recusados dos dois lados, zero diferenca). O prefixo voltou a condenar
        // (decisao do Ruan, 16/12/2026): deixar no campo o que o LC recusa ao salvar so'
        // gera retorno de "Codigo de barras (Gtin) invalido" e retrabalho.
        if (barras.isEmpty() || br.com.lcsistemas.syspdv.step.GtinValidator.valido(barras)) return;
        // Ordem de destino (decisao do Ruan, 16/12/2026): REFERENCIA primeiro, depois
        // codigo, e so' entao a observacao.
        if (txt(p.get("referencia")).isEmpty()) {
            p.put("referencia", barras);
        } else if (txt(p.get("codigo")).isEmpty()) {
            p.put("codigo", barras);
        } else {
            p.put("observacoes", txt(p.get("observacoes"))
                + "\r\n" + "CODIGO MIGRADO: (" + barras + ")");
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
                // Zeros de enchimento saem antes do julgamento (ver br.com.lcsistemas.syspdv.step.GtinValidator.normalizar).
                String norm = br.com.lcsistemas.syspdv.step.GtinValidator.normalizar(barras);
                if (norm.equals(barras) && (barras.isEmpty() || br.com.lcsistemas.syspdv.step.GtinValidator.valido(barras))) continue;
                pend.add(new Object[]{ id, cod, ref, norm });
            }
        } catch (java.sql.SQLException e) {
            LOG.warning("[host_hotline StepBase] corrigirGtinSql scan: " + e.getMessage());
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
            } else if (br.com.lcsistemas.syspdv.step.GtinValidator.valido(norm)) {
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

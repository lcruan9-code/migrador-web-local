package br.com.lcsistemas.syspdv.extracao.step;

import br.com.lcsistemas.syspdv.extracao.ExtracaoContexto;

/**
 * Step 3 — sobra só o que o cliente ainda deve, no formato que o LC novo aceita.
 *
 * Some tudo que não está em aberto ({@code status <> 'CA'}) e o crédito de cliente
 * ({@code tipo = 'CC'}), que é saldo a favor e não título. Todas as empresas são
 * preservadas — o {@code delete ... where id_empresa = 2} do guia manual existia
 * para descartar a segunda empresa, e aqui apagaria dados de propósito.
 *
 * <b>Por que {@code documento = '00'}:</b> o campo guarda o id da venda que gerou o
 * título, e venda não vai no arquivo. Mantido, apontaria para registro inexistente.
 * O número original é preservado em {@code n_documento} ANTES de ser sobrescrito.
 *
 * <b>Os produtos do título viram texto na observação.</b> Zerar o {@code documento} corta a
 * única ligação entre o título e o que foi vendido — depois disso ninguém mais sabe o que o
 * cliente está devendo. Antes de cortar, a lista de itens da venda é copiada para a
 * {@code obs} (longtext, cabe), no formato "produto  R$valor", uma por linha. Vale só para
 * {@code tipo = 'FV'}: o {@code FD} é lançamento manual do financeiro e não tem venda.
 */
public class ReceberStep extends StepExtracaoBase {

    @Override public String nome() { return "Receber"; }

    /**
     * O UPDATE que sanea o título.
     *
     * Um comando só, com as duas atribuições na ordem certa: o MySQL avalia o lado
     * direito com os valores anteriores à linha, então {@code n_documento} recebe o
     * documento original mesmo estando na mesma instrução que o zera. Separar em dois
     * UPDATEs perderia o número para sempre se o segundo rodasse primeiro — o
     * {@code TitulosSqlTest} trava essa ordem.
     *
     * {@code n_documento} é varchar(15) e {@code documento} é varchar(20): o LEFT
     * ajusta o valor em vez de deixar o banco recusar ou truncar em silêncio.
     */
    static String sqlAjuste(String schema, String carimbo) {
        return "UPDATE " + tabela(schema, "receber") + " SET "
             + "tipo = 'FD', "
             + "status = 'CA', "
             + "n_documento = LEFT(IFNULL(documento,''), 15), "
             + "documento = '00', "
             + "id_cobrador = 0, id_vendedor = 0, id_operador = 0, "
             + "id_planocontas = " + ID_PLANOCONTAS_RECEBER + ", "
             + "id_contamovimento = " + ID_CONTAMOVIMENTO_PADRAO + ", "
             + "obs = CONCAT(IFNULL(obs,''), '\\n', " + literal(carimbo) + ")";
    }

    /** Cabeçalho que o cliente lê na observação do título. */
    static final String TITULO_ITENS = "VALORES E ITENS DESCRITOS COMO NA ABERTURA DO TITULO";

    /**
     * Quanto texto o {@code GROUP_CONCAT} pode devolver, em bytes.
     *
     * O padrão do MySQL é <b>1024</b>, e ele trunca <b>sem erro</b>: uma venda de 30 itens
     * perderia o fim da lista e ninguém saberia. A {@code obs} é longtext, então o teto aqui
     * é só uma rede de segurança.
     */
    private static final int LIMITE_LISTA_BYTES = 1048576;

    /**
     * Tabela temporária da agregação.
     *
     * <p><b>Sempre qualificada pelo schema.</b> A conexão da extração não tem banco padrão
     * (quem manda é o {@code schema} do contexto, e cada statement se qualifica), então
     * {@code CREATE TEMPORARY TABLE itens_do_titulo} sem o schema morre com
     * "No database selected" — e leva a extração inteira junto, antes de entregar arquivo.
     */
    private static final String TABELA_ITENS = "itens_do_titulo";

    /** As vendas que ainda têm título, materializadas com PK. Ver {@link #sqlCriaVendas}. */
    private static final String TABELA_VENDAS = "vendas_do_titulo";

    /**
     * O índice que falta em {@code vendadet} — <b>sem ele a extração não termina</b>.
     *
     * <p><b>Medido em 24/11/2026</b>, na base de 3.065.864 linhas de {@code vendadet} e
     * 851.602 títulos FV: a agregação ficou <b>3h16min</b> em {@code Sending data}, a 100% de
     * CPU e 27,7 GB escritos, sem produzir uma linha. O {@code EXPLAIN} mostrou por quê — a
     * subconsulta do {@code receber} virou a tabela <b>dirigente</b> e o {@code vendadet} era
     * varrido inteiro a cada bloco dela ({@code Using join buffer (Block Nested Loop)}),
     * porque {@code vendadet} só tem a PK. Agregar antes não bastou: o plano do MySQL ignorou
     * a intenção.
     *
     * <p>Com o índice, o acesso ao {@code vendadet} vira {@code ref} e o Block Nested Loop
     * deixa de ser possível. O {@code vendadet} não está em {@code TABELAS_ENTREGA}, então o
     * índice nunca chega ao arquivo do cliente.
     */
    static final String INDICE_VENDADET = "ix_mig_vendadet_id_venda";

    static String sqlIndiceVendadet(String schema) {
        return "CREATE INDEX " + ident(INDICE_VENDADET) + " ON " + tabela(schema, "vendadet")
             + " (id_venda)";
    }

    /**
     * Cria o índice de {@code vendadet} se ele ainda não existir.
     *
     * <p>O MySQL 5.7 não tem {@code CREATE INDEX IF NOT EXISTS}, e a extração pode rodar duas
     * vezes sobre o mesmo schema — daí a consulta ao {@code information_schema} antes.
     */
    static void garantirIndiceVendadet(ExtracaoContexto ctx, String schema) throws Exception {
        long ja = umNumero(ctx, "SELECT COUNT(*) FROM information_schema.statistics"
                + " WHERE table_schema = " + literal(schema)
                + "   AND table_name = 'vendadet'"
                + "   AND index_name = " + literal(INDICE_VENDADET));
        if (ja > 0) return;
        ctx.log("[Receber] Criando indice em vendadet(id_venda) — sem ele a agregacao dos itens "
                + "nao termina em base grande.");
        executar(ctx, sqlIndiceVendadet(schema));
    }

    static String sqlDescartaVendas(String schema) {
        return "DROP TEMPORARY TABLE IF EXISTS " + tabela(schema, TABELA_VENDAS);
    }

    /**
     * As vendas que ainda têm título a receber, uma por linha, com PK.
     *
     * <p>Existe para tirar a subconsulta de dentro da agregação: como {@code IN (SELECT ...)},
     * o MySQL a materializava <b>sem índice</b> e a usava como tabela dirigente de um Block
     * Nested Loop sobre o {@code vendadet} inteiro. Como tabela com PK, vira {@code eq_ref}.
     *
     * <p>{@code DISTINCT} é obrigatório: uma venda parcelada tem vários títulos, e sem ele a
     * PK recusaria a segunda parcela e derrubaria a extração.
     */
    static String sqlCriaVendas(String schema) {
        return "CREATE TEMPORARY TABLE " + tabela(schema, TABELA_VENDAS) + " ("
             + "  id_venda INT(11) NOT NULL,"
             + "  PRIMARY KEY (id_venda)"
             + ")";
    }

    static String sqlPreencheVendas(String schema) {
        return "INSERT INTO " + tabela(schema, TABELA_VENDAS) + " (id_venda)"
             + " SELECT DISTINCT CAST(r.documento AS UNSIGNED)"
             + "   FROM " + tabela(schema, "receber") + " r"
             + "  WHERE IFNULL(r.tipo,'') = 'FV' AND r.documento REGEXP '^[0-9]+$'";
    }

    /**
     * O charset da coluna de texto do LC, para os literais do SQL nascerem nele.
     *
     * <p>As colunas de texto do LC sao latin1 e a conexao JDBC fala UTF-8: juntar coluna e
     * literal num {@code CONCAT} de tres partes faz o MySQL recusar com "Illegal mix of
     * collations" — erro medido em 13/10/2026 contra uma base LC de teste. Em vez de cravar
     * "latin1" no codigo, o charset vem da propria base, para valer tambem em cliente com o
     * banco em utf8.
     *
     * @return o charset da coluna, ou {@code null} quando nao der para descobrir
     */
    static String charsetDe(ExtracaoContexto ctx, String schema, String tab, String col) {
        String sql = "SELECT character_set_name FROM information_schema.columns"
                   + " WHERE table_schema = " + literal(schema)
                   + "   AND table_name = " + literal(tab)
                   + "   AND column_name = " + literal(col);
        try (java.sql.Statement st = ctx.getConn().createStatement();
             java.sql.ResultSet rs = st.executeQuery(sql)) {
            if (rs.next()) {
                String cs = rs.getString(1);
                if (cs != null && cs.matches("[A-Za-z0-9_]+")) return cs;
            }
        } catch (java.sql.SQLException e) {
            ctx.log("[Receber] Nao foi possivel ler o charset de " + tab + "." + col
                    + ": " + e.getMessage());
        }
        return null;
    }

    /** O literal ja no charset da coluna, para nao misturar collation no CONCAT. */
    static String literalNoCharset(String texto, String charset) {
        return charset == null ? literal(texto)
                               : "CONVERT(" + literal(texto) + " USING " + charset + ")";
    }

    /**
     * Tabela temporária com a lista de itens de cada venda.
     *
     * Existe por causa de desempenho: {@code vendadet} só tem índice na PK — não tem em
     * {@code id_venda} —, então subconsulta correlacionada varreria a tabela inteira uma vez
     * por título. Agregando primeiro, a varredura é UMA, e a PK da temporária dá índice para
     * o JOIN que vem depois.
     */
    /** Descarta a temporária, se tiver sobrado de uma execução anterior na mesma conexão. */
    static String sqlDescartaItens(String schema) {
        return "DROP TEMPORARY TABLE IF EXISTS " + tabela(schema, TABELA_ITENS);
    }

    static String sqlCriaItens(String schema) {
        return "CREATE TEMPORARY TABLE " + tabela(schema, TABELA_ITENS) + " ("
             + "  id_venda INT(11) NOT NULL,"
             + "  itens LONGTEXT,"
             + "  PRIMARY KEY (id_venda)"
             + ")";
    }

    /**
     * Monta a lista por venda.
     *
     * <p>Item cancelado fica de fora ({@code status} 'CT' e 'CL'): ele não entrou no valor do
     * título e listá-lo diria ao cliente que ele comprou o que devolveu. Status vazio conta
     * como bom — base antiga nem sempre preenche.
     *
     * <p>Só entram as vendas que ainda têm título, pelo {@code INNER JOIN} com a
     * {@link #sqlCriaVendas}. <b>Não use {@code IN (SELECT ...)} aqui</b>: foi exatamente
     * assim que a extração travou por 3h16min em 24/11/2026 — o MySQL materializou a
     * subconsulta sem índice e a pôs como tabela dirigente de um Block Nested Loop sobre os
     * 3.065.864 registros do {@code vendadet}. A tabela com PK mais o
     * {@link #INDICE_VENDADET} tornam esse plano impossível.
     */
    static String sqlPreencheItens(String schema, String charset) {
        return "INSERT INTO " + tabela(schema, TABELA_ITENS) + " (id_venda, itens)"
             + " SELECT vd.id_venda,"
             + "        GROUP_CONCAT(CONCAT(IFNULL(p.nome, "
             + literalNoCharset("(produto fora do cadastro)", charset) + "),"
             + "                            " + literalNoCharset("  R$", charset) + ","
             + "                            CONVERT(FORMAT(IFNULL(vd.sub_total, 0), 2)"
             + " USING " + (charset == null ? "utf8" : charset) + "))"
             + "                     ORDER BY vd.id SEPARATOR '\n')"
             + "   FROM " + tabela(schema, "vendadet") + " vd"
             + "   INNER JOIN " + tabela(schema, TABELA_VENDAS) + " t ON t.id_venda = vd.id_venda"
             + "   LEFT JOIN " + tabela(schema, "produto") + " p ON p.id = vd.id_produto"
             + "  WHERE UPPER(TRIM(IFNULL(vd.status, 'OK'))) NOT IN ('CT','CL')"
             + "  GROUP BY vd.id_venda";
    }

    /**
     * Copia a lista para a observação do título.
     *
     * <p>{@code CAST(NULLIF(documento,'') AS UNSIGNED)} e não comparação direta: varchar com
     * int converte os dois lados para double e mata o índice; o {@code NULLIF} evita o aviso
     * de truncamento no documento vazio. O {@code REGEXP} barra documento não-numérico, que
     * viraria 0 em silêncio e casaria com venda nenhuma.
     */
    static String sqlObsComItens(String schema, String charset) {
        return "UPDATE " + tabela(schema, "receber") + " r"
             + "  INNER JOIN " + tabela(schema, TABELA_ITENS) + " i"
             + "     ON i.id_venda = CAST(NULLIF(r.documento,'') AS UNSIGNED)"
             + "   SET r.obs = CONCAT(IFNULL(r.obs,''), '\n', "
             + literalNoCharset(TITULO_ITENS, charset)
             + "                      , '\n', i.itens)"
             + " WHERE IFNULL(r.tipo,'') = 'FV'"
             + "   AND r.documento REGEXP '^[0-9]+$'"
             + "   AND i.itens IS NOT NULL";
    }

    /**
     * Guarda os produtos na observação antes de o {@code documento} ser zerado.
     *
     * <p>Não roda quando a base não tem {@code venda}/{@code vendadet} — o step é usado também
     * sobre arquivo de migração, que não traz venda nenhuma. Nesse caso não há o que copiar e
     * a extração segue igual.
     *
     * @return quantos títulos ficaram com a lista de itens na observação
     */
    static long copiarItensParaObs(ExtracaoContexto ctx, String schema) throws Exception {
        if (!temTabela(ctx, schema, "vendadet") || !temTabela(ctx, schema, "produto")) {
            ctx.log("[Receber] Base sem vendadet/produto: nao ha itens para copiar para a obs.");
            return 0;
        }
        executar(ctx, "SET SESSION group_concat_max_len = " + LIMITE_LISTA_BYTES);
        garantirIndiceVendadet(ctx, schema);
        executar(ctx, sqlDescartaItens(schema));
        executar(ctx, sqlDescartaVendas(schema));
        String charset = charsetDe(ctx, schema, "produto", "nome");
        executar(ctx, sqlCriaVendas(schema));
        executar(ctx, sqlCriaItens(schema));
        try {
            long vendas = executar(ctx, sqlPreencheVendas(schema));
            ctx.log("[Receber] " + vendas + " venda(s) com titulo em aberto; agregando os itens.");
            executar(ctx, sqlPreencheItens(schema, charset));
            long comItens = executar(ctx, sqlObsComItens(schema, charset));
            ctx.log("[Receber] " + comItens + " titulo(s) levaram a lista de produtos para a obs "
                    + "antes de o documento ser zerado.");
            return comItens;
        } finally {
            executar(ctx, sqlDescartaItens(schema));
            executar(ctx, sqlDescartaVendas(schema));
        }
    }

    @Override
    public void executar(ExtracaoContexto ctx) throws Exception {
        if (!ctx.quer("RECEBER")) {
            // Fora do escopo a tabela vai VAZIA, não vai crua.
            //
            // `receber` está sempre em TABELAS_ENTREGA, então algo é entregue de um jeito ou de
            // outro. Deixar o dado como veio entregaria o financeiro que o operador NÃO pediu, e
            // entregaria sem saneamento: `documento` apontando para venda que não existe no
            // arquivo, status misturado e título órfão — o LC do cliente recusaria na importação.
            long fora = executar(ctx, "DELETE FROM " + tabela(ctx.getSchema(), "receber"));
            renumerar(ctx, ctx.getSchema(), "receber");
            ctx.contagem(nome()).ignorados(fora);
            ctx.contagem(nome()).detalhe("fora do escopo escolhido — tabela entregue vazia ("
                    + fora + " titulo(s) nao levado(s))");
            ctx.log("[Receber] Fora do escopo: " + fora + " titulo(s) a receber NAO vao para o "
                    + "CNPJ novo; a tabela e entregue vazia.");
            return;
        }
        String schema  = ctx.getSchema();
        String receber = tabela(schema, "receber");
        String carimbo = carimbo();

        long descartados = executar(ctx, "DELETE FROM " + receber
                + " WHERE UPPER(TRIM(IFNULL(status,''))) <> 'CA'");
        descartados += executar(ctx, "DELETE FROM " + receber + " WHERE IFNULL(tipo,'') = 'CC'");

        // Título sem cliente é APAGADO — decisão do Ruan em 2026-09-06.
        //
        // É exceção deliberada à regra §3.5 da MEMORIA_MIGRACAO ("registro que não casa
        // FK vai para o padrão, não some"). Ali a regra protege cadastro; aqui é
        // financeiro, e apontar um título para o cliente padrão criaria uma cobrança
        // no nome de quem não deve. O LC também recusaria a linha na importação.
        //
        // Sai contado e registrado na amostra de erro, nunca em silêncio.
        long orfaos = executar(ctx, "DELETE FROM " + receber
                + " WHERE id_cliente NOT IN (SELECT id FROM " + tabela(schema, "cliente") + ")");
        if (orfaos > 0) {
            ctx.guardarAmostraErro(nome(), orfaos + " titulo(s) a receber sem cliente correspondente.");
            ctx.log("[Receber] " + orfaos + " titulo(s) descartado(s) por apontar para cliente inexistente.");
        }

        // ANTES do ajuste: o sqlAjuste zera o documento, e com ele some a ligacao com a venda.
        long comItens = copiarItensParaObs(ctx, schema);

        long ajustados = executar(ctx, sqlAjuste(schema, carimbo));
        renumerar(ctx, schema, "receber");

        exigirIgual(0, umNumero(ctx, "SELECT COUNT(*) FROM " + receber
                + " WHERE IFNULL(status,'') <> 'CA'"), "titulos a receber fora do status CA");
        exigirIgual(0, umNumero(ctx, "SELECT COUNT(*) FROM " + receber
                + " WHERE IFNULL(documento,'') <> '00'"), "titulos a receber com documento nao zerado");
        exigirIgual(0, umNumero(ctx, "SELECT COUNT(*) FROM " + receber + " r "
                + "WHERE NOT EXISTS (SELECT 1 FROM " + tabela(schema, "cliente")
                + " c WHERE c.id = r.id_cliente)"), "titulos a receber orfaos");

        ctx.contagem(nome()).inseridos(ajustados);
        ctx.contagem(nome()).ignorados(descartados + orfaos);
        ctx.contagem(nome()).detalhe(ajustados + " titulo(s) em aberto, "
                + (descartados + orfaos) + " descartado(s), "
                + comItens + " com a lista de produtos na obs");
        ctx.log("[Receber] " + ajustados + " titulo(s) em aberto mantido(s); "
                + descartados + " fora de aberto ou credito de cliente"
                + (orfaos > 0 ? " e " + orfaos + " orfao(s)" : "") + " descartado(s).");
    }

    /**
     * Ids a partir de 1, com o AUTO_INCREMENT no lugar.
     *
     * O banco vai começar zerado no CNPJ novo; deixar buracos de centenas de milhares
     * de ids não quebra nada, mas confunde quem confere o financeiro na mão.
     * Atribuir em ordem crescente nunca colide: o contador é sempre menor ou igual ao
     * id que está sendo reescrito.
     */
    static void renumerar(ExtracaoContexto ctx, String schema, String tab) throws java.sql.SQLException {
        executar(ctx, "SET @c = 0");
        executar(ctx, "UPDATE " + tabela(schema, tab) + " SET id = @c := @c + 1 ORDER BY id");
        executar(ctx, "ALTER TABLE " + tabela(schema, tab) + " AUTO_INCREMENT = 1");
    }
}

package br.com.lcsistemas.syspdv.extracao.step;

import br.com.lcsistemas.syspdv.extracao.ExtracaoContexto;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Step 0 — nivela o banco restaurado com a versão ATUAL do schema do LC.
 *
 * <p><b>O problema que resolve.</b> A extração recebe o backup do cliente do jeito que ele está —
 * e o cliente pode estar em qualquer versão do LC, às vezes anos atrás. Os steps seguintes
 * escrevem no formato de <b>hoje</b>. Quando a versão do cliente não tem uma coluna que o formato
 * de hoje tem, o step morre no meio e nenhum arquivo é entregue. Foi o que aconteceu com
 * {@code Unknown column 'id_naturezaoperacao' in 'field list'} no
 * {@code estoque}: coluna que existe no schema atual e não existia naquele backup.
 *
 * <p><b>Como resolve.</b> Antes de qualquer step tocar em dado, este compara as tabelas que a
 * extração usa contra o {@code banco_novo.sql} — que é o espelho versionado do schema de destino —
 * e acrescenta as colunas que faltam, com o <b>tipo e o default declarados lá</b>. Depois disso os
 * steps encontram o formato atual e a extração entrega na versão atual, venha de onde vier.
 *
 * <p>Não é remendo de uma coluna: qualquer coluna nova que o LC ganhar passa a ser suprida sozinha
 * na próxima extração de um backup antigo, sem tocar em código.
 *
 * <p><b>Só acrescenta.</b> Nunca remove, nunca troca tipo, nunca mexe em dado existente. Coluna
 * que o backup tem e o schema atual não tem fica onde está — atrapalha ninguém e jogar fora dado
 * de cliente não é decisão de um step de compatibilidade.
 *
 * <p><b>Limite conhecido:</b> tabela inteira faltando não é criada aqui. Se um backup for tão
 * antigo que não tenha, por exemplo, {@code estoquesaldo}, o step avisa nomeando a tabela e a
 * extração para com uma mensagem que diz o que fazer — melhor que criar tabela vazia e entregar
 * um banco que parece certo e não é.
 */
public class NivelamentoStep extends StepExtracaoBase {

    /** Espelho versionado do schema de destino (o mesmo que o bootstrap da migração usa). */
    private static final String RECURSO_SCHEMA = "/br/com/lcsistemas/syspdv/resource/banco_novo.sql";

    /**
     * Tabelas que a extração lê ou escreve. Nivelar só estas é deliberado: um {@code ALTER TABLE}
     * em MySQL reconstrói a tabela, e passar nas 235 do schema custaria minutos num backup grande
     * para acertar tabela que ninguém vai tocar.
     */
    static final String[] TABELAS = {
        "produto", "estoque", "estoquesaldo", "ajusteestoque",
        "receber", "pagar", "grupotributacao", "cliente", "fornecedor"
    };

    @Override public String nome() { return "Nivelamento"; }

    @Override
    public void executar(ExtracaoContexto ctx) throws Exception {
        String schema = ctx.getSchema();
        Map<String, Map<String, String>> alvo = lerSchemaAtual();

        List<String> ausentes = new ArrayList<String>();
        int adicionadas = 0;

        for (String tab : TABELAS) {
            Map<String, String> declaracoes = alvo.get(tab);
            if (declaracoes == null || declaracoes.isEmpty()) {
                // banco_novo.sql não declara a tabela: não é caso de compatibilidade, é
                // divergência do próprio espelho — vale avisar em vez de seguir calado.
                ctx.log("[Nivelamento] " + tab + " não está no banco_novo.sql — nada a nivelar nela.");
                continue;
            }
            if (!temTabela(ctx, schema, tab)) {
                ausentes.add(tab);
                continue;
            }

            List<String> existentes = colunas(ctx, schema, tab);
            List<String> minusculas = new ArrayList<String>();
            for (String c : existentes) minusculas.add(c.toLowerCase());

            for (Map.Entry<String, String> e : declaracoes.entrySet()) {
                if (minusculas.contains(e.getKey())) continue;
                String ddl = "ALTER TABLE " + tabela(schema, tab)
                           + " ADD COLUMN " + ident(e.getKey()) + " " + e.getValue();
                executar(ctx, ddl);
                adicionadas++;
                ctx.log("[Nivelamento] " + tab + "." + e.getKey() + " não existia neste backup — "
                      + "criada como " + e.getValue() + ".");
            }
        }

        exigir(ausentes.isEmpty(),
                "Este backup não tem a(s) tabela(s) " + ausentes + ", que a extração precisa. "
              + "É um banco de versão anterior à existência dela(s): restaure o backup num LC "
              + "atualizado, deixe o próprio sistema criar a estrutura, e gere o backup de novo.");

        ctx.contagem(nome()).inseridos(adicionadas);
        ctx.contagem(nome()).detalhe(adicionadas == 0
            ? "backup já está na versão atual do schema"
            : adicionadas + " coluna(s) acrescentada(s) para chegar na versão atual");
        ctx.log(adicionadas == 0
            ? "[Nivelamento] Backup já está na versão atual do schema — nada a fazer."
            : "[Nivelamento] " + adicionadas + " coluna(s) acrescentada(s); o backup agora está na "
              + "versão atual e os steps seguintes podem escrever no formato de hoje.");
    }

    // ── leitura do banco_novo.sql ────────────────────────────────────────────

    /**
     * @return {@code tabela → (coluna → declaração pronta para ADD COLUMN)}, só das tabelas de
     *         {@link #TABELAS}, com nomes em minúsculas.
     */
    private Map<String, Map<String, String>> lerSchemaAtual() throws Exception {
        Map<String, Map<String, String>> out = new LinkedHashMap<String, Map<String, String>>();
        java.util.Set<String> interesse = new java.util.HashSet<String>();
        for (String t : TABELAS) interesse.add(t);

        InputStream in = NivelamentoStep.class.getResourceAsStream(RECURSO_SCHEMA);
        if (in == null) throw new IllegalStateException(
            "Espelho do schema não encontrado no jar: " + RECURSO_SCHEMA);

        BufferedReader br = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
        try {
            String linha;
            String tabelaAtual = null;
            while ((linha = br.readLine()) != null) {
                String t = linha.trim();
                if (t.isEmpty() || t.startsWith("--") || t.startsWith("/*")) continue;

                if (tabelaAtual == null) {
                    String nome = nomeDoCreateTable(t);
                    if (nome != null && interesse.contains(nome)) {
                        tabelaAtual = nome;
                        out.put(nome, new LinkedHashMap<String, String>());
                    }
                    continue;
                }
                if (t.startsWith(")")) { tabelaAtual = null; continue; }   // fim do CREATE TABLE

                String[] col = colunaDaLinha(t);
                if (col != null) out.get(tabelaAtual).put(col[0], col[1]);
            }
        } finally {
            try { br.close(); } catch (Exception ignore) {}
        }
        return out;
    }

    /** {@code CREATE TABLE `produto` (} → {@code produto}; null quando a linha não é isso. */
    static String nomeDoCreateTable(String linha) {
        String up = linha.toUpperCase();
        if (!up.startsWith("CREATE TABLE")) return null;
        java.util.regex.Matcher m =
            java.util.regex.Pattern.compile("`([^`]+)`").matcher(linha);
        if (m.find()) return m.group(1).toLowerCase();
        m = java.util.regex.Pattern.compile("(?i)CREATE\\s+TABLE\\s+(?:IF\\s+NOT\\s+EXISTS\\s+)?([A-Za-z0-9_]+)")
            .matcher(linha);
        return m.find() ? m.group(1).toLowerCase() : null;
    }

    /**
     * Traduz uma linha de declaração de coluna do {@code banco_novo.sql} em
     * {@code [nome, declaração para ADD COLUMN]}. Devolve null para linha de chave/índice.
     *
     * <p>Duas correções na declaração, porque o contexto é outro: {@code AUTO_INCREMENT} sai (a
     * coluna nova nunca é a chave da tabela que já existe) e {@code NOT NULL} sem
     * {@code DEFAULT} ganha um default, senão o MySQL em modo estrito recusa o
     * {@code ALTER} numa tabela que já tem linhas.
     */
    static String[] colunaDaLinha(String linha) {
        String t = linha.trim();
        while (t.endsWith(",")) t = t.substring(0, t.length() - 1).trim();
        if (t.isEmpty()) return null;

        String up = t.toUpperCase();
        if (up.startsWith("PRIMARY KEY") || up.startsWith("KEY ") || up.startsWith("UNIQUE")
            || up.startsWith("CONSTRAINT") || up.startsWith("FOREIGN KEY")
            || up.startsWith("INDEX ") || up.startsWith("FULLTEXT")) return null;

        String nome;
        String resto;
        if (t.startsWith("`")) {
            int fim = t.indexOf('`', 1);
            if (fim < 0) return null;
            nome = t.substring(1, fim);
            resto = t.substring(fim + 1).trim();
        } else {
            int esp = t.indexOf(' ');
            if (esp < 0) return null;
            nome = t.substring(0, esp);
            resto = t.substring(esp + 1).trim();
        }
        if (nome.isEmpty() || resto.isEmpty()) return null;

        resto = resto.replaceAll("(?i)\\s*AUTO_INCREMENT\\s*", " ").trim();
        if (resto.toUpperCase().contains("NOT NULL") && !resto.toUpperCase().contains("DEFAULT")) {
            String padrao = defaultPara(resto);
            if (padrao != null) {
                resto = resto + " DEFAULT " + padrao;
            } else {
                // TEXT/BLOB não aceitam DEFAULT em MySQL. Deixar NOT NULL sem default faria o
                // ALTER falhar em tabela que já tem linhas, então a coluna nasce aceitando nulo —
                // é o mais próximo do que o backup antigo tinha (nada).
                resto = resto.replaceAll("(?i)\\s*NOT\\s+NULL\\s*", " ").trim();
            }
        }
        return new String[]{ nome.toLowerCase(), resto };
    }

    /** Default seguro pelo tipo, para o ALTER passar em tabela que já tem linhas. */
    private static String defaultPara(String declaracao) {
        String tipo = declaracao.toUpperCase();
        if (tipo.startsWith("INT") || tipo.startsWith("BIGINT") || tipo.startsWith("SMALLINT")
            || tipo.startsWith("TINYINT") || tipo.startsWith("MEDIUMINT")) return "0";
        if (tipo.startsWith("DECIMAL") || tipo.startsWith("DOUBLE") || tipo.startsWith("FLOAT")
            || tipo.startsWith("NUMERIC")) return "0.0000";
        if (tipo.startsWith("DATETIME") || tipo.startsWith("TIMESTAMP")) return "'1970-01-01 00:00:00'";
        if (tipo.startsWith("DATE")) return "'1970-01-01'";
        if (tipo.startsWith("TIME")) return "'00:00:00'";
        // TEXT/BLOB não aceitam DEFAULT em MySQL: melhor deixar nulo do que quebrar o ALTER
        if (tipo.startsWith("TEXT") || tipo.startsWith("LONGTEXT") || tipo.startsWith("MEDIUMTEXT")
            || tipo.startsWith("TINYTEXT") || tipo.contains("BLOB")) return null;
        return "''";
    }
}

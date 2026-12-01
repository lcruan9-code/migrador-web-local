package br.com.lcsistemas.syspdv.sql;

import java.sql.SQLException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;

/**
 * Separa o erro de SQL que é <b>defeito nosso</b> do que é <b>uso legítimo</b> do
 * {@code execIgnore}.
 *
 * <p><b>Por que isto existe.</b> O worker tem mais de 3.000 chamadas de {@code execIgnore}, e
 * até 01/12/2026 todas elas engoliam qualquer erro num {@code LOG.fine} — que, no nível padrão
 * do {@code java.util.logging}, <b>não aparece em lugar nenhum</b>. Dois defeitos passaram por
 * aí e chegaram ao cliente:
 *
 * <ul>
 *   <li>{@code CONCAT(DATE(NOW()),' ',TIME(NOW()))} no INSERT da {@code ajusteestoque}:
 *       {@code TIME} não existe no H2, o comando morria, a {@code ajusteestoque} ficava vazia
 *       e a {@code estoque} junto (ela é populada a partir dela). Só a {@code estoquesaldo}
 *       chegava ao cliente, e ninguém via erro;</li>
 *   <li>{@code CHAR(13,10)} no realocador de GTIN: dois argumentos é sintaxe do MySQL, e no H2
 *       o {@code CHAR} aceita um.</li>
 * </ul>
 *
 * <p><b>O corte é estreito de propósito.</b> Só três situações são tratadas como defeito, e
 * nenhuma delas é uso legítimo do {@code execIgnore}: <b>função inexistente</b>, <b>erro de
 * sintaxe</b> e <b>tipo de dado desconhecido</b>. Tudo o mais — coluna que já existe, tabela
 * que não existe, coluna que não existe — continua silencioso, porque é exatamente para isso
 * que o {@code execIgnore} serve (o worker tenta o ALTER e segue se já estiver feito).
 *
 * <p>Alargar esse corte transformaria o log numa enxurrada, e um log que ninguém lê protege
 * tanto quanto log nenhum.
 *
 * <p><b>Limite conhecido:</b> uma chamada de função que o banco interpreta como coluna escapa
 * daqui. {@code IF(1=1,'a','b')} no H2 vira {@code Column "IF" not found} (42122), que é o
 * mesmo código de uma coluna ausente de verdade. Para esses, a defesa é a varredura do SQL
 * contra um H2 real, não a classificação do erro.
 */
public final class DefeitoSql {

    private static final Logger LOG = Logger.getLogger(DefeitoSql.class.getName());

    /** H2: função inexistente. Ex.: {@code Function "TIME" not found}. */
    private static final int H2_FUNCAO_INEXISTENTE = 90022;
    /** H2: erro de sintaxe. Ex.: {@code CHAR(13,10)}. */
    private static final int H2_SINTAXE            = 42001;
    /** H2: tipo de dado desconhecido. Ex.: {@code CAST(x AS UNSIGNED)}. */
    private static final int H2_TIPO_DESCONHECIDO  = 50004;

    /** MySQL: erro de sintaxe. */
    private static final int MY_SINTAXE            = 1064;
    /** MySQL: função inexistente. */
    private static final int MY_FUNCAO_INEXISTENTE = 1305;

    /** step -> quantos comandos inválidos ele emitiu nesta execução. */
    private static final Map<String, int[]> CONTADOR = new ConcurrentHashMap<String, int[]>();

    private DefeitoSql() {}

    /**
     * O erro é defeito do nosso SQL (e não uma condição que o {@code execIgnore} espera)?
     *
     * <p>Decide pelo código do banco, não pelo texto da mensagem: o texto muda entre versões e
     * entre idiomas, o código não.
     */
    public static boolean ehDefeito(SQLException e) {
        if (e == null) return false;
        int c = e.getErrorCode();
        return c == H2_FUNCAO_INEXISTENTE || c == H2_SINTAXE || c == H2_TIPO_DESCONHECIDO
            || c == MY_SINTAXE || c == MY_FUNCAO_INEXISTENTE;
    }

    /**
     * Registra a falha: WARNING no log da migração quando é defeito, e nada quando é a
     * condição esperada — quem quiser ver essas pode subir o nível para FINE.
     *
     * @return true se era defeito (o chamador pode usar para contabilizar).
     */
    public static boolean registrar(SQLException e, String step, String descricao, String sql) {
        if (!ehDefeito(e)) {
            LOG.fine("[" + step + "] ignorado (" + descricao + "): " + e.getMessage());
            return false;
        }
        contador(step)[0]++;
        LOG.warning("[" + step + "] SQL INVALIDO — o comando NAO executou e a falha seria"
            + " silenciosa: " + primeiraLinha(e.getMessage())
            + " | descricao: " + descricao
            + " | sql: " + trecho(sql));
        return true;
    }

    /** Quantos comandos inválidos este step emitiu. */
    public static int total(String step) {
        int[] c = CONTADOR.get(step);
        return c == null ? 0 : c[0];
    }

    /**
     * Fecha a conta do step: se houve comando inválido, deixa um resumo no log.
     *
     * <p>Chamado de {@code contarInseridos}, que todo step executa ao terminar — o mesmo
     * lugar onde o saneamento de tamanho já publica o resumo dele.
     */
    public static void resumir(String step) {
        int n = total(step);
        if (n <= 0) return;
        LOG.warning("[" + step + "] ATENCAO: " + n + " comando(s) SQL nao executaram por serem"
            + " invalidos no banco de destino. Isso e' DEFEITO do migrador, nao da base do"
            + " cliente: o que aqueles comandos fariam NAO foi feito. Procure as linhas"
            + " 'SQL INVALIDO' acima.");
        CONTADOR.remove(step);
    }

    /** Zera os contadores — usado pelos testes. */
    public static void limpar() { CONTADOR.clear(); }

    private static int[] contador(String step) {
        int[] c = CONTADOR.get(step);
        if (c == null) {
            c = new int[]{ 0 };
            int[] anterior = CONTADOR.putIfAbsent(step, c);
            if (anterior != null) c = anterior;
        }
        return c;
    }

    private static String primeiraLinha(String msg) {
        if (msg == null) return "(sem mensagem)";
        int q = msg.indexOf('\n');
        return q < 0 ? msg : msg.substring(0, q);
    }

    /** O SQL inteiro pode ter milhares de caracteres; no log basta o começo. */
    private static String trecho(String sql) {
        if (sql == null) return "(sem sql)";
        String s = sql.replaceAll("\\s+", " ").trim();
        return s.length() <= 180 ? s : s.substring(0, 180) + "...";
    }
}

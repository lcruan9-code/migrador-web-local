package br.com.lcsistemas.syspdv.sysloja.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.logging.Logger;

/**
 * Descobre em QUAL schema o dump do SYS LOJA / TK2000 caiu.
 *
 * <p>O dump traz o próprio {@code CREATE DATABASE ... USE ...}, e o nome varia de cliente
 * para cliente: a base de referência veio como {@code sysloja_fiscal}, o script de migração
 * escreve {@code sysloja.<tabela>}, e uma instalação TK2000 pode usar outro nome ainda.
 * Como o container restaura o dump inteiro, a conexão pode acabar apontando para um schema
 * vazio e todos os steps falhariam com "table doesn't exist" — sem dizer o porquê.
 *
 * <p>Por isso a origem é sondada uma vez: procuramos o schema que realmente tem a tabela
 * {@code produtos} (preferindo o schema atual da conexão) e qualificamos todas as consultas
 * com ele. Assim o mesmo step serve para qualquer nome de banco.
 */
public final class SyslojaEsquema {

    private static final Logger LOG = Logger.getLogger(SyslojaEsquema.class.getName());
    private static final String CHAVE = "syslojaEsquema";

    /** Tabela que define o schema certo — sem ela não há migração SYS LOJA. */
    private static final String TABELA_ANCORA = "produtos";

    private SyslojaEsquema() { }

    /** Nome do schema de origem, sondado uma vez por migração. */
    public static String nome(MigracaoContext ctx, Connection origem) {
        Object cache = ctx.get(CHAVE);
        if (cache instanceof String) return (String) cache;

        String atual = "";
        String achado = null;
        Statement st = null; ResultSet rs = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery("SELECT DATABASE()");
            if (rs.next() && rs.getString(1) != null) atual = rs.getString(1);
            close(rs);

            rs = st.executeQuery(
                "SELECT table_schema FROM information_schema.tables "
                + "WHERE LOWER(table_name) = '" + TABELA_ANCORA + "' "
                + "AND table_schema NOT IN ('mysql','information_schema','performance_schema','sys')");
            while (rs.next()) {
                String esq = rs.getString(1);
                if (esq == null || esq.trim().isEmpty()) continue;
                if (esq.equalsIgnoreCase(atual)) { achado = esq; break; }   // o atual manda
                if (achado == null) achado = esq;
            }
        } catch (SQLException e) {
            LOG.warning("[SyslojaEsquema] Falha ao sondar o schema de origem: " + e.getMessage());
        } finally { close(rs); close(st); }

        String escolhido = achado != null ? achado : atual;
        if (achado == null) {
            LOG.warning("[SyslojaEsquema] Nenhum schema com a tabela '" + TABELA_ANCORA
                + "' — seguindo com o schema da conexão: " + escolhido);
        } else if (!escolhido.equalsIgnoreCase(atual)) {
            LOG.warning("[SyslojaEsquema] O dump caiu em '" + escolhido
                + "', diferente do schema da conexão ('" + atual + "') — consultas qualificadas.");
        } else {
            LOG.info("[SyslojaEsquema] Schema de origem: " + escolhido);
        }
        ctx.put(CHAVE, escolhido);
        return escolhido;
    }

    /** {@code `schema`.`tabela`} pronto para entrar no FROM. */
    public static String tabela(MigracaoContext ctx, Connection origem, String tabela) {
        return "`" + nome(ctx, origem) + "`.`" + tabela + "`";
    }

    /** true se a tabela existe no schema de origem (nem todo cliente tem todas). */
    public static boolean existe(MigracaoContext ctx, Connection origem, String tabela) {
        Statement st = null; ResultSet rs = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT 1 FROM information_schema.tables WHERE table_schema = '"
                + nome(ctx, origem) + "' AND LOWER(table_name) = '" + tabela.toLowerCase() + "'");
            return rs.next();
        } catch (SQLException e) {
            LOG.warning("[SyslojaEsquema] Erro checando a tabela " + tabela + ": " + e.getMessage());
            return false;
        } finally { close(rs); close(st); }
    }

    private static void close(Statement s)  { if (s  != null) try { s.close();  } catch (SQLException ignored) { } }
    private static void close(ResultSet rs) { if (rs != null) try { rs.close(); } catch (SQLException ignored) { } }
}

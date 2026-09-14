package br.com.lcsistemas.syspdv.gestores;

import br.com.lcsistemas.syspdv.config.MigracaoConfig;
import br.com.lcsistemas.syspdv.firebird.GerenciadorFirebird.LogCallback;
import br.com.lcsistemas.syspdv.postgres.GerenciadorPostgres;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.logging.Logger;

/**
 * Locais de armazenagem do GESTORES/BRAJAN, lidos do backup antes de migrar.
 *
 * <p><b>Por que existe.</b> A origem guarda uma linha de {@code est_estoque.saldo_atual}
 * por (produto, local). Sem escolher o local não dá para saber se o estoque do LC é o da
 * loja, o do depósito, ou a soma — e o script do setor resolvia isso com um
 * {@code cod_local = 2} fixo, que é o depósito DAQUELE cliente. Em outro cliente o 2 é
 * outra coisa, ou nem existe, e o estoque vinha zerado sem ninguém notar.
 *
 * <p><b>Por que não restaura tudo.</b> O backup do cliente tem 645 MB e a restauração
 * completa é a parte cara da migração. {@code est_local_estoque} tem dezenas de linhas;
 * restaurar só ela (pg_restore -t) custa segundos. O operador escolhe, e aí sim a
 * migração paga o restore inteiro — uma vez.
 *
 * <p>Classe isolada no pacote do sistema, como manda a regra do projeto: nenhum outro
 * sistema conhece nem depende disto.
 */
public final class LocaisEstoque {

    private static final Logger LOG = Logger.getLogger(LocaisEstoque.class.getName());

    /** Tabela que guarda a lista; é a única restaurada. */
    private static final String TABELA = "est_local_estoque";

    private LocaisEstoque() {}

    /** Um local, como o portal desenha na combo. */
    public static final class Local {
        public final int cod;
        public final String desc;
        Local(int cod, String desc) { this.cod = cod; this.desc = desc; }
    }

    /**
     * Sobe um Postgres descartável, restaura só {@link #TABELA} e lê os locais.
     *
     * <p>O container é sempre removido no fim, inclusive em erro — um container órfão
     * por inspeção abandonada seria o mesmo vazamento de disco que já custou uma manhã
     * com os bancos H2 esquecidos em /tmp.
     *
     * @throws Exception com mensagem legível; quem chama mostra ao operador, que tem a
     *         saída manual. A inspeção nunca pode ser o que impede a migração.
     */
    public static List<Local> ler(File backup, LogCallback log) throws Exception {
        if (backup == null || !backup.isFile()) {
            throw new IllegalStateException("O arquivo do job não foi encontrado no servidor.");
        }

        MigracaoConfig cfg = new MigracaoConfig();
        cfg.setTipoOrigem("postgres");
        cfg.setPgSchema("public");

        GerenciadorPostgres pg = new GerenciadorPostgres("locais-" + System.currentTimeMillis());
        pg.setSomenteTabelas(Arrays.asList(TABELA));
        try {
            if (!pg.prepararInstancia(cfg, backup, log)) {
                throw new IllegalStateException("Não consegui preparar o Postgres para ler os locais.");
            }
            return consultar(cfg);
        } finally {
            pg.encerrar(log);   // sempre; inspeção abandonada não deixa container de pé
        }
    }

    /** SELECT dos locais, já ordenado como o operador espera ver na combo. */
    private static List<Local> consultar(MigracaoConfig cfg) throws Exception {
        List<Local> out = new ArrayList<Local>();
        Class.forName("org.postgresql.Driver");
        try (Connection c = DriverManager.getConnection(
                     cfg.buildUrlPostgres(), cfg.getPgUsuario(), cfg.getPgSenha());
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(
                     "SELECT cod_local, desc_local FROM " + TABELA + " ORDER BY cod_local")) {
            while (rs.next()) {
                String desc = rs.getString(2);
                out.add(new Local(rs.getInt(1), desc == null ? "" : desc.trim()));
            }
        }
        LOG.info("[LocaisEstoque] " + out.size() + " local(is) encontrado(s).");
        return out;
    }
}

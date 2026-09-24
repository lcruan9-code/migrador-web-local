package br.com.lcsistemas.syspdv.unificador.step;

import br.com.lcsistemas.syspdv.unificador.dedup.DestinoCadastro;
import br.com.lcsistemas.syspdv.unificador.dedup.DestinoProduto;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.List;

/**
 * As tabelas de de-para e as colunas de rastreio, ambas temporárias.
 *
 * O de-para vive no schema da matriz com uma coluna {@code schema_origem}, porque
 * a rodada tem N filiais e a filial 2 precisa enxergar o que a filial 1 criou.
 *
 * As tabelas de destino ganham {@code mig_id_origem} + {@code mig_schema_origem}.
 * A spec cita só a primeira; a segunda foi necessária porque com N filiais o id de
 * origem sozinho é ambíguo (a filial 1 e a filial 2 têm, ambas, um produto 37) e
 * sem ela a leitura do id recém-gerado casaria com a linha errada. As duas são
 * removidas ao fim da rodada por {@link #remover}.
 */
public final class Mapas {

    public static final String MAP_PRODUTO    = "mig_map_produto";
    public static final String MAP_CLIENTE    = "mig_map_cliente";
    public static final String MAP_FORNECEDOR = "mig_map_fornecedor";

    public static final String COL_ID_ORIGEM     = "mig_id_origem";
    public static final String COL_SCHEMA_ORIGEM = "mig_schema_origem";

    /** Tabelas de destino que recebem as colunas de rastreio. */
    private static final String[] RASTREADAS = { "produto", "cliente", "fornecedor" };

    private Mapas() {}

    // ── Criação e limpeza ───────────────────────────────────────────────────

    public static void preparar(Connection conn, String matriz) throws SQLException {
        try (Statement st = conn.createStatement()) {
            st.execute("CREATE TABLE IF NOT EXISTS `" + matriz + "`.`" + MAP_PRODUTO + "` ("
                    + " schema_origem VARCHAR(64) NOT NULL,"
                    + " id_origem  INT NOT NULL,"
                    + " id_destino INT NULL,"
                    + " id_lider   INT NOT NULL,"
                    + " criterio   VARCHAR(12) NOT NULL,"
                    + " PRIMARY KEY (schema_origem, id_origem),"
                    + " KEY k_lider (schema_origem, id_lider)"
                    + ") ENGINE=InnoDB DEFAULT CHARSET=latin1");

            for (String t : new String[]{ MAP_CLIENTE, MAP_FORNECEDOR }) {
                st.execute("CREATE TABLE IF NOT EXISTS `" + matriz + "`.`" + t + "` ("
                        + " schema_origem VARCHAR(64) NOT NULL,"
                        + " id_origem  INT NOT NULL,"
                        + " id_destino INT NULL,"
                        + " id_lider   INT NOT NULL,"
                        + " criterio   VARCHAR(12) NOT NULL,"
                        + " PRIMARY KEY (schema_origem, id_origem),"
                        + " KEY k_lider_cad (schema_origem, id_lider)"
                        + ") ENGINE=InnoDB DEFAULT CHARSET=latin1");
            }

            st.execute("CREATE TABLE IF NOT EXISTS `" + matriz + "`.`"
                    + CadastroAuxiliarStep.MAP_AUX + "` ("
                    + " schema_origem VARCHAR(64) NOT NULL,"
                    + " tabela        VARCHAR(30) NOT NULL,"
                    + " id_origem     INT NOT NULL,"
                    + " id_destino    INT NULL,"
                    + " PRIMARY KEY (schema_origem, tabela, id_origem)"
                    + ") ENGINE=InnoDB DEFAULT CHARSET=latin1");
        }

        for (String tab : RASTREADAS) {
            adicionarColuna(conn, matriz, tab, COL_ID_ORIGEM,     "INT NULL");
            adicionarColuna(conn, matriz, tab, COL_SCHEMA_ORIGEM, "VARCHAR(64) NULL");
        }
    }

    /**
     * Tira todo vestígio do trabalho: as tabelas de de-para e as colunas de
     * rastreio. Roda depois da última filial e ANTES de gerar o dump — o arquivo
     * que o cliente importa tem que ser um LC comum.
     */
    public static void remover(Connection conn, String matriz) throws SQLException {
        try (Statement st = conn.createStatement()) {
            for (String t : new String[]{ MAP_PRODUTO, MAP_CLIENTE, MAP_FORNECEDOR,
                                          CadastroAuxiliarStep.MAP_AUX }) {
                st.execute("DROP TABLE IF EXISTS `" + matriz + "`.`" + t + "`");
            }
        }
        for (String tab : RASTREADAS) {
            removerColuna(conn, matriz, tab, COL_ID_ORIGEM);
            removerColuna(conn, matriz, tab, COL_SCHEMA_ORIGEM);
        }
    }

    /** Apaga o de-para desta filial — deixa a rodada repetível sem lixo anterior. */
    public static void limpar(Connection conn, String matriz, String schemaFilial)
            throws SQLException {
        for (String t : new String[]{ MAP_PRODUTO, MAP_CLIENTE, MAP_FORNECEDOR }) {
            try (PreparedStatement ps = conn.prepareStatement(
                    "DELETE FROM `" + matriz + "`.`" + t + "` WHERE schema_origem = ?")) {
                ps.setString(1, schemaFilial);
                ps.executeUpdate();
            }
        }
    }

    // ── Gravação do de-para ─────────────────────────────────────────────────

    public static void gravarProduto(Connection conn, String matriz, String schemaFilial,
                                     List<DestinoProduto> linhas) throws SQLException {
        String sql = "INSERT INTO `" + matriz + "`.`" + MAP_PRODUTO + "` "
                   + "(schema_origem, id_origem, id_destino, id_lider, criterio) VALUES (?,?,?,?,?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            int naFila = 0;
            for (DestinoProduto d : linhas) {
                ps.setString(1, schemaFilial);
                ps.setInt(2, d.getIdOrigem());
                if (d.getIdDestino() == null) ps.setNull(3, Types.INTEGER);
                else ps.setInt(3, d.getIdDestino().intValue());
                ps.setInt(4, d.getIdLider());
                ps.setString(5, d.getCriterio());
                ps.addBatch();
                if (++naFila % 1000 == 0) ps.executeBatch();
            }
            ps.executeBatch();
        }
    }

    public static void gravarCadastro(Connection conn, String matriz, String tabelaMapa,
                                      String schemaFilial, List<DestinoCadastro> linhas)
            throws SQLException {
        String sql = "INSERT INTO `" + matriz + "`.`" + tabelaMapa + "` "
                   + "(schema_origem, id_origem, id_destino, id_lider, criterio) VALUES (?,?,?,?,?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            int naFila = 0;
            for (DestinoCadastro d : linhas) {
                ps.setString(1, schemaFilial);
                ps.setInt(2, d.getIdOrigem());
                if (d.getIdDestino() == null) ps.setNull(3, Types.INTEGER);
                else ps.setInt(3, d.getIdDestino().intValue());
                ps.setInt(4, d.getIdLider());
                ps.setString(5, d.getCriterio());
                ps.addBatch();
                if (++naFila % 1000 == 0) ps.executeBatch();
            }
            ps.executeBatch();
        }
    }

    // ── Internos ────────────────────────────────────────────────────────────

    private static void adicionarColuna(Connection conn, String schema, String tab,
                                        String coluna, String tipo) throws SQLException {
        if (existeColuna(conn, schema, tab, coluna)) return;
        try (Statement st = conn.createStatement()) {
            st.execute("ALTER TABLE `" + schema + "`.`" + tab + "` ADD COLUMN `" + coluna + "` " + tipo);
        }
    }

    private static void removerColuna(Connection conn, String schema, String tab, String coluna)
            throws SQLException {
        if (!existeColuna(conn, schema, tab, coluna)) return;
        try (Statement st = conn.createStatement()) {
            st.execute("ALTER TABLE `" + schema + "`.`" + tab + "` DROP COLUMN `" + coluna + "`");
        }
    }

    private static boolean existeColuna(Connection conn, String schema, String tab, String coluna)
            throws SQLException {
        String sql = "SELECT COUNT(*) FROM information_schema.columns "
                   + "WHERE table_schema = ? AND table_name = ? AND column_name = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, schema);
            ps.setString(2, tab);
            ps.setString(3, coluna);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getLong(1) > 0;
            }
        }
    }
}

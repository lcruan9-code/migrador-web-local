package br.com.lcsistemas.syspdv.unificador;

import br.com.lcsistemas.syspdv.unificador.modelo.AlocacaoProposta;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Garante que a empresa e o local de estoque de destino existem ANTES de qualquer
 * step rodar, e devolve o {@code id_localestoque} que os steps vão usar.
 *
 * O {@code id_localestoque} NUNCA é derivado do número da empresa: vem da alocação
 * confirmada pelo operador ou é criado aqui. No caso validado em 2026-09-03 o local
 * da empresa 2 era o 3 — o 2 pertencia à empresa 1 e estava inativo. Um script que
 * assumisse {@code id_localestoque = id_empresa} gravaria estoque no lugar errado.
 */
public final class PreparadorDestino {

    private PreparadorDestino() {}

    /**
     * @return o {@code id_localestoque} de destino, já existente e pertencente à
     *         empresa de destino
     */
    public static int preparar(Connection conn, String matriz, String schemaFilial,
                               AlocacaoProposta alvo) throws SQLException {
        int idEmpresa = alvo.getIdEmpresa();

        // Quando a matriz é a SAÍDA de uma migração (TabelasParaImportacao.sql), ela não
        // tem empresa nem localestoque — essas duas tabelas nascem com o LC, na instalação.
        // Não há o que criar nem para onde apontar: o destino é o próprio número da empresa,
        // e é o LC que vai materializar empresa e local quando importar o arquivo.
        if (!existeTabela(conn, matriz, "empresa")) {
            Integer local = alvo.getIdLocalEstoque();
            return local != null ? local.intValue() : idEmpresa;
        }

        if (!existeEmpresa(conn, matriz, idEmpresa)) {
            criarEmpresa(conn, matriz, schemaFilial, idEmpresa);
        }

        Integer escolhido = alvo.getIdLocalEstoque();
        if (escolhido != null && !alvo.isCriarLocal()) {
            if (!localPertenceA(conn, matriz, escolhido.intValue(), idEmpresa)) {
                throw new SQLException("O local de estoque " + escolhido
                        + " nao existe ou nao pertence a empresa " + idEmpresa
                        + ". Corrija a alocacao antes de executar.");
            }
            return escolhido.intValue();
        }

        int idLocal = criarLocal(conn, matriz, schemaFilial, idEmpresa);
        // A empresa aponta para o seu local de venda; sem isso o LC abre sem estoque.
        try (PreparedStatement ps = conn.prepareStatement(
                "UPDATE `" + matriz + "`.empresa SET id_localestoquevenda = ? "
              + "WHERE id = ? AND (id_localestoquevenda IS NULL OR id_localestoquevenda = 0)")) {
            ps.setInt(1, idLocal);
            ps.setInt(2, idEmpresa);
            ps.executeUpdate();
        }
        return idLocal;
    }

    // ── Empresa ─────────────────────────────────────────────────────────────

    /** true se o schema tem a tabela — a saida de migracao nao tem empresa/localestoque. */
    private static boolean existeTabela(Connection conn, String schema, String tabela)
            throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT COUNT(*) FROM information_schema.tables "
              + "WHERE table_schema = ? AND table_name = ?")) {
            ps.setString(1, schema);
            ps.setString(2, tabela);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getLong(1) > 0;
            }
        }
    }

    private static boolean existeEmpresa(Connection conn, String matriz, int id) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT COUNT(*) FROM `" + matriz + "`.empresa WHERE id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getLong(1) > 0;
            }
        }
    }

    /**
     * Cria a empresa de destino a partir do cadastro da própria filial (a de menor
     * id, que é a principal num banco LC de loja única). O id é o escolhido pelo
     * operador, não o da origem.
     */
    private static void criarEmpresa(Connection conn, String matriz, String filial, int idEmpresa)
            throws SQLException {
        List<String> destino = colunas(conn, matriz, "empresa");
        List<String> origem  = colunas(conn, filial, "empresa");

        StringBuilder cols = new StringBuilder("`id`");
        StringBuilder vals = new StringBuilder(String.valueOf(idEmpresa));
        for (String col : destino) {
            if ("id".equalsIgnoreCase(col)) continue;
            String expr;
            if ("id_localestoquevenda".equalsIgnoreCase(col)) expr = "0";   // ajustado após criar o local
            else if ("ativo".equalsIgnoreCase(col))           expr = "'1'";
            else if (contem(origem, col))                     expr = "e.`" + col + "`";
            else continue;
            cols.append(", `").append(col).append("`");
            vals.append(", ").append(expr);
        }

        String sql = "INSERT INTO `" + matriz + "`.empresa (" + cols + ") "
                   + "SELECT " + vals + " FROM `" + filial + "`.empresa e "
                   + "WHERE e.id = (SELECT MIN(id) FROM `" + filial + "`.empresa)";
        try (Statement st = conn.createStatement()) {
            if (st.executeUpdate(sql) == 0) {
                throw new SQLException("O dump da filial " + filial
                        + " nao tem nenhuma empresa cadastrada para copiar.");
            }
        }
    }

    // ── Local de estoque ────────────────────────────────────────────────────

    private static boolean localPertenceA(Connection conn, String matriz, int idLocal, int idEmpresa)
            throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT COUNT(*) FROM `" + matriz + "`.localestoque WHERE id = ? AND id_empresa = ?")) {
            ps.setInt(1, idLocal);
            ps.setInt(2, idEmpresa);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getLong(1) > 0;
            }
        }
    }

    private static int criarLocal(Connection conn, String matriz, String filial, int idEmpresa)
            throws SQLException {
        String nome = nomeDoLocalDaFilial(conn, filial);
        String sql = "INSERT INTO `" + matriz + "`.localestoque (id_empresa, nome, ativo) VALUES (?,?,'1')";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, idEmpresa);
            ps.setString(2, nome);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) return rs.getInt(1);
            }
        }
        throw new SQLException("Nao foi possivel criar o local de estoque da empresa " + idEmpresa);
    }

    private static String nomeDoLocalDaFilial(Connection conn, String filial) throws SQLException {
        String sql = "SELECT nome FROM `" + filial + "`.localestoque "
                   + "ORDER BY (ativo = '1') DESC, id LIMIT 1";
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            if (rs.next()) {
                String n = rs.getString(1);
                if (n != null && !n.trim().isEmpty()) return n.trim();
            }
        } catch (SQLException e) {
            // Dump sem localestoque: o nome padrão do LC resolve.
        }
        return "LOJA";
    }

    // ── Utilidades ──────────────────────────────────────────────────────────

    private static List<String> colunas(Connection conn, String schema, String tab)
            throws SQLException {
        List<String> cols = new ArrayList<String>();
        String sql = "SELECT column_name FROM information_schema.columns "
                   + "WHERE table_schema = ? AND table_name = ? ORDER BY ordinal_position";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, schema);
            ps.setString(2, tab);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) cols.add(rs.getString(1));
            }
        }
        return cols;
    }

    private static boolean contem(List<String> lista, String valor) {
        for (String s : lista) if (s.equalsIgnoreCase(valor)) return true;
        return false;
    }
}

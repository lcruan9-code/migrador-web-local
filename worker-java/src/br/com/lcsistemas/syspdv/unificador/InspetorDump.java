package br.com.lcsistemas.syspdv.unificador;

import br.com.lcsistemas.syspdv.unificador.modelo.DumpInspecionado;
import br.com.lcsistemas.syspdv.unificador.modelo.EmpresaEncontrada;
import br.com.lcsistemas.syspdv.unificador.modelo.LocalEstoqueEncontrado;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/** Lê um schema restaurado e descreve o que há nele. */
public class InspetorDump {

    private final Connection conn;

    public InspetorDump(Connection conn) {
        this.conn = conn;
    }

    /** A loja de uma saída de migração é sempre a empresa 1 — é assim que o .sql é escrito. */
    private static final int EMPRESA_PRESUMIDA = 1;

    public DumpInspecionado inspecionar(String schema, String papel, String arquivo)
            throws SQLException {
        List<EmpresaEncontrada>      empresas = new ArrayList<EmpresaEncontrada>();
        List<LocalEstoqueEncontrado> locais   = new ArrayList<LocalEstoqueEncontrado>();

        // O arquivo pode ser um banco LC inteiro ou a SAÍDA de uma migração
        // (TabelasParaImportacao.sql), que leva só as tabelas de entrega — sem
        // empresa e sem localestoque. Os dois são entrada legítima: no segundo
        // caso a loja é, por construção, a empresa 1.
        boolean temEmpresa = existeTabela(schema, "empresa");
        if (temEmpresa) {
            try (Statement st = conn.createStatement();
                 ResultSet rs = st.executeQuery(
                         "SELECT id, razao_social, cnpj FROM `" + schema + "`.empresa ORDER BY id")) {
                while (rs.next()) {
                    int id = rs.getInt("id");
                    empresas.add(new EmpresaEncontrada(
                            id,
                            rs.getString("razao_social"),
                            rs.getString("cnpj"),
                            contar(schema, "produto",      id),
                            contar(schema, "estoquesaldo", id),
                            contar(schema, "receber",      id),
                            contar(schema, "pagar",        id),
                            contar(schema, "venda",        id)));
                }
            }
        } else {
            empresas.add(new EmpresaEncontrada(
                    EMPRESA_PRESUMIDA,
                    "(saida de migracao — sem cadastro de empresa)",
                    "",
                    contar(schema, "produto",      EMPRESA_PRESUMIDA),
                    contar(schema, "estoquesaldo", EMPRESA_PRESUMIDA),
                    contar(schema, "receber",      EMPRESA_PRESUMIDA),
                    contar(schema, "pagar",        EMPRESA_PRESUMIDA),
                    contar(schema, "venda",        EMPRESA_PRESUMIDA)));
        }

        if (existeTabela(schema, "localestoque")) {
            try (Statement st = conn.createStatement();
                 ResultSet rs = st.executeQuery(
                         "SELECT id, id_empresa, nome, ativo FROM `" + schema
                       + "`.localestoque ORDER BY id")) {
                while (rs.next()) {
                    locais.add(new LocalEstoqueEncontrado(
                            rs.getInt("id"),
                            rs.getInt("id_empresa"),
                            rs.getString("nome"),
                            rs.getInt("ativo") == 1));
                }
            }
        }

        return new DumpInspecionado(papel, schema, arquivo, empresas, locais, !temEmpresa);
    }

    /** true se o schema restaurado tem a tabela — saída de migração não tem todas. */
    private boolean existeTabela(String schema, String tabela) throws SQLException {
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

    /**
     * Conta o movimento de uma empresa numa tabela.
     * Tabela ausente conta zero: dump parcial é cenário legítimo e não deve derrubar
     * a inspeção inteira. Qualquer outro erro de banco é propagado.
     */
    private long contar(String schema, String tabela, int idEmpresa) throws SQLException {
        String sql = "SELECT COUNT(*) FROM `" + schema + "`.`" + tabela + "` WHERE id_empresa = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idEmpresa);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0L;
            }
        } catch (SQLException e) {
            if (tabelaNaoExiste(e)) return 0L;
            throw e;
        }
    }

    /**
     * Distingue "a tabela não existe neste dump" de qualquer outra falha.
     *
     * Um dump parcial é cenário legítimo e não pode derrubar a inspeção. Já uma
     * conexão caída ou permissão negada NÃO pode virar "zero movimento": essa
     * contagem decide se uma empresa pode receber os dados de uma filial por cima.
     */
    private static boolean tabelaNaoExiste(SQLException e) {
        return "42S02".equals(e.getSQLState()) || e.getErrorCode() == 1146;
    }
}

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

    public DumpInspecionado inspecionar(String schema, String papel, String arquivo)
            throws SQLException {
        List<EmpresaEncontrada>      empresas = new ArrayList<EmpresaEncontrada>();
        List<LocalEstoqueEncontrado> locais   = new ArrayList<LocalEstoqueEncontrado>();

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

        return new DumpInspecionado(papel, schema, arquivo, empresas, locais);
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

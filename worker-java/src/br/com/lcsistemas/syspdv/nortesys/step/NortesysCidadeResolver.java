package br.com.lcsistemas.syspdv.nortesys.step;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Logger;

/**
 * NORTESYS — resolve id_cidade/id_estado do destino por NOME do município + UF.
 *
 * <p>SCRIPT NORTESYS (blocos FORNECEDOR e CLIENTE):
 * <pre>
 *   inner join lc_sistemas.cidades e on e.nome  = c.cidade
 *   inner join lc_sistemas.estados ee on ee.uf  = c.estado
 *   where e.iduf = ee.iduf
 * </pre>
 * A origem NORTESYS guarda cidade por NOME e estado por UF (não há código IBGE nas tabelas
 * que o script usa), então a ponte é nome+UF contra o próprio destino — as duas queries
 * simples abaixo substituem o JOIN, porque origem e destino são conexões separadas.
 *
 * <p><b>Fallback.</b> O script grava números fixos quando não casa, e usa dois pares
 * DIFERENTES para a mesma migração: {@code 315/27} em {@code cadfor} e {@code 40/3} em
 * {@code clientes} (este último é o retorno de {@code BuscarCidade('AUGUSTINOPOLIS/TO')}
 * que o próprio script chama no topo dos dois blocos). Números de id só valem no banco em
 * que foram colhidos; aqui o fallback é a cidade/estado padrão escolhida pelo operador no
 * portal, igual a todos os outros sistemas do worker.
 */
public final class NortesysCidadeResolver {

    private static final Logger LOG = Logger.getLogger(NortesysCidadeResolver.class.getName());

    /** UF (upper) → {id_estado, iduf} */
    private final Map<String, String[]> estByUf = new HashMap<>();
    /** "iduf|NOME_UPPER" → id_cidade */
    private final Map<String, Integer> cidByKey = new HashMap<>();

    public NortesysCidadeResolver(Connection my) {
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, uf, iduf FROM lc_sistemas.estados");
            while (rs.next()) {
                String uf = rs.getString(2);
                if (uf != null) {
                    estByUf.put(uf.trim().toUpperCase(),
                        new String[]{ String.valueOf(rs.getInt(1)), rs.getString(3) });
                }
            }
        } catch (SQLException e) {
            LOG.warning("[NortesysCidadeResolver] estados: " + e.getMessage());
        } finally { fechar(rs); fechar(st); }

        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, nome, iduf FROM lc_sistemas.cidades");
            while (rs.next()) {
                String nome = rs.getString(2);
                String iduf = rs.getString(3);
                if (nome != null && iduf != null) {
                    cidByKey.put(iduf.trim() + "|" + nome.trim().toUpperCase(), rs.getInt(1));
                }
            }
        } catch (SQLException e) {
            LOG.warning("[NortesysCidadeResolver] cidades: " + e.getMessage());
        } finally { fechar(rs); fechar(st); }

        LOG.info("[NortesysCidadeResolver] estados=" + estByUf.size() + " cidades=" + cidByKey.size());
    }

    /** {id_cidade, id_estado}; defaults do portal quando município+UF não casarem. */
    public int[] resolver(String municipio, String uf, int cidDef, int estDef) {
        if (municipio == null || uf == null) return new int[]{ cidDef, estDef };
        String[] est = estByUf.get(uf.trim().toUpperCase());
        if (est == null || est[1] == null) return new int[]{ cidDef, estDef };
        Integer cid = cidByKey.get(est[1].trim() + "|" + municipio.trim().toUpperCase());
        if (cid == null) return new int[]{ cidDef, estDef };
        return new int[]{ cid.intValue(), Integer.parseInt(est[0]) };
    }

    private static void fechar(AutoCloseable c) {
        if (c != null) try { c.close(); } catch (Exception ignored) {}
    }
}

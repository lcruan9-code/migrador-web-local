package br.com.lcsistemas.syspdv.rm.step;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Resolve id_cidade/id_estado do destino a partir do código IBGE do município
 * guardado direto na origem RM ({@code codmunicipiofor} / {@code codmunicipiocliente}).
 * Classe própria/isolada do sistema RM.
 *
 * <p>Diferente do ESYSTEM: <b>não há tabela de cidade na origem</b> — o valor de origem
 * já é o código IBGE. Cadeia: {@code codmunicipio → lc_sistemas.cidades.codigocidade →
 * id_cidade}, e id_estado via {@code cidades.iduf → estados.id}. Fallback = defaults da tela
 * (getCidadeDefaultId/getEstadoDefaultId).
 */
public final class RmCidadeResolver {

    private static final Logger LOG = Logger.getLogger(RmCidadeResolver.class.getName());

    private final Map<String, Integer> idufParaEstado = new HashMap<>();
    private final Map<Integer, int[]> ibgeParaCidadeEstado = new HashMap<>();

    private final int cidadeDefault, estadoDefault;

    private RmCidadeResolver(int cidadeDefault, int estadoDefault) {
        this.cidadeDefault = cidadeDefault; this.estadoDefault = estadoDefault;
    }

    /** Carrega os mapas do destino (lc_sistemas). Origem não é consultada (IBGE é direto). */
    public static RmCidadeResolver carregar(Connection my, int cidadeDefault, int estadoDefault) {
        RmCidadeResolver r = new RmCidadeResolver(cidadeDefault, estadoDefault);
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, iduf FROM lc_sistemas.estados");
            while (rs.next()) {
                String iduf = rs.getString(2) != null ? rs.getString(2).trim() : "";
                if (!iduf.isEmpty()) r.idufParaEstado.put(iduf, rs.getInt(1));
            }
        } catch (Exception e) { LOG.warning("[RmCidadeResolver] estados: " + e.getMessage()); }
        finally { fechar(rs); fechar(st); }

        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, codigocidade, iduf FROM lc_sistemas.cidades");
            while (rs.next()) {
                int idCid = rs.getInt(1);
                int ibge; try { ibge = Integer.parseInt(rs.getString(2).trim()); } catch (Exception e) { continue; }
                String iduf = rs.getString(3) != null ? rs.getString(3).trim() : "";
                Integer idEst = r.idufParaEstado.get(iduf);
                if (ibge > 0 && idEst != null) r.ibgeParaCidadeEstado.put(ibge, new int[]{ idCid, idEst });
            }
        } catch (Exception e) { LOG.warning("[RmCidadeResolver] cidades: " + e.getMessage()); }
        finally { fechar(rs); fechar(st); }

        LOG.info("[RmCidadeResolver] ibgeLc=" + r.ibgeParaCidadeEstado.size());
        return r;
    }

    /** [id_cidade, id_estado] a partir do código IBGE de origem; defaults se não casar. */
    public int[] resolve(Integer codMunicipioIbge) {
        if (codMunicipioIbge != null) {
            int[] ce = ibgeParaCidadeEstado.get(codMunicipioIbge);
            if (ce != null) return ce;
        }
        return new int[]{ cidadeDefault, estadoDefault };
    }

    private static void fechar(AutoCloseable c) { if (c != null) try { c.close(); } catch (Exception ignored) {} }
}

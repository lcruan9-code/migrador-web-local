package br.com.lcsistemas.syspdv.esystem.step;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Resolve id_cidade/id_estado do destino a partir do {@code cdcidade} da origem ESYSTEM,
 * via código IBGE. Classe própria/isolada.
 *
 * <p>Cadeia (SCRIPT.txt): {@code cdcidade → goes.cidade.cdibge → lc_sistemas.cidades.codigocidade
 * → id_cidade}, e id_estado via {@code cidades.iduf → estados.id}. Fallback = defaults da tela
 * (getCidadeDefaultId/getEstadoDefaultId), aplicados também em id_cidade2/id_estado2.
 */
public final class EsystemCidadeResolver {

    private static final Logger LOG = Logger.getLogger(EsystemCidadeResolver.class.getName());

    private final Map<Integer, Integer> cidadeOrigemParaIbge = new HashMap<>();
    private final Map<String, Integer> idufParaEstado = new HashMap<>();
    private final Map<Integer, int[]> ibgeParaCidadeEstado = new HashMap<>();

    private final int cidadeDefault, estadoDefault;

    private EsystemCidadeResolver(int cidadeDefault, int estadoDefault) {
        this.cidadeDefault = cidadeDefault; this.estadoDefault = estadoDefault;
    }

    public static EsystemCidadeResolver carregar(Connection origem, Connection my,
                                                 int cidadeDefault, int estadoDefault) {
        EsystemCidadeResolver r = new EsystemCidadeResolver(cidadeDefault, estadoDefault);
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, iduf FROM lc_sistemas.estados");
            while (rs.next()) {
                String iduf = rs.getString(2) != null ? rs.getString(2).trim() : "";
                if (!iduf.isEmpty()) r.idufParaEstado.put(iduf, rs.getInt(1));
            }
        } catch (Exception e) { LOG.warning("[EsystemCidadeResolver] estados: " + e.getMessage()); }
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
        } catch (Exception e) { LOG.warning("[EsystemCidadeResolver] cidades: " + e.getMessage()); }
        finally { fechar(rs); fechar(st); }

        try {
            st = origem.createStatement();
            rs = st.executeQuery("SELECT cdcidade, cdibge FROM dbo.cidade WHERE cdibge IS NOT NULL");
            while (rs.next()) {
                int cd = rs.getInt(1);
                int ibge; try { ibge = Integer.parseInt(rs.getString(2).trim()); } catch (Exception e) { continue; }
                if (cd > 0 && ibge > 0) r.cidadeOrigemParaIbge.put(cd, ibge);
            }
        } catch (Exception e) { LOG.warning("[EsystemCidadeResolver] dbo.cidade: " + e.getMessage()); }
        finally { fechar(rs); fechar(st); }

        LOG.info("[EsystemCidadeResolver] cidadesOrigem=" + r.cidadeOrigemParaIbge.size()
            + " ibgeLc=" + r.ibgeParaCidadeEstado.size());
        return r;
    }

    /** [id_cidade, id_estado] a partir do cdcidade da origem; defaults se não casar. */
    public int[] resolve(Integer cdcidade) {
        if (cdcidade != null) {
            Integer ibge = cidadeOrigemParaIbge.get(cdcidade);
            if (ibge != null) {
                int[] ce = ibgeParaCidadeEstado.get(ibge);
                if (ce != null) return ce;
            }
        }
        return new int[]{ cidadeDefault, estadoDefault };
    }

    private static void fechar(AutoCloseable c) { if (c != null) try { c.close(); } catch (Exception ignored) {} }
}

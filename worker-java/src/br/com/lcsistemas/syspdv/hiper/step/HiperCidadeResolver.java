package br.com.lcsistemas.syspdv.hiper.step;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Resolve id_cidade/id_estado do destino a partir do {@code entidade.id_cidade} do HIPER,
 * usando o código IBGE. Classe própria/isolada (não acopla outros sistemas).
 *
 * <p>Cadeia (SCRIPT.txt linhas 145-149 / 317-321): {@code entidade.id_cidade →
 * hiper.cidade.id_ibge → lc_sistemas.cidades.codigocidade → id_cidade}, e o id_estado via
 * {@code cidades.iduf → estados.id}. Fallback = defaults da tela (getCidadeDefaultId/
 * getEstadoDefaultId), aplicados também em id_cidade2/id_estado2.
 */
public final class HiperCidadeResolver {

    private static final Logger LOG = Logger.getLogger(HiperCidadeResolver.class.getName());

    /** id_cidade (origem HIPER) → código IBGE. */
    private final Map<Integer, Integer> cidadeOrigemParaIbge = new HashMap<>();
    /** iduf (lc) → id_estado (lc). */
    private final Map<String, Integer> idufParaEstado = new HashMap<>();
    /** codigo IBGE → [id_cidade, id_estado] (lc). */
    private final Map<Integer, int[]> ibgeParaCidadeEstado = new HashMap<>();

    private final int cidadeDefault, estadoDefault;

    private HiperCidadeResolver(int cidadeDefault, int estadoDefault) {
        this.cidadeDefault = cidadeDefault; this.estadoDefault = estadoDefault;
    }

    public static HiperCidadeResolver carregar(Connection origem, Connection my,
                                               int cidadeDefault, int estadoDefault) {
        HiperCidadeResolver r = new HiperCidadeResolver(cidadeDefault, estadoDefault);

        // lc estados: iduf → id_estado
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, iduf FROM lc_sistemas.estados");
            while (rs.next()) {
                String iduf = rs.getString(2) != null ? rs.getString(2).trim() : "";
                if (!iduf.isEmpty()) r.idufParaEstado.put(iduf, rs.getInt(1));
            }
        } catch (Exception e) { LOG.warning("[HiperCidadeResolver] estados: " + e.getMessage()); }
        finally { fechar(rs); fechar(st); }

        // lc cidades: codigocidade(IBGE) → [id_cidade, id_estado]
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
        } catch (Exception e) { LOG.warning("[HiperCidadeResolver] cidades: " + e.getMessage()); }
        finally { fechar(rs); fechar(st); }

        // hiper.cidade: id_cidade(origem) → id_ibge
        try {
            st = origem.createStatement();
            rs = st.executeQuery("SELECT id_cidade, id_ibge FROM dbo.cidade WHERE id_ibge IS NOT NULL");
            while (rs.next()) {
                int idCidOrig = rs.getInt(1);
                int ibge; try { ibge = Integer.parseInt(rs.getString(2).trim()); } catch (Exception e) { continue; }
                if (idCidOrig > 0 && ibge > 0) r.cidadeOrigemParaIbge.put(idCidOrig, ibge);
            }
        } catch (Exception e) { LOG.warning("[HiperCidadeResolver] hiper.cidade: " + e.getMessage()); }
        finally { fechar(rs); fechar(st); }

        LOG.info("[HiperCidadeResolver] cidadesOrigem=" + r.cidadeOrigemParaIbge.size()
            + " ibgeLc=" + r.ibgeParaCidadeEstado.size());
        return r;
    }

    /** [id_cidade, id_estado] a partir do id_cidade da origem HIPER; defaults se não casar. */
    public int[] resolve(Integer idCidadeOrigem) {
        if (idCidadeOrigem != null) {
            Integer ibge = cidadeOrigemParaIbge.get(idCidadeOrigem);
            if (ibge != null) {
                int[] ce = ibgeParaCidadeEstado.get(ibge);
                if (ce != null) return ce;
            }
        }
        return new int[]{ cidadeDefault, estadoDefault };
    }

    private static void fechar(AutoCloseable c) { if (c != null) try { c.close(); } catch (Exception ignored) {} }
}

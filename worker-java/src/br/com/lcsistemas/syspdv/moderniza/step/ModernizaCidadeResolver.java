package br.com.lcsistemas.syspdv.moderniza.step;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Resolve id_cidade/id_estado do destino a partir do código IBGE do município.
 * Classe própria/isolada do sistema MODERNIZA.
 *
 * <p>SCRIPT MODERNIZA (linhas 47-61 do .txt): {@code entidade.id_cidade} é FK para
 * {@code moderniza.cidade.id_cidade} (não é o IBGE direto, ao contrário do RM) — o IBGE
 * vem de {@code moderniza.cidade.id_ibge}. O JOIN {@code entidade → cidade} é feito na
 * ORIGEM (SQL Server) dentro do próprio SELECT do step consumidor (Fornecedor/Cliente),
 * que já traz o {@code id_ibge} resolvido; este resolver só faz a segunda ponta:
 * {@code id_ibge → lc_sistemas.cidades.codigocidade → id_cidade/id_estado}.
 * Fallback = defaults da tela (getCidadeDefaultId/getEstadoDefaultId), com fallback
 * adicional 5016/21 (Novo Hamburgo/RS) citado no .txt (linha 50/54-55).
 */
public final class ModernizaCidadeResolver {

    private static final Logger LOG = Logger.getLogger(ModernizaCidadeResolver.class.getName());

    /** Fallback do SCRIPT (linha 54-55): Novo Hamburgo/RS. */
    private static final int CIDADE_FALLBACK_SCRIPT = 5016;
    private static final int ESTADO_FALLBACK_SCRIPT  = 21;

    private final Map<String, Integer> idufParaEstado = new HashMap<>();
    private final Map<Integer, int[]> ibgeParaCidadeEstado = new HashMap<>();

    private final int cidadeDefault, estadoDefault;

    private ModernizaCidadeResolver(int cidadeDefault, int estadoDefault) {
        this.cidadeDefault = cidadeDefault; this.estadoDefault = estadoDefault;
    }

    /** Carrega os mapas do destino (lc_sistemas). Origem não é consultada aqui (IBGE já vem resolvido no SELECT do step). */
    public static ModernizaCidadeResolver carregar(Connection my, int cidadeDefault, int estadoDefault) {
        ModernizaCidadeResolver r = new ModernizaCidadeResolver(cidadeDefault, estadoDefault);
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, iduf FROM lc_sistemas.estados");
            while (rs.next()) {
                String iduf = rs.getString(2) != null ? rs.getString(2).trim() : "";
                if (!iduf.isEmpty()) r.idufParaEstado.put(iduf, rs.getInt(1));
            }
        } catch (Exception e) { LOG.warning("[ModernizaCidadeResolver] estados: " + e.getMessage()); }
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
        } catch (Exception e) { LOG.warning("[ModernizaCidadeResolver] cidades: " + e.getMessage()); }
        finally { fechar(rs); fechar(st); }

        LOG.info("[ModernizaCidadeResolver] ibgeLc=" + r.ibgeParaCidadeEstado.size());
        return r;
    }

    /** [id_cidade, id_estado] a partir do código IBGE de origem; defaults (tela, senão SCRIPT) se não casar. */
    public int[] resolve(Integer codMunicipioIbge) {
        if (codMunicipioIbge != null) {
            int[] ce = ibgeParaCidadeEstado.get(codMunicipioIbge);
            if (ce != null) return ce;
        }
        int cid = cidadeDefault > 0 ? cidadeDefault : CIDADE_FALLBACK_SCRIPT;
        int est = estadoDefault > 0 ? estadoDefault : ESTADO_FALLBACK_SCRIPT;
        return new int[]{ cid, est };
    }

    private static void fechar(AutoCloseable c) { if (c != null) try { c.close(); } catch (Exception ignored) {} }
}

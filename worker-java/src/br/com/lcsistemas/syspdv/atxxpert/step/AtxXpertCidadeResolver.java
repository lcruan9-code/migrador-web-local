package br.com.lcsistemas.syspdv.atxxpert.step;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.Statement;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Resolve id_cidade/id_estado do destino a partir do {@code ENTIDADES.ID_CIDADES} do ATX XPERT.
 *
 * <p>Cadeia: {@code ID_CIDADES → dbo.CIDADES.<código IBGE> → lc_sistemas.cidades.codigocidade →
 * id_cidade}, e id_estado via {@code cidades.iduf → estados.id}. A {@code dbo.CIDADES} do ATX é
 * um cadastro curto do próprio cliente (9 linhas na base de referência, com nome, UF e IBGE) —
 * não é a tabela oficial, que é a {@code MUNICIPIOIBGE} com 5.566 linhas.
 *
 * <p>O nome da coluna de IBGE varia entre versões do XPERT, por isso é descoberto por
 * introspecção em vez de literal. Sem casamento, caem os defaults da tela do portal.
 */
public final class AtxXpertCidadeResolver {

    private static final Logger LOG = Logger.getLogger(AtxXpertCidadeResolver.class.getName());

    private final Map<Integer, Integer> cidadeOrigemParaIbge = new HashMap<>();
    private final Map<String, Integer> idufParaEstado = new HashMap<>();
    private final Map<Integer, int[]> ibgeParaCidadeEstado = new HashMap<>();

    private final int cidadeDefault, estadoDefault;

    private AtxXpertCidadeResolver(int cidadeDefault, int estadoDefault) {
        this.cidadeDefault = cidadeDefault; this.estadoDefault = estadoDefault;
    }

    public static AtxXpertCidadeResolver carregar(Connection origem, Connection my,
                                                  int cidadeDefault, int estadoDefault) {
        AtxXpertCidadeResolver r = new AtxXpertCidadeResolver(cidadeDefault, estadoDefault);
        Statement st = null; ResultSet rs = null;

        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, iduf FROM lc_sistemas.estados");
            while (rs.next()) {
                String iduf = rs.getString(2) != null ? rs.getString(2).trim() : "";
                if (!iduf.isEmpty()) r.idufParaEstado.put(iduf, rs.getInt(1));
            }
        } catch (Exception e) { LOG.warning("[AtxXpertCidadeResolver] estados: " + e.getMessage()); }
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
        } catch (Exception e) { LOG.warning("[AtxXpertCidadeResolver] cidades: " + e.getMessage()); }
        finally { fechar(rs); fechar(st); }

        String colIbge = colunaIbge(origem);
        if (colIbge == null) {
            LOG.warning("[AtxXpertCidadeResolver] dbo.CIDADES sem coluna de IBGE reconhecida"
                + " — cidade/estado vão para o padrão do portal.");
            return r;
        }

        try {
            st = origem.createStatement();
            rs = st.executeQuery("SELECT ID_CIDADES, CAST(" + colIbge + " AS VARCHAR(20)) AS ibge "
                + "FROM dbo.CIDADES WHERE " + colIbge + " IS NOT NULL");
            while (rs.next()) {
                int cd = rs.getInt(1);
                int ibge; try { ibge = Integer.parseInt(rs.getString(2).trim()); } catch (Exception e) { continue; }
                if (cd > 0 && ibge > 0) r.cidadeOrigemParaIbge.put(cd, ibge);
            }
        } catch (Exception e) { LOG.warning("[AtxXpertCidadeResolver] dbo.CIDADES: " + e.getMessage()); }
        finally { fechar(rs); fechar(st); }

        LOG.info("[AtxXpertCidadeResolver] colIbge=" + colIbge
            + " cidadesOrigem=" + r.cidadeOrigemParaIbge.size()
            + " ibgeLc=" + r.ibgeParaCidadeEstado.size());
        return r;
    }

    /** Descobre o nome da coluna de código IBGE em dbo.CIDADES (varia entre versões do XPERT). */
    private static String colunaIbge(Connection origem) {
        Set<String> cols = new LinkedHashSet<>();
        Statement st = null; ResultSet rs = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery("SELECT * FROM dbo.CIDADES WHERE 1=0");
            ResultSetMetaData m = rs.getMetaData();
            for (int i = 1; i <= m.getColumnCount(); i++) cols.add(m.getColumnName(i).toUpperCase());
        } catch (Exception e) { LOG.warning("[AtxXpertCidadeResolver] probe CIDADES: " + e.getMessage()); }
        finally { fechar(rs); fechar(st); }

        String[] candidatos = { "CODIGOMUN", "CODIGOCIDADE", "CODIGOIBGE", "IBGE", "CODIBGE", "CODMUNICIPIO" };
        for (String c : candidatos) if (cols.contains(c)) return c;
        return null;
    }

    /** [id_cidade, id_estado] a partir do ID_CIDADES da origem; defaults se não casar. */
    public int[] resolve(Integer idCidades) {
        if (idCidades != null) {
            Integer ibge = cidadeOrigemParaIbge.get(idCidades);
            if (ibge != null) {
                int[] ce = ibgeParaCidadeEstado.get(ibge);
                if (ce != null) return ce;
            }
        }
        return new int[]{ cidadeDefault, estadoDefault };
    }

    private static void fechar(AutoCloseable c) { if (c != null) try { c.close(); } catch (Exception ignored) {} }
}

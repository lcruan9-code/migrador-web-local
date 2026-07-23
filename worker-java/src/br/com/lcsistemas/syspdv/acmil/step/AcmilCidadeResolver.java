package br.com.lcsistemas.syspdv.acmil.step;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Resolve id_cidade/id_estado do destino a partir do {@code TB_CIDADE.COD} do ACMIL,
 * usando o código IBGE ({@code TB_CIDADE.COD_MUNICIPIO}). Classe própria/isolada.
 *
 * <p>Cadeia: {@code cliente/fornecedor.CODCID → TB_CIDADE.COD_MUNICIPIO(IBGE) →
 * lc_sistemas.cidades.codigocidade → id_cidade}, e o id_estado via {@code cidades.iduf →
 * estados.id}. Fallback = defaults da tela (getCidadeDefaultId/getEstadoDefaultId).
 *
 * <p>Também carrega o mapa de bairros ({@code TB_BAIRRO}, PK CODCID+COD) para preencher
 * o campo próprio de bairro no destino: chave {@code "CODCID|CODBAI" → BAIRRO}.
 */
public final class AcmilCidadeResolver {

    private static final Logger LOG = Logger.getLogger(AcmilCidadeResolver.class.getName());

    /** TB_CIDADE.COD (origem ACMIL) → código IBGE. */
    private final Map<Integer, Integer> cidadeOrigemParaIbge = new HashMap<>();
    /** iduf (lc) → id_estado (lc). */
    private final Map<String, Integer> idufParaEstado = new HashMap<>();
    /** codigo IBGE → [id_cidade, id_estado] (lc). */
    private final Map<Integer, int[]> ibgeParaCidadeEstado = new HashMap<>();
    /** "CODCID|CODBAI" → nome do bairro (origem ACMIL). */
    private final Map<String, String> bairros = new HashMap<>();

    private final int cidadeDefault, estadoDefault;

    private AcmilCidadeResolver(int cidadeDefault, int estadoDefault) {
        this.cidadeDefault = cidadeDefault; this.estadoDefault = estadoDefault;
    }

    public static AcmilCidadeResolver carregar(Connection origem, Connection my,
                                               int cidadeDefault, int estadoDefault) {
        AcmilCidadeResolver r = new AcmilCidadeResolver(cidadeDefault, estadoDefault);

        // lc estados: iduf → id_estado
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, iduf FROM lc_sistemas.estados");
            while (rs.next()) {
                String iduf = rs.getString(2) != null ? rs.getString(2).trim() : "";
                if (!iduf.isEmpty()) r.idufParaEstado.put(iduf, rs.getInt(1));
            }
        } catch (Exception e) { LOG.warning("[AcmilCidadeResolver] estados: " + e.getMessage()); }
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
        } catch (Exception e) { LOG.warning("[AcmilCidadeResolver] cidades: " + e.getMessage()); }
        finally { fechar(rs); fechar(st); }

        // ACMIL TB_CIDADE: COD(origem) → COD_MUNICIPIO(IBGE)
        try {
            st = origem.createStatement();
            rs = st.executeQuery("SELECT COD, COD_MUNICIPIO FROM TB_CIDADE WHERE COD_MUNICIPIO IS NOT NULL");
            while (rs.next()) {
                int codOrig = rs.getInt(1);
                String ibgeRaw = rs.getString(2);
                if (ibgeRaw == null) continue;
                int ibge; try { ibge = Integer.parseInt(ibgeRaw.trim().replaceAll("[^0-9]", "")); } catch (Exception e) { continue; }
                if (codOrig > 0 && ibge > 0) r.cidadeOrigemParaIbge.put(codOrig, ibge);
            }
        } catch (Exception e) { LOG.warning("[AcmilCidadeResolver] TB_CIDADE: " + e.getMessage()); }
        finally { fechar(rs); fechar(st); }

        // ACMIL TB_BAIRRO: (CODCID, COD) → BAIRRO
        try {
            st = origem.createStatement();
            rs = st.executeQuery("SELECT CODCID, COD, BAIRRO FROM TB_BAIRRO");
            while (rs.next()) {
                String b = rs.getString(3);
                if (b == null || b.trim().isEmpty()) continue;
                r.bairros.put(rs.getInt(1) + "|" + rs.getInt(2), b.trim());
            }
        } catch (Exception e) { LOG.warning("[AcmilCidadeResolver] TB_BAIRRO: " + e.getMessage()); }
        finally { fechar(rs); fechar(st); }

        LOG.info("[AcmilCidadeResolver] cidadesOrigem=" + r.cidadeOrigemParaIbge.size()
            + " ibgeLc=" + r.ibgeParaCidadeEstado.size() + " bairros=" + r.bairros.size());
        return r;
    }

    /** [id_cidade, id_estado] a partir do CODCID da origem ACMIL; defaults se não casar. */
    public int[] resolve(Integer codCidadeOrigem) {
        if (codCidadeOrigem != null) {
            Integer ibge = cidadeOrigemParaIbge.get(codCidadeOrigem);
            if (ibge != null) {
                int[] ce = ibgeParaCidadeEstado.get(ibge);
                if (ce != null) return ce;
            }
        }
        return new int[]{ cidadeDefault, estadoDefault };
    }

    /** Nome do bairro a partir de (CODCID, CODBAI); "" se não encontrado. */
    public String bairro(Integer codCid, Integer codBai) {
        if (codCid == null || codBai == null) return "";
        String b = bairros.get(codCid + "|" + codBai);
        return b != null ? b : "";
    }

    private static void fechar(AutoCloseable c) { if (c != null) try { c.close(); } catch (Exception ignored) {} }
}

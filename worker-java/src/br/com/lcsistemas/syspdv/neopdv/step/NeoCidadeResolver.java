package br.com.lcsistemas.syspdv.neopdv.step;


import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;

/**
 * Endereço do NEOPDV por código IBGE.
 *
 * <p>SCRIPT: {@code MUNICIPIO.CODMUNIBGE} casa com {@code lc_sistemas.cidades.codigocidade}, e
 * o estado sai da própria cidade. Quem não casa fica com a cidade/estado padrão escolhido na
 * tela do portal — é o {@code update ... set id_cidade = <default> where id_cidade is null} do
 * script.
 */
final class NeoCidadeResolver {

    private static final java.util.logging.Logger LOG =
        java.util.logging.Logger.getLogger(NeoCidadeResolver.class.getName());

    private final Map<Integer, Integer> muniParaIbge;
    private final Map<Integer, int[]> ibgeParaCidade;
    private final int cidadeDefault;
    private final int estadoDefault;

    private NeoCidadeResolver(Map<Integer, Integer> muniParaIbge,
                              Map<Integer, int[]> ibgeParaCidade,
                              int cidadeDefault, int estadoDefault) {
        this.muniParaIbge = muniParaIbge;
        this.ibgeParaCidade = ibgeParaCidade;
        this.cidadeDefault = cidadeDefault;
        this.estadoDefault = estadoDefault;
    }

    /**
     * @param ibgeParaCidade o mapa do LC (IBGE &rarr; cidade/estado), que o step carrega com o
     *                       {@code carregarMapaCidade} do StepBase — protegido, logo fora do
     *                       alcance desta classe.
     */
    static NeoCidadeResolver carregar(Connection fb, Map<Integer, int[]> ibgeParaCidade,
                                      int cidadeDefault, int estadoDefault) {
        Map<Integer, Integer> muni = new HashMap<Integer, Integer>();
        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT CODIGO, CODMUNIBGE FROM MUNICIPIO "
                               + "WHERE CODMUNIBGE IS NOT NULL");
            while (rs.next()) {
                int ibge = rs.getInt("CODMUNIBGE");
                if (ibge > 0) muni.put(Integer.valueOf(rs.getInt("CODIGO")), Integer.valueOf(ibge));
            }
        } catch (SQLException e) {
            LOG.warning("[NeoCidadeResolver] MUNICIPIO indisponivel: " + e.getMessage());
        } finally { fecha(rs); fecha(st); }

        return new NeoCidadeResolver(muni, ibgeParaCidade, cidadeDefault, estadoDefault);
    }

    /** @return {@code {id_cidade, id_estado}} do município da origem, ou o padrão da tela. */
    int[] resolve(int codMunicipio) {
        Integer ibge = muniParaIbge.get(Integer.valueOf(codMunicipio));
        if (ibge != null) {
            int[] ce = ibgeParaCidade.get(ibge);
            if (ce != null && ce.length == 2 && ce[0] > 0) return new int[]{ ce[0], ce[1] };
        }
        return new int[]{ cidadeDefault, estadoDefault };
    }

    private static void fecha(AutoCloseable c) {
        if (c != null) try { c.close(); } catch (Exception ignored) { }
    }
}

package br.com.lcsistemas.syspdv.bst.step;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Resolve a cidade do cadastro pelo código do IBGE.
 *
 * <p>O BST guarda {@code codIbge} no cliente e no fornecedor, e o LC tem o mesmo código em
 * {@code cidades.codigocidade} — então aqui não há casamento por nome, que é onde os outros
 * sistemas erram. Quem não tiver o código cai no padrão escolhido no portal.
 */
final class BstCidades {

    private static final Logger LOG = Logger.getLogger(BstCidades.class.getName());

    private final Map<String, int[]> porIbge;
    private final int cidadePadrao;
    private final int estadoPadrao;

    private BstCidades(Map<String, int[]> porIbge, int cidadePadrao, int estadoPadrao) {
        this.porIbge = porIbge;
        this.cidadePadrao = cidadePadrao;
        this.estadoPadrao = estadoPadrao;
    }

    static BstCidades carregar(Connection my, int cidadePadrao, int estadoPadrao) {
        Map<String, int[]> mapa = new HashMap<String, int[]>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery(
                "SELECT c.codigocidade, c.id, e.id FROM lc_sistemas.cidades c "
              + "INNER JOIN lc_sistemas.estados e ON e.iduf = c.iduf");
            while (rs.next()) {
                String ibge = rs.getString(1);
                if (ibge == null || ibge.trim().isEmpty()) continue;
                mapa.put(ibge.trim(), new int[] { rs.getInt(2), rs.getInt(3) });
            }
        } catch (SQLException e) {
            LOG.warning("[BstCidades] nao foi possivel carregar o de-para de IBGE: " + e.getMessage());
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException ignored) { }
            if (st != null) try { st.close(); } catch (SQLException ignored) { }
        }
        return new BstCidades(mapa, cidadePadrao, estadoPadrao);
    }

    /** Devolve {@code {id_cidade, id_estado}} — o padrão do portal quando o IBGE não resolve. */
    int[] resolver(String codIbge) {
        String k = codIbge == null ? "" : codIbge.trim();
        int[] achado = k.isEmpty() ? null : porIbge.get(k);
        return achado != null ? achado : new int[] { cidadePadrao, estadoPadrao };
    }
}

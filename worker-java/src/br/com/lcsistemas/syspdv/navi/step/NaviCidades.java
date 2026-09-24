package br.com.lcsistemas.syspdv.navi.step;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Logger;

/**
 * NAVI ({@code cidade}) — {@code id_cidade} (UUID) &rarr; código IBGE.
 *
 * <p>A tabela de cidade do NAVI é a do IBGE inteira (5.570 linhas) e o {@code codigo_cidade} é
 * o próprio código IBGE, que é a chave usada pelo {@code carregarMapaCidade} do destino.
 */
final class NaviCidades {

    private static final Logger LOG = Logger.getLogger(NaviCidades.class.getName());

    private NaviCidades() { }

    static Map<String, Integer> carregar(Connection sq) {
        Map<String, Integer> mapa = new HashMap<String, Integer>();
        Statement st = null; ResultSet rs = null;
        try {
            st = sq.createStatement();
            rs = st.executeQuery("SELECT id_cidade, codigo_cidade FROM cidade");
            while (rs.next()) {
                String id = NaviUtil.txt(rs.getString(1));
                int ibge  = (int) numero(rs.getString(2));
                if (!id.isEmpty() && ibge > 0) mapa.put(id, Integer.valueOf(ibge));
            }
        } catch (SQLException e) {
            LOG.warning("[NaviCidades] cidade: " + e.getMessage());
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException ignored) { }
            if (st != null) try { st.close(); } catch (SQLException ignored) { }
        }
        return mapa;
    }

    private static double numero(String v) {
        try {
            String so = v == null ? "" : v.replaceAll("[^0-9]", "");
            return so.isEmpty() ? 0 : Double.parseDouble(so);
        } catch (Exception e) {
            return 0;
        }
    }
}

package br.com.lcsistemas.syspdv.smallstart.step;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * Cidade/estado do SMALL START — a origem guarda os NOMES ({@code CLIFOR.CIDADE},
 * {@code CLIFOR.ESTADO}), não códigos IBGE.
 *
 * <p>O script resolve com
 * {@code join lc_sistemas.cidades cc on cc.nome = c.cidade join lc_sistemas.estados e on e.uf = c.estado}
 * e usa como default a cidade da revenda (no exemplo, IGARASSU/PE). Aqui o default vem do que o
 * operador escolheu no portal — o mesmo par que todos os outros sistemas usam.
 */
final class SmallstartCidadeResolver {

    private SmallstartCidadeResolver() {}

    /** chave "NOME|UF" e também "NOME" → [id_cidade, id_estado]. */
    static Map<String, int[]> carregar(Connection my) throws SQLException {
        Map<String, int[]> mapa = new HashMap<String, int[]>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery(
                "SELECT c.nome, e.uf, c.id, e.id FROM lc_sistemas.cidades c "
                + "INNER JOIN lc_sistemas.estados e ON e.iduf = c.iduf");
            while (rs.next()) {
                String nome = trim(rs.getString(1)).toUpperCase();
                String uf = trim(rs.getString(2)).toUpperCase();
                if (nome.isEmpty()) continue;
                int[] par = new int[]{ rs.getInt(3), rs.getInt(4) };
                mapa.put(nome + "|" + uf, par);
                if (!mapa.containsKey(nome)) mapa.put(nome, par);   // sem UF: primeira ocorrência
            }
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException ignore) {}
            if (st != null) try { st.close(); } catch (SQLException ignore) {}
        }
        return mapa;
    }

    /** Resolve por nome+UF, depois só por nome; cai no default do portal se não achar. */
    static int[] resolver(Map<String, int[]> mapa, String cidade, String uf, int cidadeDef, int estadoDef) {
        String n = trim(cidade).toUpperCase();
        String u = trim(uf).toUpperCase();
        if (!n.isEmpty()) {
            int[] par = mapa.get(n + "|" + u);
            if (par == null) par = mapa.get(n);
            if (par != null) return par;
        }
        return new int[]{ cidadeDef, estadoDef };
    }

    private static String trim(String v) { return v == null ? "" : v.trim(); }
}

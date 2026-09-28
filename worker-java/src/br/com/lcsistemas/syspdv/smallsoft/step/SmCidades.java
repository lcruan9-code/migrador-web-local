package br.com.lcsistemas.syspdv.smallsoft.step;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Cidade do SMALLSOFT: casa por <b>nome + UF</b>, não por IBGE.
 *
 * <p>O cadastro (`CLIFOR.CIDADE` / `CLIFOR.ESTADO`) só tem o texto — não há código de
 * município. O script faz {@code cidades.nome = clifor.cidade AND estados.uf = clifor.estado};
 * aqui isso vira um mapa {@code "NOME|UF" → {id_cidade, id_estado}} montado do DESTINO uma vez.
 *
 * <p>A comparação é em maiúscula e sem espaço nas pontas porque a origem mistura as duas
 * grafias na mesma base ("SERRA" e "Serra" convivem).
 */
final class SmCidades {

    private static final Logger LOG = Logger.getLogger(SmCidades.class.getName());

    private SmCidades() { }

    static Map<String, int[]> carregar(Connection my) {
        Map<String, int[]> mapa = new HashMap<String, int[]>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT c.id, c.nome, e.id, e.uf FROM lc_sistemas.cidades c "
                + "JOIN lc_sistemas.estados e ON e.iduf = c.iduf");
            while (rs.next()) {
                String nome = SmUtil.txt(rs.getString(2)).toUpperCase();
                String uf   = SmUtil.txt(rs.getString(4)).toUpperCase();
                if (nome.isEmpty() || uf.isEmpty()) continue;
                String chave = nome + "|" + uf;
                if (!mapa.containsKey(chave)) {
                    mapa.put(chave, new int[]{ rs.getInt(1), rs.getInt(3) });
                }
            }
        } catch (SQLException e) {
            LOG.warning("[SmCidades] " + e.getMessage());
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException ignored) { }
            if (st != null) try { st.close(); } catch (SQLException ignored) { }
        }
        return mapa;
    }

    /** {@code {id_cidade, id_estado}} da cidade+UF da origem, ou o padrão da tela. */
    static int[] resolver(Map<String, int[]> mapa, String cidade, String uf, int cidadeDef, int estadoDef) {
        String c = SmUtil.txt(cidade).toUpperCase();
        String u = SmUtil.txt(uf).toUpperCase();
        int[] achado = (c.isEmpty() || u.isEmpty()) ? null : mapa.get(c + "|" + u);
        return achado != null ? achado : new int[]{ cidadeDef, estadoDef };
    }
}

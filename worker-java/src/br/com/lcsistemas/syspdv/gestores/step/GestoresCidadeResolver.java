package br.com.lcsistemas.syspdv.gestores.step;

import br.com.lcsistemas.syspdv.step.*;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Resolve id_cidade/id_estado do destino a partir de NOME da cidade + UF/nome do
 * estado — específico GESTORES/BRAJAN (pes_endereco.cidade + pes_endereco.uf).
 *
 * <p>Mais robusto que o script (que casava estados.nome = uf e caía no default):
 * tenta o estado por UF e por nome; depois a cidade por nome dentro daquele estado.
 * Cai nos defaults da config quando não casa.
 */
public final class GestoresCidadeResolver {

    private static final Logger LOG = Logger.getLogger(GestoresCidadeResolver.class.getName());

    /** UF(upper) → [id_estado, iduf]. */
    private final Map<String, int[]> estadoPorUf = new HashMap<>();
    /** nome(upper) → [id_estado, iduf]. */
    private final Map<String, int[]> estadoPorNome = new HashMap<>();
    /** "NOMECIDADE|iduf" → id_cidade. */
    private final Map<String, Integer> cidadePorNomeIduf = new HashMap<>();

    private final int cidadeDefault, estadoDefault;

    private GestoresCidadeResolver(int cidadeDefault, int estadoDefault) {
        this.cidadeDefault = cidadeDefault; this.estadoDefault = estadoDefault;
    }

    public static GestoresCidadeResolver carregar(Connection my, int cidadeDefault, int estadoDefault) {
        GestoresCidadeResolver r = new GestoresCidadeResolver(cidadeDefault, estadoDefault);
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, uf, nome, iduf FROM lc_sistemas.estados");
            while (rs.next()) {
                int id = rs.getInt(1);
                String uf = up(rs.getString(2)), nome = up(rs.getString(3));
                int iduf;
                try { iduf = Integer.parseInt(rs.getString(4).trim()); } catch (Exception e) { iduf = rs.getInt(4); }
                if (!uf.isEmpty())   r.estadoPorUf.put(uf,   new int[]{ id, iduf });
                if (!nome.isEmpty()) r.estadoPorNome.put(nome, new int[]{ id, iduf });
            }
            rs.close();
            rs = st.executeQuery("SELECT id, nome, iduf FROM lc_sistemas.cidades");
            while (rs.next()) {
                int id = rs.getInt(1);
                String nome = up(rs.getString(2));
                String iduf = rs.getString(3) != null ? rs.getString(3).trim() : "";
                if (!nome.isEmpty()) r.cidadePorNomeIduf.put(nome + "|" + iduf, id);
            }
        } catch (Exception e) {
            LOG.warning("[GestoresCidadeResolver] " + e.getMessage());
        } finally { fechar(rs); fechar(st); }
        LOG.info("[GestoresCidadeResolver] estados=" + r.estadoPorUf.size() + " cidades=" + r.cidadePorNomeIduf.size());
        return r;
    }

    /** [id_cidade, id_estado]; defaults se não casar. */
    public int[] resolve(String cidade, String estadoVal) {
        String est = up(estadoVal);
        int[] estado = estadoPorUf.get(est);
        if (estado == null) estado = estadoPorNome.get(est);
        if (estado != null) {
            Integer idCidade = cidadePorNomeIduf.get(up(cidade) + "|" + estado[1]);
            if (idCidade != null) return new int[]{ idCidade, estado[0] };
            return new int[]{ cidadeDefault, estado[0] };  // estado ok, cidade não
        }
        return new int[]{ cidadeDefault, estadoDefault };
    }

    private static String up(String s) { return s == null ? "" : s.trim().toUpperCase(); }
    private static void fechar(AutoCloseable c) { if (c != null) try { c.close(); } catch (Exception ignored) {} }
}

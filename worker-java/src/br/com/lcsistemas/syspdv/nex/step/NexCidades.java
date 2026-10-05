package br.com.lcsistemas.syspdv.nex.step;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Cidade do NEX &rarr; {@code id_cidade}/{@code id_estado} do LC.
 *
 * <p>O cadastro do NEX guarda as duas coisas: o <b>código IBGE</b> ({@code End_CodMun}) e o nome
 * da cidade com a UF. O IBGE vem primeiro porque é exato; o nome é o plano B, e só vale com a UF
 * junto ou quando o nome é único no país — cidade homônima sem UF cai no padrão escolhido na
 * tela, que é melhor do que chutar o estado errado.
 *
 * <p>No banco de referência, 112 dos 582 cadastros têm cidade preenchida.
 */
final class NexCidades {

    private static final Logger LOG = Logger.getLogger(NexCidades.class.getName());

    private final Map<Integer, int[]> porIbge = new HashMap<Integer, int[]>();
    private final Map<String, int[]> porUfNome = new HashMap<String, int[]>();
    private final Map<String, int[]> porNome = new HashMap<String, int[]>();
    private final int cidadeDefault, estadoDefault;

    private NexCidades(int cidadeDefault, int estadoDefault) {
        this.cidadeDefault = cidadeDefault;
        this.estadoDefault = estadoDefault;
    }

    static NexCidades carregar(Connection my, int cidadeDefault, int estadoDefault) {
        NexCidades r = new NexCidades(cidadeDefault, estadoDefault);
        Map<String, Integer> repetidos = new HashMap<String, Integer>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery(
                "SELECT c.id, c.codigocidade, UPPER(c.nome), e.id, e.uf FROM lc_sistemas.cidades c "
                + "INNER JOIN lc_sistemas.estados e ON e.iduf = c.iduf");
            while (rs.next()) {
                int idCidade = rs.getInt(1);
                int ibge = rs.getInt(2);
                String nome = rs.getString(3) == null ? "" : rs.getString(3).trim();
                int idEstado = rs.getInt(4);
                String uf = rs.getString(5) == null ? "" : rs.getString(5).trim().toUpperCase();
                if (idCidade <= 0) continue;
                int[] par = new int[]{ idCidade, idEstado };
                if (ibge > 0) r.porIbge.put(Integer.valueOf(ibge), par);
                if (nome.isEmpty()) continue;
                r.porUfNome.put(uf + "|" + nome, par);
                Integer n = repetidos.get(nome);
                repetidos.put(nome, Integer.valueOf(n == null ? 1 : n.intValue() + 1));
                r.porNome.put(nome, par);
            }
        } catch (Exception e) {
            LOG.warning("[NexCidades] lendo cidades do destino: " + e.getMessage());
        } finally {
            if (rs != null) try { rs.close(); } catch (Exception ignored) { }
            if (st != null) try { st.close(); } catch (Exception ignored) { }
        }
        for (Map.Entry<String, Integer> e : repetidos.entrySet()) {
            if (e.getValue().intValue() > 1) r.porNome.remove(e.getKey());
        }
        LOG.info("[NexCidades] " + r.porIbge.size() + " por IBGE, " + r.porUfNome.size()
            + " por UF+nome, " + r.porNome.size() + " nome(s) sem homonimo.");
        return r;
    }

    /** [id_cidade, id_estado]; o padrão da tela quando nada casa. */
    int[] resolve(String ibge, String cidade, String uf) {
        String so = NexUtil.digitos(ibge);
        if (!so.isEmpty()) {
            try {
                int[] p = porIbge.get(Integer.valueOf(Integer.parseInt(so)));
                if (p != null) return p;
            } catch (NumberFormatException ignored) { /* código estragado: segue pelo nome */ }
        }
        String nome = cidade == null ? "" : cidade.trim().toUpperCase();
        if (!nome.isEmpty()) {
            String u = uf == null ? "" : uf.trim().toUpperCase();
            if (u.length() == 2) {
                int[] p = porUfNome.get(u + "|" + nome);
                if (p != null) return p;
            }
            int[] p = porNome.get(nome);
            if (p != null) return p;
        }
        return new int[]{ cidadeDefault, estadoDefault };
    }
}

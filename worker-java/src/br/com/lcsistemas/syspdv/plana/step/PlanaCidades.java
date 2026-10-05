package br.com.lcsistemas.syspdv.plana.step;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Cidade do PLANA (nome digitado + UF) &rarr; {@code id_cidade}/{@code id_estado} do LC.
 *
 * <p>É a ponte que o script faz com {@code JOIN lc_sistemas.cidades c ON c.nome = f.cidade},
 * aqui em memória. Nome ambíguo sem UF cai no padrão escolhido na tela — chutar o estado errado
 * é pior do que o padrão.
 */
final class PlanaCidades {

    private static final Logger LOG = Logger.getLogger(PlanaCidades.class.getName());

    private final Map<String, int[]> porUfNome = new HashMap<String, int[]>();
    private final Map<String, int[]> porNome = new HashMap<String, int[]>();
    private final int cidadeDefault, estadoDefault;

    private PlanaCidades(int cidadeDefault, int estadoDefault) {
        this.cidadeDefault = cidadeDefault;
        this.estadoDefault = estadoDefault;
    }

    static PlanaCidades carregar(Connection my, int cidadeDefault, int estadoDefault) {
        PlanaCidades r = new PlanaCidades(cidadeDefault, estadoDefault);
        Map<String, Integer> repetidos = new HashMap<String, Integer>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery(
                "SELECT c.id, UPPER(c.nome), e.id, e.uf FROM lc_sistemas.cidades c "
                + "INNER JOIN lc_sistemas.estados e ON e.iduf = c.iduf");
            while (rs.next()) {
                int idCidade = rs.getInt(1);
                String nome = rs.getString(2) == null ? "" : rs.getString(2).trim();
                int idEstado = rs.getInt(3);
                String uf = rs.getString(4) == null ? "" : rs.getString(4).trim().toUpperCase();
                if (idCidade <= 0 || nome.isEmpty()) continue;
                int[] par = new int[]{ idCidade, idEstado };
                r.porUfNome.put(uf + "|" + nome, par);
                Integer n = repetidos.get(nome);
                repetidos.put(nome, Integer.valueOf(n == null ? 1 : n.intValue() + 1));
                r.porNome.put(nome, par);
            }
        } catch (Exception e) {
            LOG.warning("[PlanaCidades] lendo cidades: " + e.getMessage());
        } finally {
            if (rs != null) try { rs.close(); } catch (Exception ignored) { }
            if (st != null) try { st.close(); } catch (Exception ignored) { }
        }
        for (Map.Entry<String, Integer> e : repetidos.entrySet()) {
            if (e.getValue().intValue() > 1) r.porNome.remove(e.getKey());
        }
        LOG.info("[PlanaCidades] " + r.porUfNome.size() + " cidade(s), " + r.porNome.size()
            + " nome(s) sem homonimo.");
        return r;
    }

    int[] resolve(String cidade, String uf) {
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

package br.com.lcsistemas.syspdv.better.step;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Resolve id_cidade/id_estado do destino a partir do NOME da cidade + UF — específico
 * BETTER DESKTOP. Classe própria/isolada (espelha o resolver do SICNET) para não
 * acoplar os sistemas.
 *
 * <p>No BETTER a origem NÃO traz cidade/UF como texto na pessoa: o endereço vem por FK
 * (pessoasbd.codigorua → ruasbd → bairrosbd → cidadesbd → ufsbd). Os steps de cliente/
 * fornecedor fazem esse JOIN na origem e passam aqui o {@code nome da cidade} + {@code sigla da UF}.
 * O SCRIPT.txt resolve por {@code cidades.nome = origem.cidade AND estados.uf = origem.uf}
 * (com {@code c.iduf = e.iduf}); aqui usamos os defaults vindos da tela
 * (getCidadeDefaultId/getEstadoDefaultId) quando não casa.
 */
public final class BetterCidadeResolver {

    private static final Logger LOG = Logger.getLogger(BetterCidadeResolver.class.getName());

    private final Map<String, int[]> estadoPorUf   = new HashMap<>();   // UF → [id_estado, iduf]
    private final Map<String, int[]> estadoPorNome = new HashMap<>();   // nome → [id_estado, iduf]
    private final Map<String, Integer> cidadePorNomeIduf = new HashMap<>(); // "NOME|iduf" → id

    private final int cidadeDefault, estadoDefault;

    private BetterCidadeResolver(int cidadeDefault, int estadoDefault) {
        this.cidadeDefault = cidadeDefault; this.estadoDefault = estadoDefault;
    }

    public static BetterCidadeResolver carregar(Connection my, int cidadeDefault, int estadoDefault) {
        BetterCidadeResolver r = new BetterCidadeResolver(cidadeDefault, estadoDefault);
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
            LOG.warning("[BetterCidadeResolver] " + e.getMessage());
        } finally { fechar(rs); fechar(st); }
        LOG.info("[BetterCidadeResolver] estados=" + r.estadoPorUf.size() + " cidades=" + r.cidadePorNomeIduf.size());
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
            return new int[]{ cidadeDefault, estado[0] };
        }
        return new int[]{ cidadeDefault, estadoDefault };
    }

    private static String up(String s) { return s == null ? "" : s.trim().toUpperCase(); }
    private static void fechar(AutoCloseable c) { if (c != null) try { c.close(); } catch (Exception ignored) {} }
}

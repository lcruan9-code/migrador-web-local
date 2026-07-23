package br.com.lcsistemas.syspdv.salepro.step;

import br.com.lcsistemas.syspdv.step.*;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Logger;

/**
 * SALEPRO — resolve cidade/estado por NOME do município + UF (PESSOA.MUNICIPIO + PESSOA.UF),
 * conforme o SCRIPT.txt (join cidades.nome = municipio, estados.uf = uf, cidades.iduf = estados.iduf).
 * Sem casar → usa os defaults do config (cidadeDefaultId / estadoDefaultId).
 */
public class SaleproCidadeResolver {

    private static final Logger LOG = Logger.getLogger(SaleproCidadeResolver.class.getName());
    private final Map<String, String[]> estByUf  = new HashMap<>(); // UF -> {estId, iduf}
    private final Map<String, Integer>  cidByKey = new HashMap<>(); // "iduf|NOMEUPPER" -> cidId

    public SaleproCidadeResolver(Connection my) {
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, uf, iduf FROM lc_sistemas.estados");
            while (rs.next()) {
                String uf = rs.getString(2);
                if (uf != null) estByUf.put(uf.trim().toUpperCase(),
                        new String[]{ String.valueOf(rs.getInt(1)), rs.getString(3) });
            }
        } catch (SQLException e) { LOG.warning("[SaleproCidadeResolver] estados: " + e.getMessage()); }
        finally { close(rs); close(st); }

        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, nome, iduf FROM lc_sistemas.cidades");
            while (rs.next()) {
                String nome = rs.getString(2); String iduf = rs.getString(3);
                if (nome != null && iduf != null)
                    cidByKey.put(iduf.trim() + "|" + nome.trim().toUpperCase(), rs.getInt(1));
            }
        } catch (SQLException e) { LOG.warning("[SaleproCidadeResolver] cidades: " + e.getMessage()); }
        finally { close(rs); close(st); }

        LOG.info("[SaleproCidadeResolver] estados=" + estByUf.size() + " cidades=" + cidByKey.size());
    }

    /** Retorna {id_cidade, id_estado}; defaults se município+UF não casarem. */
    public int[] resolver(String municipio, String uf, int cidDef, int estDef) {
        if (uf == null || municipio == null) return new int[]{ cidDef, estDef };
        String[] est = estByUf.get(uf.trim().toUpperCase());
        if (est == null || est[1] == null) return new int[]{ cidDef, estDef };
        Integer cid = cidByKey.get(est[1].trim() + "|" + municipio.trim().toUpperCase());
        if (cid == null) return new int[]{ cidDef, estDef };
        return new int[]{ cid, Integer.parseInt(est[0]) };
    }

    private static void close(Statement s) { if (s != null) try { s.close(); } catch (SQLException e) {} }
    private static void close(ResultSet r) { if (r != null) try { r.close(); } catch (SQLException e) {} }
}

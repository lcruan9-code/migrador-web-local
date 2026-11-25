package br.com.lcsistemas.syspdv.erpretaguarda.step;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Cidade do ERP RETAGUARDA (nome digitado + UF) &rarr; {@code id_cidade}/{@code id_estado} do LC.
 *
 * <p>É a ponte que o script do setor faz com
 * {@code inner join lc_sistemas.cidades c on c.nome = f.municipio}, aqui em memória — e com a
 * mesma rede de segurança que ele usava: o script criava a coluna com
 * {@code DEFAULT 238}/{@code DEFAULT 14} (a cidade do cliente daquela vez), para quem o JOIN não
 * achasse. Aqui o default vem da tela, não chumbado no código.
 *
 * <p>Ordem: IBGE (quando a origem tiver) &rarr; nome+UF &rarr; nome sem homônimo &rarr; padrão da
 * tela. Nome ambíguo sem UF cai no padrão: chutar o estado errado é pior.
 */
final class ErpRetCidades {

    private static final Logger LOG = Logger.getLogger(ErpRetCidades.class.getName());

    private final Map<Integer, int[]> porIbge = new HashMap<Integer, int[]>();
    private final Map<String, int[]> porUfNome = new HashMap<String, int[]>();
    private final Map<String, int[]> porNome = new HashMap<String, int[]>();
    private final int cidadeDefault, estadoDefault;

    private ErpRetCidades(int cidadeDefault, int estadoDefault) {
        this.cidadeDefault = cidadeDefault;
        this.estadoDefault = estadoDefault;
    }

    static ErpRetCidades carregar(Connection my, int cidadeDefault, int estadoDefault) {
        ErpRetCidades r = new ErpRetCidades(cidadeDefault, estadoDefault);
        Map<String, Integer> idufToEstado = new HashMap<String, Integer>();
        Map<Integer, String> ufPorEstado = new HashMap<Integer, String>();
        Map<String, Integer> repetidos = new HashMap<String, Integer>();

        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, iduf, uf FROM lc_sistemas.estados");
            while (rs.next()) {
                Integer id = Integer.valueOf(rs.getInt(1));
                String uf = rs.getString(3);
                idufToEstado.put(rs.getString(2), id);
                ufPorEstado.put(id, uf == null ? "" : uf.trim().toUpperCase());
            }
        } catch (Exception e) {
            LOG.warning("[ErpRetCidades] lendo estados: " + e.getMessage());
        } finally {
            if (rs != null) try { rs.close(); } catch (Exception ignored) { }
            if (st != null) try { st.close(); } catch (Exception ignored) { }
        }

        st = null; rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, codigocidade, iduf, UPPER(nome) FROM lc_sistemas.cidades");
            while (rs.next()) {
                int idCidade = rs.getInt(1);
                int ibge = rs.getInt(2);
                Integer idEstado = idufToEstado.get(rs.getString(3));
                String nome = rs.getString(4) == null ? "" : rs.getString(4).trim();
                if (idCidade <= 0 || idEstado == null) continue;
                int[] par = new int[]{ idCidade, idEstado.intValue() };
                if (ibge > 0) r.porIbge.put(Integer.valueOf(ibge), par);
                if (nome.isEmpty()) continue;
                String uf = ufPorEstado.get(idEstado);
                if (uf != null && !uf.isEmpty()) r.porUfNome.put(uf + "|" + nome, par);
                Integer n = repetidos.get(nome);
                repetidos.put(nome, Integer.valueOf(n == null ? 1 : n.intValue() + 1));
                r.porNome.put(nome, par);
            }
        } catch (Exception e) {
            LOG.warning("[ErpRetCidades] lendo cidades: " + e.getMessage());
        } finally {
            if (rs != null) try { rs.close(); } catch (Exception ignored) { }
            if (st != null) try { st.close(); } catch (Exception ignored) { }
        }

        for (Map.Entry<String, Integer> e : repetidos.entrySet()) {
            if (e.getValue().intValue() > 1) r.porNome.remove(e.getKey());
        }
        LOG.info("[ErpRetCidades] " + r.porIbge.size() + " por IBGE, " + r.porUfNome.size()
            + " por UF+nome, " + r.porNome.size() + " nome(s) sem homonimo.");
        return r;
    }

    int[] resolve(int ibge, String nome, String uf) {
        if (ibge > 0) {
            int[] p = porIbge.get(Integer.valueOf(ibge));
            if (p != null) return p;
        }
        String n = nome == null ? "" : nome.trim().toUpperCase();
        if (!n.isEmpty()) {
            String u = uf == null ? "" : uf.trim().toUpperCase();
            if (u.length() == 2) {
                int[] p = porUfNome.get(u + "|" + n);
                if (p != null) return p;
            }
            int[] p = porNome.get(n);
            if (p != null) return p;
        }
        return new int[]{ cidadeDefault, estadoDefault };
    }

    /** O padrão da tela, para o step logar quantos caíram nele. */
    boolean ehPadrao(int[] par) {
        return par != null && par.length == 2 && par[0] == cidadeDefault && par[1] == estadoDefault;
    }
}

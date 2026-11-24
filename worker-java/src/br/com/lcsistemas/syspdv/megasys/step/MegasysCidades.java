package br.com.lcsistemas.syspdv.megasys.step;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Cidade do MEGASYS &rarr; {@code id_cidade}/{@code id_estado} do LC, por <b>dois caminhos</b>.
 *
 * <p>A origem guarda o <b>código IBGE</b> ({@code CLIENTES.CLI_CIDADE_COD} &rarr;
 * {@code CIDADE.CID_CODIGO}, 7 dígitos) <i>e</i> o nome da cidade em texto
 * ({@code CLI_CIDADE} + {@code CLI_UF}). Os dois são necessários, porque a base vem pela metade:
 * medido em 24/11/2026 na base DROGA MELO, <b>479 dos 577 clientes têm {@code CLI_CIDADE_COD} = 0</b>
 * (entre os 177 com título a receber em aberto, 131 estão sem código), e no
 * {@code FORNECEDOR.FOR_CIDADE_COD} o código é <b>0 nos 86</b> fornecedores — mas o nome da
 * cidade está preenchido. Só pelo IBGE, quase todo mundo cairia no padrão do portal.
 *
 * <p>Ordem de tentativa: IBGE &rarr; nome+UF &rarr; nome sem homônimo &rarr; padrão da tela.
 * Nome ambíguo sem UF cai no padrão: chutar o estado errado é pior.
 */
final class MegasysCidades {

    private static final Logger LOG = Logger.getLogger(MegasysCidades.class.getName());

    private final Map<Integer, int[]> porIbge = new HashMap<Integer, int[]>();
    private final Map<String, int[]> porUfNome = new HashMap<String, int[]>();
    private final Map<String, int[]> porNome = new HashMap<String, int[]>();
    private final int cidadeDefault, estadoDefault;

    private MegasysCidades(int cidadeDefault, int estadoDefault) {
        this.cidadeDefault = cidadeDefault;
        this.estadoDefault = estadoDefault;
    }

    static MegasysCidades carregar(Connection my, int cidadeDefault, int estadoDefault) {
        MegasysCidades r = new MegasysCidades(cidadeDefault, estadoDefault);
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
            LOG.warning("[MegasysCidades] lendo estados: " + e.getMessage());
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
            LOG.warning("[MegasysCidades] lendo cidades: " + e.getMessage());
        } finally {
            if (rs != null) try { rs.close(); } catch (Exception ignored) { }
            if (st != null) try { st.close(); } catch (Exception ignored) { }
        }

        for (Map.Entry<String, Integer> e : repetidos.entrySet()) {
            if (e.getValue().intValue() > 1) r.porNome.remove(e.getKey());
        }
        LOG.info("[MegasysCidades] " + r.porIbge.size() + " por IBGE, " + r.porUfNome.size()
            + " por UF+nome, " + r.porNome.size() + " nome(s) sem homonimo.");
        return r;
    }

    /**
     * @param ibge  código IBGE da origem (0 quando a origem não tem)
     * @param nome  nome da cidade em texto
     * @param uf    sigla do estado; o MEGASYS às vezes grava o nome por extenso no fornecedor,
     *              e aí só o nome da cidade decide
     */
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
}

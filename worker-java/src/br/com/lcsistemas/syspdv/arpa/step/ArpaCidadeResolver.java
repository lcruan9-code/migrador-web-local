package br.com.lcsistemas.syspdv.arpa.step;

import br.com.lcsistemas.syspdv.step.*;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Resolve id_cidade/id_estado do destino a partir do CEP — específico ARPA.
 *
 * <p>Cadeia (espelha o UPDATE por CEP do script):
 * <pre>
 *   cliente.cep → arpa.cidades.codigo_cidade → lc_sistemas.cidades.codigocidade
 *               → (id_cidade, iduf) → lc_sistemas.estados.id
 * </pre>
 *
 * <p>Carrega os dois mapas uma única vez (origem Postgres + destino) e resolve
 * em memória. Cai nos defaults da config quando o CEP não casa.
 */
public final class ArpaCidadeResolver {

    private static final Logger LOG = Logger.getLogger(ArpaCidadeResolver.class.getName());

    /** CEP (só dígitos) → codigo_cidade (IBGE) — vindo de public.cidades (Postgres). */
    private final Map<String, Integer> cepToCodigo = new HashMap<>();
    /** codigocidade (IBGE) → [id_cidade, id_estado] — vindo de lc_sistemas. */
    private final Map<Integer, int[]> codigoToCidEst = new HashMap<>();

    private final int cidadeDefault;
    private final int estadoDefault;

    private ArpaCidadeResolver(int cidadeDefault, int estadoDefault) {
        this.cidadeDefault = cidadeDefault;
        this.estadoDefault = estadoDefault;
    }

    /** Carrega os mapas a partir das duas conexões. Nunca lança — degrada para defaults. */
    public static ArpaCidadeResolver carregar(Connection pg, Connection my,
                                              int cidadeDefault, int estadoDefault) {
        ArpaCidadeResolver r = new ArpaCidadeResolver(cidadeDefault, estadoDefault);

        // lc_sistemas: codigocidade → [id_cidade, id_estado]
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery(
                "SELECT c.id, c.codigocidade, e.id " +
                "FROM lc_sistemas.cidades c " +
                "INNER JOIN lc_sistemas.estados e ON e.iduf = c.iduf");
            while (rs.next()) {
                int idCidade = rs.getInt(1);
                int cod      = rs.getInt(2);
                int idEstado = rs.getInt(3);
                if (cod > 0) r.codigoToCidEst.put(cod, new int[]{ idCidade, idEstado });
            }
        } catch (Exception e) {
            LOG.warning("[ArpaCidadeResolver] erro lc cidades: " + e.getMessage());
        } finally { fechar(rs); fechar(st); }

        // Postgres public.cidades: cep → codigo_cidade
        st = null; rs = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery("SELECT cep, codigo_cidade FROM cidades WHERE cep IS NOT NULL");
            while (rs.next()) {
                String cep = soDigitos(rs.getString(1));
                int cod    = rs.getInt(2);
                if (!cep.isEmpty() && cod > 0) r.cepToCodigo.put(cep, cod);
            }
        } catch (Exception e) {
            LOG.warning("[ArpaCidadeResolver] erro arpa cidades: " + e.getMessage());
        } finally { fechar(rs); fechar(st); }

        LOG.info("[ArpaCidadeResolver] cepToCodigo=" + r.cepToCodigo.size()
            + " codigoToCidEst=" + r.codigoToCidEst.size());
        return r;
    }

    /** Retorna [id_cidade, id_estado] para o CEP; defaults se não casar. */
    public int[] resolve(String cep) {
        String c = soDigitos(cep);
        if (!c.isEmpty()) {
            Integer cod = cepToCodigo.get(c);
            if (cod != null) {
                int[] ce = codigoToCidEst.get(cod);
                if (ce != null) return ce;
            }
        }
        return new int[]{ cidadeDefault, estadoDefault };
    }

    private static String soDigitos(String s) {
        return s == null ? "" : s.replaceAll("[^0-9]", "");
    }

    private static void fechar(AutoCloseable c) {
        if (c != null) try { c.close(); } catch (Exception ignored) {}
    }
}

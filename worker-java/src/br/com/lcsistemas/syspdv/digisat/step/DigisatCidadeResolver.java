package br.com.lcsistemas.syspdv.digisat.step;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Resolve id_cidade/id_estado do destino a partir do código IBGE do município —
 * específico DIGISAT.
 *
 * <p>Na origem DIGISAT a pessoa já traz o IBGE em
 * {@code carteira_endereco_principal_municipio_codigo_ibge}, então a resolução é
 * direta (sem tabela de CEP intermediária como no ARPA):
 * <pre>
 *   pessoas.…_codigo_ibge → lc_sistemas.cidades.codigocidade
 *                         → (id_cidade, iduf) → lc_sistemas.estados.id
 * </pre>
 *
 * <p>Carrega o mapa uma única vez (somente do destino) e resolve em memória.
 * Cai nos defaults da config quando o IBGE não casa.
 */
public final class DigisatCidadeResolver {

    private static final Logger LOG = Logger.getLogger(DigisatCidadeResolver.class.getName());

    /** codigocidade (IBGE) → [id_cidade, id_estado] — vindo de lc_sistemas. */
    private final Map<Integer, int[]> codigoToCidEst = new HashMap<>();

    private final int cidadeDefault;
    private final int estadoDefault;

    private DigisatCidadeResolver(int cidadeDefault, int estadoDefault) {
        this.cidadeDefault = cidadeDefault;
        this.estadoDefault = estadoDefault;
    }

    /** Carrega o mapa a partir do destino. Nunca lança — degrada para defaults. */
    public static DigisatCidadeResolver carregar(Connection my, int cidadeDefault, int estadoDefault) {
        DigisatCidadeResolver r = new DigisatCidadeResolver(cidadeDefault, estadoDefault);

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
            LOG.warning("[DigisatCidadeResolver] erro lc cidades: " + e.getMessage());
        } finally { fechar(rs); fechar(st); }

        LOG.info("[DigisatCidadeResolver] codigoToCidEst=" + r.codigoToCidEst.size());
        return r;
    }

    /** Retorna [id_cidade, id_estado] para o IBGE; defaults se não casar. */
    public int[] resolve(int ibge) {
        if (ibge > 0) {
            int[] ce = codigoToCidEst.get(ibge);
            if (ce != null) return ce;
        }
        return new int[]{ cidadeDefault, estadoDefault };
    }

    private static void fechar(AutoCloseable c) {
        if (c != null) try { c.close(); } catch (Exception ignored) {}
    }
}

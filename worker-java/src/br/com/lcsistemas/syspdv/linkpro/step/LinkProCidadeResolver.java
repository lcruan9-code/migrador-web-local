package br.com.lcsistemas.syspdv.linkpro.step;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Resolve id_cidade/id_estado do destino a partir do id_cidade da origem LINK PRO
 * (espelha o UPDATE por código IBGE do script).
 *
 * <p>Cadeia:
 * <pre>
 *   fornecedor/cliente.id_cidade → link_pro.cidade.cod_cidade (IBGE)
 *                                → lc_sistemas.cidades.codigocidade
 *                                → (id_cidade, iduf) → lc_sistemas.estados.id
 * </pre>
 *
 * <p>Carrega os dois mapas uma única vez (origem Postgres + destino) e resolve
 * em memória. Cai nos defaults da config quando o id_cidade não casa. Nunca lança.
 */
public final class LinkProCidadeResolver {

    private static final Logger LOG = Logger.getLogger(LinkProCidadeResolver.class.getName());

    /** id_cidade (origem LINK PRO) → cod_cidade (IBGE) — vindo de public.cidade (Postgres). */
    private final Map<Integer, Integer> idCidadeToCodigo = new HashMap<>();
    /** codigocidade (IBGE) → [id_cidade, id_estado] — vindo de lc_sistemas. */
    private final Map<Integer, int[]> codigoToCidEst = new HashMap<>();

    private final int cidadeDefault;
    private final int estadoDefault;

    private LinkProCidadeResolver(int cidadeDefault, int estadoDefault) {
        this.cidadeDefault = cidadeDefault;
        this.estadoDefault = estadoDefault;
    }

    /** Carrega os mapas a partir das duas conexões. Nunca lança — degrada para defaults. */
    public static LinkProCidadeResolver carregar(Connection pg, Connection my,
                                                 int cidadeDefault, int estadoDefault) {
        LinkProCidadeResolver r = new LinkProCidadeResolver(cidadeDefault, estadoDefault);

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
            LOG.warning("[LinkProCidadeResolver] erro lc cidades: " + e.getMessage());
        } finally { fechar(rs); fechar(st); }

        // Postgres public.cidade: id_cidade → cod_cidade (IBGE)
        st = null; rs = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery("SELECT id_cidade, cod_cidade FROM cidade WHERE cod_cidade IS NOT NULL");
            while (rs.next()) {
                int idCidade = rs.getInt(1);
                int cod      = soDigitosInt(rs.getString(2));
                if (idCidade > 0 && cod > 0) r.idCidadeToCodigo.put(idCidade, cod);
            }
        } catch (Exception e) {
            LOG.warning("[LinkProCidadeResolver] erro link_pro cidade: " + e.getMessage());
        } finally { fechar(rs); fechar(st); }

        LOG.info("[LinkProCidadeResolver] idCidadeToCodigo=" + r.idCidadeToCodigo.size()
            + " codigoToCidEst=" + r.codigoToCidEst.size());
        return r;
    }

    /** Retorna [id_cidade, id_estado] para o id_cidade da origem; defaults se não casar. */
    public int[] resolve(int idCidadeOrigem) {
        if (idCidadeOrigem > 0) {
            Integer cod = idCidadeToCodigo.get(idCidadeOrigem);
            if (cod != null) {
                int[] ce = codigoToCidEst.get(cod);
                if (ce != null) return ce;
            }
        }
        return new int[]{ cidadeDefault, estadoDefault };
    }

    private static int soDigitosInt(String s) {
        if (s == null) return 0;
        String d = s.replaceAll("[^0-9]", "");
        if (d.isEmpty()) return 0;
        try { return Integer.parseInt(d); } catch (NumberFormatException e) { return 0; }
    }

    private static void fechar(AutoCloseable c) {
        if (c != null) try { c.close(); } catch (Exception ignored) {}
    }
}

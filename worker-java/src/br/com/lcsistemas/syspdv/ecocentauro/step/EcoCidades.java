package br.com.lcsistemas.syspdv.ecocentauro.step;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Logger;

/**
 * {@code TGERCIDADE.CODIGO → CODIGOIBGE} — a ponte que o script usa para achar a cidade do LC.
 *
 * <p>Cliente e fornecedor guardam o código INTERNO da cidade; o LC casa por IBGE. O script faz
 * {@code inner join tgercidade cc on c.cidade = cc.codigo inner join cidades ci on
 * cc.codigoibge = ci.codigocidade}; aqui a primeira metade vira este mapa em memória.
 */
final class EcoCidades {

    private static final Logger LOG = Logger.getLogger(EcoCidades.class.getName());

    private EcoCidades() { }

    static Map<String, Integer> carregar(Connection fb) {
        Map<String, Integer> mapa = new HashMap<String, Integer>();
        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT CODIGO, CODIGOIBGE FROM TGERCIDADE");
            while (rs.next()) {
                String codigo = EcoUtil.txt(rs.getString(1));
                String ibge   = EcoUtil.txt(rs.getString(2)).replaceAll("[^0-9]", "");
                if (codigo.isEmpty() || ibge.isEmpty()) continue;
                try { mapa.put(codigo, Integer.valueOf(Integer.parseInt(ibge))); }
                catch (NumberFormatException ignored) { /* IBGE fora do formato: sem ponte */ }
            }
        } catch (SQLException e) {
            LOG.warning("[EcoCidades] TGERCIDADE: " + e.getMessage());
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException ignored) { }
            if (st != null) try { st.close(); } catch (SQLException ignored) { }
        }
        LOG.info("[EcoCidades] " + mapa.size() + " cidade(s) com IBGE.");
        return mapa;
    }
}

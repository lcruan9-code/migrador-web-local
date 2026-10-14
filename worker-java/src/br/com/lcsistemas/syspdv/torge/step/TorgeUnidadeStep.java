package br.com.lcsistemas.syspdv.torge.step;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * TORGE ({@code PRODUTO.UNIDADE}) &rarr; {@code lc_sistemas.unidade}.
 *
 * <p>No banco de referência são seis: UN (7.321), KG (258), BANDEJ (11), CX (6), ND (4) e
 * PC (2). As que o LC já traz de fábrica não entram de novo.
 */
public class TorgeUnidadeStep extends TorgeLookupStep {

    /** Unidades que o LC já traz na instalação. */
    private static final int UNIDADE_FIXAS = 36;

    @Override public String getNome() { return "UnidadeStep"; }

    @Override String tabelaDestino() { return "unidade"; }
    @Override int registrosFixos()   { return UNIDADE_FIXAS; }
    @Override String chaveMapa()     { return TorgeUtil.MAPA_UNIDADE; }
    @Override String colunaOrigem()  { return "UNIDADE"; }
    @Override String colunas() {
        return "descricao, nome, fator_conversao, datahora_alteracao, ativo";
    }
    @Override String valores() { return "?, '', 1.000, NOW(), 1"; }

    @Override
    String normalizar(String bruto) {
        return bruto == null ? "" : bruto.trim().toUpperCase();
    }

    @Override
    Object[] parametros(String valor) {
        return new Object[]{ fit(valor, 10) };
    }

    @Override
    Map<String, Integer> daFabrica(Connection my) {
        Map<String, Integer> m = new LinkedHashMap<String, Integer>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, descricao FROM lc_sistemas.unidade");
            while (rs.next()) {
                String d = rs.getString(2);
                if (d != null && !d.trim().isEmpty()) {
                    m.put(d.trim().toUpperCase(), Integer.valueOf(rs.getInt(1)));
                }
            }
        } catch (SQLException e) {
            LOG.warning("[TorgeUnidadeStep] unidade do LC indisponivel: " + e.getMessage());
        } finally { close(rs); close(st); }
        return m;
    }
}

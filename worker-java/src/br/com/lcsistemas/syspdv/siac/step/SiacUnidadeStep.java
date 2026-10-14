package br.com.lcsistemas.syspdv.siac.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * SIAC ({@code SACMERC.UNIDADE}) &rarr; {@code lc_sistemas.unidade}.
 *
 * <p>Não existe cadastro de unidade no SIAC: a unidade é texto dentro do produto. Entram as
 * distintas que o LC ainda não tem de fábrica — no banco de referência é só {@code UN}, nos
 * 1.532 produtos, e o LC já traz, então nada é inserido e o produto liga na de fábrica.
 */
public class SiacUnidadeStep extends SiacCadastroStep {

    /** Unidades que o LC já traz na instalação. */
    private static final int UNIDADE_FIXAS = 36;
    /** Onde o mapa das unidades de fábrica fica, para o produto achar ligação. */
    static final String CHAVE_FABRICA = "mapaUnidadeSiacFabrica";

    @Override public String getNome() { return "UnidadeStep"; }

    @Override String tabelaDestino() { return "unidade"; }
    @Override int registrosFixos()   { return UNIDADE_FIXAS; }
    @Override String chaveMapa()     { return SiacUtil.MAPA_UNIDADE; }
    @Override String colunas() {
        return "descricao, nome, fator_conversao, datahora_alteracao, ativo";
    }
    @Override String valores() { return "?, '', 1.000, NOW(), 1"; }

    @Override
    Map<String, Object[]> coletar(MigracaoContext ctx) {
        Map<String, Integer> jaExiste = daFabrica(ctx.getDestinoConn());
        ctx.put(CHAVE_FABRICA, jaExiste);

        Map<String, Object[]> itens = new LinkedHashMap<String, Object[]>();
        for (Map<String, Object> r : produtos(ctx)) {
            String u = SiacUtil.upper(r, "UNIDADE");
            if (u.isEmpty() || jaExiste.containsKey(u) || itens.containsKey(u)) continue;
            itens.put(u, new Object[]{ fit(u, 10) });
        }
        return itens;
    }

    /**
     * As unidades que o LC já traz.
     *
     * <p>Precisam entrar no mapa do produto: a unidade do SIAC quase sempre é uma delas, e sem
     * isso o produto ficaria sem ligação mesmo com a unidade existindo no destino.
     */
    private Map<String, Integer> daFabrica(Connection my) {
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
            LOG.warning("[SiacUnidadeStep] unidade do LC indisponivel: " + e.getMessage());
        } finally { close(rs); close(st); }
        return m;
    }
}

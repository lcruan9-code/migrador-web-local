package br.com.lcsistemas.syspdv.shoficina.step;


import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;

/**
 * SHOFICINA ({@code ITENS.UNIDADE}) &rarr; {@code lc_sistemas.unidade}.
 *
 * <p>Distribuição medida nos 193 itens: {@code CX} 87, {@code UN} 34, {@code FD} 25,
 * {@code KG} 18, {@code PT} 16, {@code PC} 4, {@code DZ} 3, {@code CX6} 2, {@code UN1} 2,
 * {@code CT} 1 e {@code un} 1 — <b>11 siglas, nenhuma vazia</b>.
 *
 * <p><b>O {@code un} minúsculo é o mesmo que {@code UN}.</b> A chave do mapa é maiúscula,
 * então o item que escreveu em caixa baixa aponta para a unidade que já existe, em vez de
 * criar uma segunda "un" no cadastro do cliente.
 *
 * <p><b>{@code CX6} e {@code UN1} não são normalizados.</b> Têm cara de erro de digitação de
 * CX e UN, mas "ter cara de" não é medida: podem ser caixa com 6 e unidade de 1. São 4 itens
 * no total; corrigi-los seria inventar dado. Mesma decisão das 24 siglas do SUPERNET — se o
 * operador confirmar que é engano, normaliza depois, no LC.
 *
 * <p>Só entra o que o LC ainda não tem: as <b>36</b> unidades de fábrica ficam como estão e
 * o produto aponta para elas (contrato §2).
 */
public class ShoficinaUnidadeStep extends ShoficinaLookupStep {

    static final String CHAVE_MAPA = "mapaUnidadeShoficina";
    /** Unidades que o LC já traz na instalação — a exceção que mais engana (contrato §2). */
    private static final int UNIDADE_FIXAS = 36;

    @Override public String getNome()        { return "UnidadeStep"; }
    @Override protected String tabela()      { return "unidade"; }
    @Override protected int    fixos()       { return UNIDADE_FIXAS; }
    @Override protected String coluna()      { return "unidade"; }
    @Override protected String chaveMapa()   { return CHAVE_MAPA; }
    @Override protected int    tamanhoNome() { return 10; }

    @Override protected String insert() {
        return "INSERT INTO lc_sistemas.unidade(descricao, nome, fator_conversao, "
             + "datahora_alteracao, ativo) VALUES (?, '', 1.000, NOW(), 1)";
    }

    /** As unidades que o LC já tem — o produto aponta para elas em vez de duplicar. */
    @Override
    protected Map<String, Integer> jaExistentes(Connection my) {
        Map<String, Integer> mapa = new HashMap<String, Integer>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, descricao FROM lc_sistemas.unidade");
            while (rs.next()) {
                String d = rs.getString(2);
                if (d == null) continue;
                String chave = d.trim().toUpperCase();
                if (!chave.isEmpty() && !mapa.containsKey(chave)) {
                    mapa.put(chave, Integer.valueOf(rs.getInt(1)));
                }
            }
        } catch (SQLException e) {
            LOG.warning("[ShoficinaUnidadeStep] lendo unidade: " + e.getMessage());
        } finally { close(rs); close(st); }
        return mapa;
    }
}

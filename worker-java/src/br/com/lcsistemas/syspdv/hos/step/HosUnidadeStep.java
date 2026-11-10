package br.com.lcsistemas.syspdv.hos.step;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;

/**
 * HOS ({@code PRODUTOS.UNIDADE}) &rarr; {@code lc_sistemas.unidade}.
 *
 * <p>Só entra o que o LC ainda não tem: as <b>36</b> unidades de fábrica ficam como estão e
 * o produto aponta para elas (contrato §2). É a exceção que mais engana — duplicar "UN" aqui
 * deixa o cadastro do cliente com duas unidades iguais para sempre.
 *
 * <p>A sigla vai para o destino <b>como a origem escreveu</b>, sem passar para maiúsculas: a
 * coluna {@code descricao} é a sigla que o operador vê na tela. O que é normalizado é só a
 * chave do mapa, para que "un" e "UN" apontem para a mesma unidade.
 */
public class HosUnidadeStep extends HosLookupStep {

    static final String CHAVE_MAPA = "mapaUnidadeHos";
    /** Unidades que o LC já traz na instalação (contrato §2). */
    private static final int UNIDADE_FIXAS = 36;

    @Override public String getNome()        { return "UnidadeStep"; }
    @Override protected String tabela()      { return "unidade"; }
    @Override protected int    fixos()       { return UNIDADE_FIXAS; }
    @Override protected String coluna()      { return "UNIDADE"; }
    @Override protected String chaveMapa()   { return CHAVE_MAPA; }
    @Override protected int    tamanhoNome() { return 10; }
    @Override protected boolean gravaEmMaiusculas() { return false; }

    @Override
    protected String insert() {
        return "INSERT INTO lc_sistemas.unidade(descricao, nome, fator_conversao, "
             + "datahora_alteracao, ativo) VALUES (?, '', 1.000, NOW(), '1')";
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
                String chave = HosUtil.normalizar(rs.getString(2));
                if (!chave.isEmpty() && !mapa.containsKey(chave)) {
                    mapa.put(chave, Integer.valueOf(rs.getInt(1)));
                }
            }
        } catch (SQLException e) {
            LOG.warning("[HosUnidadeStep] lendo unidade: " + e.getMessage());
        } finally { close(rs); close(st); }
        return mapa;
    }
}

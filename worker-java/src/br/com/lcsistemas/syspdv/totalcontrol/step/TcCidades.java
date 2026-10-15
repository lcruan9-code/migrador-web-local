package br.com.lcsistemas.syspdv.totalcontrol.step;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;

/**
 * Cidade e estado do TOTAL CONTROL, que guarda <b>nome da cidade e sigla da UF</b> — não código IBGE.
 *
 * <p>É o mesmo casamento do script manual ({@code join cidades c on c.nome = f.cidade} com
 * {@code join estados e on e.uf = f.estado}), com a UF entrando no desempate: COROATÁ existe
 * no MA e o nome sozinho poderia cair noutro estado.
 *
 * <p>O acento costuma faltar na origem — o operador digitou "COROATA" e a tabela do LC tem
 * "COROATÁ" —, então a comparação é feita <b>sem acento e sem caixa</b>.
 *
 * <p><b>Quem não casa vai para o padrão escolhido no portal, nunca desaparece.</b>
 */
final class TcCidades {

    private final Map<String, int[]> porNomeUf = new HashMap<String, int[]>();
    private final Map<String, int[]> porNome   = new HashMap<String, int[]>();
    private final int cidadeDefault;
    private final int estadoDefault;

    private TcCidades(int cidadeDefault, int estadoDefault) {
        this.cidadeDefault = cidadeDefault;
        this.estadoDefault = estadoDefault;
    }

    static TcCidades carregar(Connection my, int cidadeDefault, int estadoDefault) {
        TcCidades c = new TcCidades(cidadeDefault, estadoDefault);
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery(
                "SELECT c.nome, c.id, e.id, e.uf FROM lc_sistemas.cidades c "
                + "INNER JOIN lc_sistemas.estados e ON e.iduf = c.iduf");
            while (rs.next()) {
                String nome = normalizar(rs.getString(1));
                String uf = rs.getString(4);
                if (nome.isEmpty()) continue;
                int[] par = new int[]{ rs.getInt(2), rs.getInt(3) };
                if (uf != null && !uf.trim().isEmpty()) {
                    String chave = nome + "|" + uf.trim().toUpperCase();
                    if (!c.porNomeUf.containsKey(chave)) c.porNomeUf.put(chave, par);
                }
                if (!c.porNome.containsKey(nome)) c.porNome.put(nome, par);
            }
        } catch (SQLException e) {
            // Sem a tabela de cidades tudo cai no padrão — melhor que derrubar a migração.
            return c;
        } finally {
            try { if (rs != null) rs.close(); } catch (SQLException e) { /* fim */ }
            try { if (st != null) st.close(); } catch (SQLException e) { /* fim */ }
        }
        return c;
    }

    /** @return {@code {idCidade, idEstado}} — o padrão do portal quando o nome não casa */
    int[] resolver(String cidade, String uf) {
        String nome = normalizar(cidade);
        if (!nome.isEmpty()) {
            if (uf != null && !uf.trim().isEmpty()) {
                int[] par = porNomeUf.get(nome + "|" + uf.trim().toUpperCase());
                if (par != null) return par;
            }
            int[] par = porNome.get(nome);
            if (par != null) return par;
        }
        return new int[]{ cidadeDefault, estadoDefault };
    }

    /** Sem acento, sem caixa e sem espaço repetido — o lado da origem é digitado à mão. */
    static String normalizar(String v) {
        if (v == null) return "";
        String s = java.text.Normalizer.normalize(v.trim(), java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
        return s.replaceAll("\\s+", " ").toUpperCase();
    }
}

package br.com.lcsistemas.syspdv.raiol.step;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;

/**
 * Cidade e estado do RAIOL SISTEMAS.
 *
 * <p>A {@code PESSOA} guarda as duas formas: {@code CODMUN} (IBGE) e {@code MUNICIPIO} +
 * {@code UF} em texto. O script do setor casa só pelo texto ({@code inner join cidades c on
 * c.nome = f.municipio}); aqui o <b>IBGE vem primeiro</b>, porque é exato, e o nome fica de
 * reserva para quem não tiver o código.
 *
 * <p>O acento costuma faltar na origem, então a comparação por nome é feita <b>sem acento e
 * sem caixa</b>. Quem não casa de jeito nenhum vai para o padrão escolhido no portal, nunca
 * desaparece.
 */
final class RsCidades {

    private final Map<Integer, int[]> porIbge  = new HashMap<Integer, int[]>();
    private final Map<String, int[]> porNomeUf = new HashMap<String, int[]>();
    private final Map<String, int[]> porNome   = new HashMap<String, int[]>();
    private final int cidadeDefault;
    private final int estadoDefault;

    private RsCidades(int cidadeDefault, int estadoDefault) {
        this.cidadeDefault = cidadeDefault;
        this.estadoDefault = estadoDefault;
    }

    static RsCidades carregar(Connection my, int cidadeDefault, int estadoDefault) {
        RsCidades c = new RsCidades(cidadeDefault, estadoDefault);
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery(
                "SELECT c.nome, c.id, e.id, e.uf, c.codigocidade FROM lc_sistemas.cidades c "
                + "INNER JOIN lc_sistemas.estados e ON e.iduf = c.iduf");
            while (rs.next()) {
                String nome = normalizar(rs.getString(1));
                String uf = rs.getString(4);
                if (nome.isEmpty()) continue;
                int[] par = new int[]{ rs.getInt(2), rs.getInt(3) };
                int ibge = rs.getInt(5);
                if (ibge > 0 && !c.porIbge.containsKey(Integer.valueOf(ibge))) {
                    c.porIbge.put(Integer.valueOf(ibge), par);
                }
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

    /** @return {@code {idCidade, idEstado}} — o padrão do portal quando nada casa */
    int[] resolver(String ibgeBruto, String cidade, String uf) {
        String digitos = (ibgeBruto == null ? "" : ibgeBruto).replaceAll("[^0-9]", "");
        if (!digitos.isEmpty()) {
            try {
                int[] par = porIbge.get(Integer.valueOf(Integer.parseInt(digitos)));
                if (par != null) return par;
            } catch (NumberFormatException e) { /* cai no nome */ }
        }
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

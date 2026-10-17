package br.com.lcsistemas.syspdv.solucaomendes.step;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;

/**
 * Cidade e estado do SOLUÇÃO MENDES, que guarda o <b>código IBGE</b> em
 * {@code CLIENTES.MUNI_CODIGO}.
 *
 * <p>É o caminho mais seguro que existe: o IBGE não tem acento nem grafia alternativa. Na base
 * de referência 47 dos 48 cadastros têm o código, e todos casam com a tabela {@code MUNICIPIO}
 * da própria origem — 2304400 é Fortaleza, 2311264 é Quiterianópolis.
 *
 * <p>Ainda assim o nome entra como <b>reserva</b>: se o IBGE não casar com a
 * {@code lc_sistemas.cidades}, tenta-se o nome com a UF no desempate, sem acento e sem caixa.
 * Quem não casa de jeito nenhum vai para o padrão escolhido no portal, nunca desaparece.
 */
final class SmCidades {

    private final Map<Integer, int[]> porIbge   = new HashMap<Integer, int[]>();
    private final Map<String, int[]>  porNomeUf = new HashMap<String, int[]>();
    private final Map<String, int[]>  porNome   = new HashMap<String, int[]>();
    private final int cidadeDefault;
    private final int estadoDefault;

    private SmCidades(int cidadeDefault, int estadoDefault) {
        this.cidadeDefault = cidadeDefault;
        this.estadoDefault = estadoDefault;
    }

    static SmCidades carregar(Connection my, int cidadeDefault, int estadoDefault) {
        SmCidades c = new SmCidades(cidadeDefault, estadoDefault);
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery(
                "SELECT c.id, c.nome, c.codigocidade, e.id, e.uf FROM lc_sistemas.cidades c "
                + "INNER JOIN lc_sistemas.estados e ON e.iduf = c.iduf");
            while (rs.next()) {
                int[] par = new int[]{ rs.getInt(1), rs.getInt(4) };
                int ibge = soNumero(rs.getString(3));
                if (ibge > 0 && !c.porIbge.containsKey(Integer.valueOf(ibge))) {
                    c.porIbge.put(Integer.valueOf(ibge), par);
                }
                String nome = normalizar(rs.getString(2));
                if (nome.isEmpty()) continue;
                String uf = rs.getString(5);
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
    int[] resolver(int ibge, String cidade, String uf) {
        if (ibge > 0) {
            int[] par = porIbge.get(Integer.valueOf(ibge));
            if (par != null) return par;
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

    private static int soNumero(String v) {
        String s = (v == null ? "" : v).replaceAll("[^0-9]", "");
        if (s.isEmpty() || s.length() > 9) return 0;
        try { return Integer.parseInt(s); } catch (NumberFormatException e) { return 0; }
    }

    /** Sem acento, sem caixa e sem espaço repetido — o lado da origem é digitado à mão. */
    static String normalizar(String v) {
        if (v == null) return "";
        String s = java.text.Normalizer.normalize(v.trim(), java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
        return s.replaceAll("\\s+", " ").toUpperCase();
    }
}

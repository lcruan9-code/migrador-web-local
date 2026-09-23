package br.com.lcsistemas.syspdv.pontti.step;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Pedaços comuns dos steps do PONTTI e o resolvedor de cidade por NOME + UF.
 *
 * <p>O PONTTI guarda cidade e estado como texto ({@code Cidade}, {@code Estado}), e o script
 * casa {@code cidades.nome = f.cidade} com {@code estados.uf = f.estado}. Como origem e destino
 * são conexões diferentes, o de-para é carregado em memória a partir do destino.
 *
 * <p>O fallback do script é um par de ids fixos ({@code 1730/4}, Maceió/AL, colhido no banco
 * daquele cliente); aqui o fallback é a cidade/estado que o operador escolheu no portal.
 */
public final class PonttiUtil {

    private static final Logger LOG = Logger.getLogger(PonttiUtil.class.getName());

    private PonttiUtil() { }

    static String txt(String v) { return v == null ? "" : v.trim(); }

    /** Chave de comparação de texto: sem espaços nas pontas, em maiúscula. */
    static String chave(String v) { return txt(v).toUpperCase(); }

    /** Resolve id_cidade/id_estado pelo nome do município + UF, com fallback do portal. */
    public static final class Cidades {

        /** "UF" → id_estado */
        private final Map<String, Integer> estados = new HashMap<String, Integer>();
        /** "UF|NOME" → id_cidade */
        private final Map<String, Integer> cidades = new HashMap<String, Integer>();
        /** "UF" → iduf (a chave que liga cidade e estado no LC) */
        private final Map<String, String> idufPorUf = new HashMap<String, String>();

        public Cidades(Connection my) {
            Statement st = null; ResultSet rs = null;
            try {
                st = my.createStatement();
                rs = st.executeQuery("SELECT id, uf, iduf FROM lc_sistemas.estados");
                while (rs.next()) {
                    String uf = chave(rs.getString(2));
                    if (uf.isEmpty()) continue;
                    estados.put(uf, Integer.valueOf(rs.getInt(1)));
                    idufPorUf.put(uf, txt(rs.getString(3)));
                }
                fecha(rs);

                Map<String, String> ufPorIduf = new HashMap<String, String>();
                for (Map.Entry<String, String> e : idufPorUf.entrySet()) {
                    ufPorIduf.put(e.getValue(), e.getKey());
                }

                rs = st.executeQuery("SELECT id, nome, iduf FROM lc_sistemas.cidades");
                while (rs.next()) {
                    String uf = ufPorIduf.get(txt(rs.getString(3)));
                    String nome = chave(rs.getString(2));
                    if (uf == null || nome.isEmpty()) continue;
                    String k = uf + "|" + nome;
                    if (!cidades.containsKey(k)) cidades.put(k, Integer.valueOf(rs.getInt(1)));
                }
            } catch (SQLException e) {
                LOG.warning("[PonttiUtil] Erro carregando cidades/estados: " + e.getMessage());
            } finally { fecha(rs); fecha(st); }
            LOG.info("[PonttiUtil] cidades=" + cidades.size() + " estados=" + estados.size());
        }

        /** {@code {id_cidade, id_estado}} — cai no padrão do portal quando não casa. */
        public int[] resolver(String cidade, String uf, int cidadePadrao, int estadoPadrao) {
            String u = chave(uf);
            String n = chave(cidade);
            Integer idEstado = estados.get(u);
            Integer idCidade = idEstado == null ? null : cidades.get(u + "|" + n);
            return new int[]{
                idCidade != null ? idCidade.intValue() : cidadePadrao,
                idEstado != null ? idEstado.intValue() : estadoPadrao
            };
        }

        private static void fecha(Statement s)  { if (s  != null) try { s.close();  } catch (SQLException e) { } }
        private static void fecha(ResultSet rs) { if (rs != null) try { rs.close(); } catch (SQLException e) { } }
    }
}

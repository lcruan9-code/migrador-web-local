package br.com.lcsistemas.syspdv.suportewere.step;

import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.text.Normalizer;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * SUPORTEWERE → id_cidade / id_estado do LC, por <b>NOME + UF</b>.
 *
 * <p>Não usa o código IBGE da origem: em {@code cadcid00} ele não presta (1.982 códigos servem
 * 6.243 nomes diferentes; o IBGE de São Paulo capital aparece em 98 cidades). A cidade do
 * cliente e do fornecedor vem como texto ({@code cli00_cidade}/{@code for00_cid}) junto com a
 * UF, e é esse par que casa com {@code lc_sistemas.cidades.nome} + {@code estados.uf}.
 *
 * <p>Sem casamento, cai na cidade/estado padrão da tela. A UF entra no casamento: nome de
 * cidade igual em outro estado não resolve para o errado.
 *
 * <p>Os nomes são comparados sem caixa e sem acento. Isso é decisão desta classe, não do
 * brief: a tabela do LC é toda ASCII ("Sao Luis") e a origem pode trazer "SÃO LUÍS".
 *
 * <p>Isolada no pacote suportewere de propósito: não importa a classe equivalente de outro
 * sistema.
 */
final class SwCidadeResolver {

    /** DDD padrão do estado (MA = 98, DDD da capital). Usado quando a origem não traz DDD válido. */
    static final String DDD_PADRAO = "98";

    private final Map<String, int[]> porNomeEUf = new HashMap<>();
    private final int cidadeDefault;
    private final int estadoDefault;
    private int semCasamento;

    private SwCidadeResolver(int cidadeDefault, int estadoDefault) {
        this.cidadeDefault = cidadeDefault;
        this.estadoDefault = estadoDefault;
    }

    /** Carrega {@code nome+UF → [id_cidade, id_estado]} a partir das tabelas do destino. */
    static SwCidadeResolver carregar(Connection my, int cidadeDefault, int estadoDefault)
            throws MigracaoException {
        SwCidadeResolver r = new SwCidadeResolver(cidadeDefault, estadoDefault);
        Map<String, String> ufPorIduf = new HashMap<>();
        Map<String, Integer> idEstadoPorUf = new HashMap<>();
        Statement st = null;
        ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, iduf, uf FROM lc_sistemas.estados");
            while (rs.next()) {
                String iduf = rs.getString(2) == null ? "" : rs.getString(2).trim();
                String uf = normalizar(rs.getString(3));
                ufPorIduf.put(iduf, uf);
                idEstadoPorUf.put(uf, rs.getInt(1));
            }
            fechar(rs);
            fechar(st);

            st = my.createStatement();
            rs = st.executeQuery("SELECT id, nome, iduf FROM lc_sistemas.cidades");
            while (rs.next()) {
                String iduf = rs.getString(3) == null ? "" : rs.getString(3).trim();
                String uf = ufPorIduf.get(iduf);
                if (uf == null) continue;
                Integer idEstado = idEstadoPorUf.get(uf);
                if (idEstado == null) continue;
                r.porNomeEUf.putIfAbsent(chave(rs.getString(2), uf), new int[]{rs.getInt(1), idEstado});
            }
        } catch (SQLException e) {
            throw new MigracaoException("SwCidadeResolver",
                    "Erro carregando cidades/estados do destino: " + e.getMessage(), e);
        } finally {
            fechar(rs);
            fechar(st);
        }
        return r;
    }

    /** {@code [id_cidade, id_estado]} pelo nome e pela UF da origem; padrão da tela se não casar. */
    int[] resolve(String cidade, String uf) {
        int[] achado = porNomeEUf.get(chave(cidade, normalizar(uf)));
        if (achado != null) return achado;
        semCasamento++;
        return new int[]{cidadeDefault, estadoDefault};
    }

    /** Quantas chamadas caíram no padrão da tela. Vai para o log do step. */
    int getSemCasamento() { return semCasamento; }

    /** Tudo que casa com a tabela do LC: sem acento, sem caixa, espaço único. */
    static String normalizar(String v) {
        if (v == null) return "";
        String semAcento = Normalizer.normalize(v.trim(), Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return semAcento.replaceAll("\\s+", " ").toUpperCase(Locale.ROOT);
    }

    private static String chave(String cidade, String ufNormalizada) {
        return normalizar(cidade) + "|" + ufNormalizada;
    }

    private static void fechar(AutoCloseable c) {
        if (c != null) try { c.close(); } catch (Exception ignored) { /* best-effort */ }
    }
}

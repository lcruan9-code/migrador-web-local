package br.com.lcsistemas.syspdv.prosystem.step;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Resolve id_cidade/id_estado do destino a partir do NOME da cidade + UF, como usados
 * diretamente em {@code prosystem.empresa}/{@code prosystem.cliente} (colunas texto
 * {@code cidade} e {@code uf} — SCRIPT.txt linhas 78-93/358-374).
 *
 * <p>O .txt faz {@code inner join lc_sistemas.cidades c on c.nome = e.cidade inner join
 * lc_sistemas.estados ee on ee.uf = e.uf where c.iduf = ee.iduf} — como origem e destino
 * são conexões separadas, isso vira um mapa em memória lido do DESTINO (chave
 * NOME(upper,trim) + '|' + UF(upper,trim)).
 *
 * <p>Default = cidade/estado configurados no job (portal), nunca hardcode.
 */
public final class ProsystemCidadeResolver {

    private static final Logger LOG = Logger.getLogger(ProsystemCidadeResolver.class.getName());

    private final Map<String, int[]> porNomeUf = new HashMap<>();
    private final int cidadeDefault, estadoDefault;

    private ProsystemCidadeResolver(int cidadeDefault, int estadoDefault) {
        this.cidadeDefault = cidadeDefault;
        this.estadoDefault = estadoDefault;
    }

    public static ProsystemCidadeResolver carregar(Connection destino, int cidadeDefault, int estadoDefault) {
        ProsystemCidadeResolver r = new ProsystemCidadeResolver(cidadeDefault, estadoDefault);

        Map<Integer, String> ufPorIdEstado = new HashMap<>();
        Statement se = null; ResultSet re = null;
        try {
            se = destino.createStatement();
            re = se.executeQuery("SELECT id, uf FROM lc_sistemas.estados");
            while (re.next()) ufPorIdEstado.put(re.getInt(1), re.getString(2));
        } catch (Exception e) {
            LOG.warning("[ProsystemCidadeResolver] estados: " + e.getMessage());
        } finally { fechar(re); fechar(se); }

        // estados: iduf → id
        Map<String, Integer> idufParaEstado = new HashMap<>();
        Statement se2 = null; ResultSet re2 = null;
        try {
            se2 = destino.createStatement();
            re2 = se2.executeQuery("SELECT id, iduf FROM lc_sistemas.estados");
            while (re2.next()) idufParaEstado.put(re2.getString(2), re2.getInt(1));
        } catch (Exception e) {
            LOG.warning("[ProsystemCidadeResolver] estados iduf: " + e.getMessage());
        } finally { fechar(re2); fechar(se2); }

        Statement sc2 = null; ResultSet rc2 = null;
        try {
            sc2 = destino.createStatement();
            rc2 = sc2.executeQuery("SELECT id, nome, iduf FROM lc_sistemas.cidades");
            while (rc2.next()) {
                int idCidade = rc2.getInt(1);
                String nome  = rc2.getString(2);
                String iduf  = rc2.getString(3);
                if (nome == null || iduf == null) continue;
                Integer idEstado = idufParaEstado.get(iduf);
                if (idEstado == null) continue;
                String uf = ufPorIdEstado.get(idEstado);
                if (uf == null) continue;
                String chave = chave(nome, uf);
                r.porNomeUf.putIfAbsent(chave, new int[]{ idCidade, idEstado });
            }
        } catch (Exception e) {
            LOG.warning("[ProsystemCidadeResolver] cidades: " + e.getMessage());
        } finally { fechar(rc2); fechar(sc2); }

        LOG.info("[ProsystemCidadeResolver] cidades carregadas=" + r.porNomeUf.size());
        return r;
    }

    /** [id_cidade, id_estado]; defaults do portal se não casar. */
    public int[] resolve(String cidadeNome, String uf) {
        if (cidadeNome != null && uf != null) {
            int[] dest = porNomeUf.get(chave(cidadeNome, uf));
            if (dest != null) return dest;
        }
        return new int[]{ cidadeDefault, estadoDefault };
    }

    private static String chave(String nome, String uf) {
        return nome.trim().toUpperCase() + "|" + uf.trim().toUpperCase();
    }

    private static void fechar(AutoCloseable c) { if (c != null) try { c.close(); } catch (Exception ignored) {} }
}

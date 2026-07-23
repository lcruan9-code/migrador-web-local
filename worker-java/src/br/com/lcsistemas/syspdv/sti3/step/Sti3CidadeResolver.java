package br.com.lcsistemas.syspdv.sti3.step;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Resolve id_cidade/id_estado do destino a partir do <b>codCidade</b> da origem STI3
 * (clientes.codCidade / fornecedores.codCidade). Classe própria/isolada do pacote STI3.
 *
 * <p>Ponte do SCRIPT.txt (linhas 271-277 / 299-305), que no .txt é um JOIN cross-DB:
 * <pre>
 *   origem.codCidade → sti3database.cidades.idCidades → cidades.cidCodigo (IBGE)
 *                    → lc_sistemas.cidades.codigocidade → lc_sistemas.estados.iduf
 * </pre>
 * Como origem (container MySQL) e destino (H2/lc_sistemas) são conexões separadas, o JOIN
 * vira dois mapas em memória: um da ORIGEM (idCidades→cidCodigo) e um do DESTINO
 * (cidCodigo/IBGE→[id_cidade, id_estado]).
 *
 * <p>Default = cidade/estado do portal ({@code getCidadeDefaultId()/getEstadoDefaultId()}),
 * NÃO hardcode 586/10.
 */
public final class Sti3CidadeResolver {

    private static final Logger LOG = Logger.getLogger(Sti3CidadeResolver.class.getName());

    /** idCidades (origem) → cidCodigo (IBGE). */
    private final Map<Integer, Integer> origemIdParaIbge = new HashMap<>();
    /** cidCodigo (IBGE) → [id_cidade, id_estado] no destino. */
    private final Map<Integer, int[]> ibgeParaDestino = new HashMap<>();

    private final int cidadeDefault, estadoDefault;

    private Sti3CidadeResolver(int cidadeDefault, int estadoDefault) {
        this.cidadeDefault = cidadeDefault;
        this.estadoDefault = estadoDefault;
    }

    /**
     * @param origem   conexão da ORIGEM (sti3database) — para ler cidades.idCidades/cidCodigo
     * @param destino  conexão do DESTINO (lc_sistemas) — para ler cidades/estados
     */
    public static Sti3CidadeResolver carregar(Connection origem, Connection destino,
                                              int cidadeDefault, int estadoDefault) {
        Sti3CidadeResolver r = new Sti3CidadeResolver(cidadeDefault, estadoDefault);

        // 1. Origem: idCidades → cidCodigo (IBGE)
        Statement so = null; ResultSet ro = null;
        try {
            so = origem.createStatement();
            ro = so.executeQuery("SELECT idCidades, cidCodigo FROM sti3database.cidades");
            while (ro.next()) {
                int idc = ro.getInt(1);
                int ibge = ro.getInt(2);
                if (idc > 0 && ibge > 0) r.origemIdParaIbge.put(idc, ibge);
            }
        } catch (Exception e) {
            LOG.warning("[Sti3CidadeResolver] origem cidades: " + e.getMessage());
        } finally { fechar(ro); fechar(so); }

        // 2. Destino: IBGE (codigocidade) → [id_cidade, id_estado] (via estados.iduf)
        Map<String, Integer> idufToEstado = new HashMap<>();
        Statement se = null; ResultSet re = null;
        try {
            se = destino.createStatement();
            re = se.executeQuery("SELECT id, iduf FROM lc_sistemas.estados");
            while (re.next()) idufToEstado.put(re.getString(2), re.getInt(1));
        } catch (Exception e) {
            LOG.warning("[Sti3CidadeResolver] destino estados: " + e.getMessage());
        } finally { fechar(re); fechar(se); }

        Statement sc = null; ResultSet rc = null;
        try {
            sc = destino.createStatement();
            rc = sc.executeQuery("SELECT id, codigocidade, iduf FROM lc_sistemas.cidades");
            while (rc.next()) {
                int cidId = rc.getInt(1);
                int ibge  = rc.getInt(2);
                String iduf = rc.getString(3);
                Integer estId = idufToEstado.get(iduf);
                if (ibge > 0 && cidId > 0 && estId != null)
                    r.ibgeParaDestino.put(ibge, new int[]{ cidId, estId });
            }
        } catch (Exception e) {
            LOG.warning("[Sti3CidadeResolver] destino cidades: " + e.getMessage());
        } finally { fechar(rc); fechar(sc); }

        LOG.info("[Sti3CidadeResolver] origem=" + r.origemIdParaIbge.size()
            + " destino=" + r.ibgeParaDestino.size());
        return r;
    }

    /** [id_cidade, id_estado]; defaults do portal se não casar. */
    public int[] resolve(int codCidade) {
        if (codCidade > 0) {
            Integer ibge = origemIdParaIbge.get(codCidade);
            if (ibge != null) {
                int[] dest = ibgeParaDestino.get(ibge);
                if (dest != null) return dest;
            }
        }
        return new int[]{ cidadeDefault, estadoDefault };
    }

    private static void fechar(AutoCloseable c) { if (c != null) try { c.close(); } catch (Exception ignored) {} }
}

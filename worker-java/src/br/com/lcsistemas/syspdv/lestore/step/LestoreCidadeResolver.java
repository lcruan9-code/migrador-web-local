package br.com.lcsistemas.syspdv.lestore.step;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Resolve {@code id_cidade}/{@code id_estado} do LC a partir do código de cidade do LE STORE.
 *
 * <p>Cadeia (é a do script do setor):
 * <pre>
 *   clientes.cid_001 / fornecedor.id_cidade
 *        &rarr; public.cidades.cid_003   (código IBGE de 7 dígitos)
 *        &rarr; lc_sistemas.cidades.codigocidade
 *        &rarr; (id_cidade, iduf) &rarr; lc_sistemas.estados.id
 * </pre>
 *
 * <p><b>Por que a UF vem pelo IBGE e não pela coluna de estado da origem.</b> A tabela
 * {@code cidades} do LE STORE traz 10.325 municípios, dos quais 5.551 com IBGE preenchido e
 * 4.774 sem. Entre os que têm IBGE, o {@code est_001} <b>discorda</b> do prefixo do código em
 * <b>21</b> cidades (ex.: "RIBEIRÃO DAS NEVEZ", IBGE 3154606, que é de Minas, apontando para
 * Sergipe) — a tabela veio com erro de digitação de fábrica. O código IBGE é a fonte confiável;
 * na base de referência nenhum cliente nem fornecedor cai numa das 21, então a escolha não muda
 * nada aqui, mas protege o próximo cliente.
 *
 * <p>Nunca lança: cidade que não casa cai nos padrões escolhidos no portal.
 */
final class LestoreCidadeResolver {

    private static final Logger LOG = Logger.getLogger(LestoreCidadeResolver.class.getName());

    /** cid_001 (origem) &rarr; código IBGE. */
    private final Map<Integer, Integer> codigoPorCidadeOrigem = new HashMap<Integer, Integer>();
    /** código IBGE &rarr; [id_cidade, id_estado] do LC. */
    private final Map<Integer, int[]> destinoPorCodigo = new HashMap<Integer, int[]>();

    private final int cidadeDefault;
    private final int estadoDefault;

    private LestoreCidadeResolver(int cidadeDefault, int estadoDefault) {
        this.cidadeDefault = cidadeDefault;
        this.estadoDefault = estadoDefault;
    }

    static LestoreCidadeResolver carregar(Connection pg, Connection my,
                                          int cidadeDefault, int estadoDefault) {
        LestoreCidadeResolver r = new LestoreCidadeResolver(cidadeDefault, estadoDefault);

        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery(
                "SELECT c.id, c.codigocidade, e.id "
                + "FROM lc_sistemas.cidades c "
                + "INNER JOIN lc_sistemas.estados e ON e.iduf = c.iduf");
            while (rs.next()) {
                int cod = rs.getInt(2);
                if (cod > 0) r.destinoPorCodigo.put(Integer.valueOf(cod),
                    new int[]{ rs.getInt(1), rs.getInt(3) });
            }
        } catch (Exception e) {
            LOG.warning("[LestoreCidadeResolver] erro lendo lc_sistemas.cidades: " + e.getMessage());
        } finally { fechar(rs); fechar(st); }

        st = null; rs = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(
                "SELECT cid_001, cid_003 FROM cidades WHERE cid_003 IS NOT NULL");
            while (rs.next()) {
                Integer cid = inteiro(rs.getString(1));
                Integer cod = inteiro(rs.getString(2));
                if (cid != null && cod != null && cod.intValue() > 0) {
                    r.codigoPorCidadeOrigem.put(cid, cod);
                }
            }
        } catch (Exception e) {
            LOG.warning("[LestoreCidadeResolver] erro lendo cidades: " + e.getMessage());
        } finally { fechar(rs); fechar(st); }

        LOG.info("[LestoreCidadeResolver] cidades da origem com IBGE="
            + r.codigoPorCidadeOrigem.size() + " cidades do LC=" + r.destinoPorCodigo.size());
        return r;
    }

    /** [id_cidade, id_estado] do LC; os padrões do portal quando não casa. */
    int[] resolve(Integer cidadeOrigem) {
        if (cidadeOrigem != null) {
            Integer cod = codigoPorCidadeOrigem.get(cidadeOrigem);
            if (cod != null) {
                int[] destino = destinoPorCodigo.get(cod);
                if (destino != null) return destino;
            }
        }
        return new int[]{ cidadeDefault, estadoDefault };
    }

    private static Integer inteiro(String v) {
        if (v == null) return null;
        String d = v.replaceAll("[^0-9]", "");
        if (d.isEmpty()) return null;
        try { return Integer.valueOf(Integer.parseInt(d)); }
        catch (NumberFormatException e) { return null; }
    }

    private static void fechar(AutoCloseable c) {
        if (c != null) try { c.close(); } catch (Exception ignored) { }
    }
}

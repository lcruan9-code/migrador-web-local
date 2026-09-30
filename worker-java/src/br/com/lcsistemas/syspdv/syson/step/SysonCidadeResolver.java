package br.com.lcsistemas.syspdv.syson.step;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Cidade do SYSON (<b>nome digitado</b> + UF) &rarr; {@code id_cidade}/{@code id_estado} do LC.
 *
 * <p>A origem não tem código IBGE: {@code cadcliente.cidade} e {@code cadfornecedor.cidade} são
 * texto livre, e a UF só existe no cliente. É a ponte que o script faz com
 * {@code JOIN lc_sistemas.cidades c ON c.nome = f.cidade}, aqui em memória porque origem e
 * destino são conexões separadas.
 *
 * <p>Duas passadas: primeiro com a UF (que desempata as dezenas de cidades homônimas do Brasil)
 * e, sem UF, pelo nome sozinho — e aí só quando ele for único no país. Um nome ambíguo sem UF
 * cai no padrão da tela, que é o que o operador escolheu; chutar o estado errado é pior do que
 * o padrão. Na base de referência 422 dos 694 clientes estão sem cidade nenhuma.
 */
final class SysonCidadeResolver {

    private static final Logger LOG = Logger.getLogger(SysonCidadeResolver.class.getName());

    /** "UF|NOME" → [id_cidade, id_estado]. */
    private final Map<String, int[]> porUf = new HashMap<String, int[]>();
    /** "NOME" → [id_cidade, id_estado], só para os nomes que existem uma única vez. */
    private final Map<String, int[]> porNome = new HashMap<String, int[]>();

    private final int cidadeDefault, estadoDefault;

    private SysonCidadeResolver(int cidadeDefault, int estadoDefault) {
        this.cidadeDefault = cidadeDefault;
        this.estadoDefault = estadoDefault;
    }

    static SysonCidadeResolver carregar(Connection destino, int cidadeDefault, int estadoDefault) {
        SysonCidadeResolver r = new SysonCidadeResolver(cidadeDefault, estadoDefault);
        Map<String, Integer> ambiguos = new HashMap<String, Integer>();

        Statement st = null; ResultSet rs = null;
        try {
            st = destino.createStatement();
            rs = st.executeQuery(
                "SELECT c.id, UPPER(c.nome), e.id, e.uf FROM lc_sistemas.cidades c "
                + "INNER JOIN lc_sistemas.estados e ON e.iduf = c.iduf");
            while (rs.next()) {
                int idCidade = rs.getInt(1);
                String nome  = SysonUtil.txt(rs.getString(2));
                int idEstado = rs.getInt(3);
                String uf    = SysonUtil.upper(rs.getString(4));
                if (nome.isEmpty() || idCidade <= 0) continue;

                int[] par = new int[]{ idCidade, idEstado };
                r.porUf.put(uf + "|" + nome, par);

                Integer n = ambiguos.get(nome);
                ambiguos.put(nome, Integer.valueOf(n == null ? 1 : n.intValue() + 1));
                r.porNome.put(nome, par);
            }
        } catch (Exception e) {
            LOG.warning("[SysonCidadeResolver] lendo cidades do destino: " + e.getMessage());
        } finally {
            if (rs != null) try { rs.close(); } catch (Exception ignored) { }
            if (st != null) try { st.close(); } catch (Exception ignored) { }
        }

        for (Map.Entry<String, Integer> e : ambiguos.entrySet()) {
            if (e.getValue().intValue() > 1) r.porNome.remove(e.getKey());
        }
        LOG.info("[SysonCidadeResolver] " + r.porUf.size() + " cidade(s), "
            + r.porNome.size() + " nome(s) sem homônimo.");
        return r;
    }

    /** [id_cidade, id_estado]; o padrão da tela quando o nome não casa. */
    int[] resolve(String cidade, String uf) {
        String nome = SysonUtil.upper(cidade);
        if (!nome.isEmpty()) {
            String u = SysonUtil.upper(uf);
            if (u.length() == 2) {
                int[] p = porUf.get(u + "|" + nome);
                if (p != null) return p;
            }
            int[] p = porNome.get(nome);
            if (p != null) return p;
        }
        return new int[]{ cidadeDefault, estadoDefault };
    }
}

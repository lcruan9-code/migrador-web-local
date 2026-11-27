package br.com.lcsistemas.syspdv.sysala.step;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.text.Normalizer;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Cidade do SYS ALA &rarr; {@code id_cidade}/{@code id_estado} do LC.
 *
 * <p><b>Por que esta classe não é igual à dos outros sistemas PostgreSQL.</b> No SYS ALA o
 * cadastro <b>não guarda FK de cidade</b>: {@code sys_cliente.cli_cidade} e
 * {@code sys_fornecedor.for_cidade} são {@code varchar(50)} com o NOME digitado, ao lado de um
 * {@code cli_estado}/{@code for_estado} de 2 letras. A tabela {@code sys_cidade} existe (9.737
 * linhas, com {@code cid_cod_ibge}) mas ninguém aponta para ela.
 *
 * <p>Então a ponte é em dois saltos: <b>nome digitado + UF &rarr; IBGE</b> (pelo
 * {@code sys_cidade} da própria origem) e <b>IBGE &rarr; cidade do LC</b>. Quando o primeiro
 * salto falha — nome digitado errado, cidade que não está no {@code sys_cidade} — ainda sobra
 * casar o nome direto contra o LC, e só então cai no padrão escolhido na tela.
 *
 * <p>A comparação de nome é feita <b>sem acento e sem caixa</b>: o nome é digitado à mão no SYS
 * ALA, e "SÃO PAULO" tem de casar com "SAO PAULO". Nome que se repete em UFs diferentes
 * ("Bom Jesus" existe em 7 estados) só é aceito quando a UF confere — jamais no chute.
 */
final class SysAlaCidades {

    private static final Logger LOG = Logger.getLogger(SysAlaCidades.class.getName());

    /** chave {@code UF|NOME_SEM_ACENTO} &rarr; IBGE, montado da própria origem. */
    private final Map<String, Integer> ibgePorUfNome = new HashMap<String, Integer>();
    /** IBGE &rarr; {id_cidade, id_estado} do LC. */
    private final Map<Integer, int[]> lcPorIbge = new HashMap<Integer, int[]>();
    /** {@code UF|NOME_SEM_ACENTO} &rarr; {id_cidade, id_estado} do LC. */
    private final Map<String, int[]> lcPorUfNome = new HashMap<String, int[]>();
    /** nome sem homônimo em todo o país &rarr; {id_cidade, id_estado} do LC. */
    private final Map<String, int[]> lcPorNome = new HashMap<String, int[]>();

    private final int cidadeDefault, estadoDefault;

    private SysAlaCidades(int cidadeDefault, int estadoDefault) {
        this.cidadeDefault = cidadeDefault;
        this.estadoDefault = estadoDefault;
    }

    /** Tira acento e caixa — o nome do SYS ALA é digitado à mão. */
    static String chaveNome(String nome) {
        if (nome == null) return "";
        String n = Normalizer.normalize(nome.trim(), Normalizer.Form.NFD)
                             .replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
        return n.replaceAll("\\s+", " ").toUpperCase();
    }

    static SysAlaCidades carregar(Connection pg, Connection my,
                                  int cidadeDefault, int estadoDefault) {
        SysAlaCidades r = new SysAlaCidades(cidadeDefault, estadoDefault);
        r.carregarOrigem(pg);
        r.carregarDestino(my);
        LOG.info("[SysAlaCidades] origem: " + r.ibgePorUfNome.size() + " cidade(s) com IBGE | "
            + "LC: " + r.lcPorIbge.size() + " por IBGE, " + r.lcPorUfNome.size() + " por UF+nome, "
            + r.lcPorNome.size() + " nome(s) sem homonimo.");
        return r;
    }

    private void carregarOrigem(Connection pg) {
        Statement st = null; ResultSet rs = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(
                "SELECT cid_nome, cid_uf, cid_cod_ibge FROM sys_cidade WHERE cid_cod_ibge > 0");
            while (rs.next()) {
                String nome = chaveNome(rs.getString(1));
                String uf = rs.getString(2) == null ? "" : rs.getString(2).trim().toUpperCase();
                int ibge = rs.getInt(3);
                if (nome.isEmpty() || uf.length() != 2 || ibge <= 0) continue;
                ibgePorUfNome.put(uf + "|" + nome, Integer.valueOf(ibge));
            }
        } catch (Exception e) {
            LOG.warning("[SysAlaCidades] lendo sys_cidade: " + e.getMessage());
        } finally {
            if (rs != null) try { rs.close(); } catch (Exception ignored) { }
            if (st != null) try { st.close(); } catch (Exception ignored) { }
        }
    }

    private void carregarDestino(Connection my) {
        Map<String, Integer> idufToEstado = new HashMap<String, Integer>();
        Map<Integer, String> ufPorEstado = new HashMap<Integer, String>();
        Map<String, Integer> repetidos = new HashMap<String, Integer>();

        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, iduf, uf FROM lc_sistemas.estados");
            while (rs.next()) {
                Integer id = Integer.valueOf(rs.getInt(1));
                String uf = rs.getString(3);
                idufToEstado.put(rs.getString(2), id);
                ufPorEstado.put(id, uf == null ? "" : uf.trim().toUpperCase());
            }
        } catch (Exception e) {
            LOG.warning("[SysAlaCidades] lendo estados: " + e.getMessage());
        } finally {
            if (rs != null) try { rs.close(); } catch (Exception ignored) { }
            if (st != null) try { st.close(); } catch (Exception ignored) { }
        }

        st = null; rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, codigocidade, iduf, nome FROM lc_sistemas.cidades");
            while (rs.next()) {
                int idCidade = rs.getInt(1);
                int ibge = rs.getInt(2);
                Integer idEstado = idufToEstado.get(rs.getString(3));
                String nome = chaveNome(rs.getString(4));
                if (idCidade <= 0 || idEstado == null) continue;
                int[] par = new int[]{ idCidade, idEstado.intValue() };
                if (ibge > 0) lcPorIbge.put(Integer.valueOf(ibge), par);
                if (nome.isEmpty()) continue;
                String uf = ufPorEstado.get(idEstado);
                if (uf != null && !uf.isEmpty()) lcPorUfNome.put(uf + "|" + nome, par);
                Integer n = repetidos.get(nome);
                repetidos.put(nome, Integer.valueOf(n == null ? 1 : n.intValue() + 1));
                lcPorNome.put(nome, par);
            }
        } catch (Exception e) {
            LOG.warning("[SysAlaCidades] lendo cidades: " + e.getMessage());
        } finally {
            if (rs != null) try { rs.close(); } catch (Exception ignored) { }
            if (st != null) try { st.close(); } catch (Exception ignored) { }
        }

        // Nome que existe em mais de um estado não resolve sozinho — só com a UF.
        for (Map.Entry<String, Integer> e : repetidos.entrySet()) {
            if (e.getValue().intValue() > 1) lcPorNome.remove(e.getKey());
        }
    }

    /** {id_cidade, id_estado} para o nome digitado e a UF do cadastro. */
    int[] resolve(String nomeDigitado, String uf) {
        String nome = chaveNome(nomeDigitado);
        String u = uf == null ? "" : uf.trim().toUpperCase();

        if (!nome.isEmpty() && u.length() == 2) {
            Integer ibge = ibgePorUfNome.get(u + "|" + nome);
            if (ibge != null) {
                int[] p = lcPorIbge.get(ibge);
                if (p != null) return p;
            }
            int[] p = lcPorUfNome.get(u + "|" + nome);
            if (p != null) return p;
        }
        if (!nome.isEmpty()) {
            int[] p = lcPorNome.get(nome);
            if (p != null) return p;
        }
        return new int[]{ cidadeDefault, estadoDefault };
    }

    boolean ehPadrao(int[] par) {
        return par != null && par.length == 2 && par[0] == cidadeDefault && par[1] == estadoDefault;
    }
}

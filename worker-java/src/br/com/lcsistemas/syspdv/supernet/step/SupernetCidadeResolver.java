package br.com.lcsistemas.syspdv.supernet.step;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.text.Normalizer;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Resolve {@code id_cidade}/{@code id_estado} do LC a partir do <b>nome</b> da cidade do SUPERNET.
 *
 * <p><b>Por que por nome e não por código.</b> O SUPERNET tem uma tabela {@code supernet_cidade}
 * com 5.570 municípios e código IBGE, mas <b>o cliente e o fornecedor não apontam para ela</b>:
 * {@code clientes.cidade} e {@code fornec.cidade} são {@code varchar(20)} com o nome digitado, e
 * {@code estado} é a UF em {@code varchar(2)}. Não há coluna de ligação. Então o casamento é
 * texto contra texto, contra a tabela do próprio LC.
 *
 * <p>E a tabela de cidades da origem ainda traz <b>duas</b> colunas de IBGE que discordam entre
 * si ({@code ibge}=1200011 e {@code ibge_dig}=1200013 para ACRELANDIA), sem documentação de qual
 * é a oficial — mais uma razão para não depender dela.
 *
 * <p><b>O que isso rende na base de referência:</b> dos 280 clientes vivos, <b>269 não têm
 * cidade nenhuma</b> e 11 têm — 10 variações de ITAETE/BA (ITAETE, ITAITE, ITATE) e uma
 * "MAGALHAES NETO". Só 1 traz a UF. Ou seja: quase todo cliente vai cair no padrão escolhido
 * pelo operador no portal, que é exatamente o que o script do setor fazia à mão
 * ({@code update ... set id_cidade = 2102, id_estado = 5 where id_cidade is null}).
 *
 * <h3>Regra do casamento</h3>
 * <ol>
 *   <li>nome + UF, quando a origem traz a UF — é o casamento seguro;</li>
 *   <li>só o nome, <b>e apenas quando aquele nome existe numa única UF do Brasil</b>. Nome
 *       repetido em mais de um estado sem UF na origem é ambíguo: cai no padrão do portal em vez
 *       de chutar o estado errado, que jogaria a alíquota interestadual fora.</li>
 * </ol>
 *
 * <p>Comparação sem acento e sem caixa, porque o lojista digita "ITAETE" e o LC guarda "Itaetê".
 *
 * <p>Nunca lança: cidade que não casa cai nos padrões escolhidos no portal.
 */
final class SupernetCidadeResolver {

    private static final Logger LOG = Logger.getLogger(SupernetCidadeResolver.class.getName());

    /** "NOMENORMALIZADO|UF" &rarr; [id_cidade, id_estado]. */
    private final Map<String, int[]> porNomeUf = new HashMap<String, int[]>();
    /** "NOMENORMALIZADO" &rarr; [id_cidade, id_estado], só para nome que existe numa UF só. */
    private final Map<String, int[]> porNomeUnico = new HashMap<String, int[]>();

    private final int cidadeDefault;
    private final int estadoDefault;

    private int casouComUf, casouSoNome, caiuNoPadrao;

    private SupernetCidadeResolver(int cidadeDefault, int estadoDefault) {
        this.cidadeDefault = cidadeDefault;
        this.estadoDefault = estadoDefault;
    }

    static SupernetCidadeResolver carregar(Connection my, int cidadeDefault, int estadoDefault) {
        SupernetCidadeResolver r = new SupernetCidadeResolver(cidadeDefault, estadoDefault);

        Map<String, String> ufPorIduf  = new HashMap<String, String>();
        Map<String, Integer> idPorIduf = new HashMap<String, Integer>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, iduf, uf FROM lc_sistemas.estados");
            while (rs.next()) {
                String iduf = rs.getString(2);
                if (iduf == null) continue;
                idPorIduf.put(iduf, Integer.valueOf(rs.getInt(1)));
                ufPorIduf.put(iduf, rs.getString(3) == null ? "" : rs.getString(3).trim().toUpperCase());
            }
        } catch (Exception e) {
            LOG.warning("[SupernetCidadeResolver] erro lendo lc_sistemas.estados: " + e.getMessage());
        } finally { fechar(rs); fechar(st); }

        Set<String> nomesAmbiguos = new HashSet<String>();
        st = null; rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, nome, iduf FROM lc_sistemas.cidades");
            while (rs.next()) {
                int cidId   = rs.getInt(1);
                String nome = normalizar(rs.getString(2));
                String iduf = rs.getString(3);
                if (nome.isEmpty() || iduf == null) continue;
                Integer estId = idPorIduf.get(iduf);
                String uf     = ufPorIduf.get(iduf);
                if (estId == null || uf == null) continue;

                int[] destino = new int[]{ cidId, estId.intValue() };
                r.porNomeUf.put(nome + "|" + uf, destino);

                int[] jaTem = r.porNomeUnico.get(nome);
                if (jaTem == null) r.porNomeUnico.put(nome, destino);
                else if (jaTem[1] != estId.intValue()) nomesAmbiguos.add(nome);
            }
        } catch (Exception e) {
            LOG.warning("[SupernetCidadeResolver] erro lendo lc_sistemas.cidades: " + e.getMessage());
        } finally { fechar(rs); fechar(st); }

        // Nome que existe em mais de um estado não pode ser resolvido sem UF.
        for (String n : nomesAmbiguos) r.porNomeUnico.remove(n);

        LOG.info("[SupernetCidadeResolver] cidades do LC=" + r.porNomeUf.size()
            + " nomes sem ambiguidade=" + r.porNomeUnico.size()
            + " nomes repetidos em mais de um estado=" + nomesAmbiguos.size());
        return r;
    }

    /** [id_cidade, id_estado] do LC; os padrões do portal quando não casa. */
    int[] resolve(String cidade, String uf) {
        String nome = normalizar(cidade);
        if (!nome.isEmpty()) {
            String sigla = SnUtil.s(uf).toUpperCase();
            if (!sigla.isEmpty()) {
                int[] d = porNomeUf.get(nome + "|" + sigla);
                if (d != null) { casouComUf++; return d; }
            }
            int[] unico = porNomeUnico.get(nome);
            if (unico != null) { casouSoNome++; return unico; }
        }
        caiuNoPadrao++;
        return new int[]{ cidadeDefault, estadoDefault };
    }

    /** Linha de log para o fim do step que usou o resolver. */
    String resumo() {
        return "cidade por nome+UF=" + casouComUf + " por nome unico=" + casouSoNome
            + " no padrao do portal=" + caiuNoPadrao;
    }

    /** Maiúsculas, sem acento e sem pontuação — o lojista digita "ITAETE", o LC guarda "Itaetê". */
    static String normalizar(String v) {
        String t = SnUtil.s(v).toUpperCase();
        if (t.isEmpty()) return "";
        t = Normalizer.normalize(t, Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
        return t.replaceAll("[^A-Z0-9 ]", " ").replaceAll("\\s+", " ").trim();
    }

    private static void fechar(AutoCloseable c) {
        if (c != null) try { c.close(); } catch (Exception ignored) { }
    }
}
